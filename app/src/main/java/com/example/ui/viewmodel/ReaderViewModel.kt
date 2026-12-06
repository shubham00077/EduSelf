package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BookItem
import com.example.data.model.BookmarkItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.ReadingCreditItem
import com.example.data.model.UserProfile
import com.example.data.repository.LibraryRepository
import com.example.data.service.PdfSearchHit
import com.example.data.service.RewardValidationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class ReaderUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val book: BookItem? = null,
    val pdfFile: File? = null,
    val totalPages: Int = 0,
    val currentPage: Int = 0,
    val isContinuousScroll: Boolean = true,
    val isNightMode: Boolean = false,
    val isFullScreen: Boolean = false,
    val zoomScale: Float = 1f,
    val hasUnlimitedAccess: Boolean = false,
    val remainingReadingSeconds: Int = 0,
    val isAccessExhausted: Boolean = false,
    val showRewardPromptDialog: Boolean = false,
    val isWatchingRewardedAd: Boolean = false,
    val adCountdownSeconds: Int = 0,
    val rewardStatusMessage: String? = null,
    val searchHits: List<PdfSearchHit> = emptyList(),
    val isSearching: Boolean = false,
    val pageCacheVersion: Int = 0
)

class ReaderViewModel(
    private val user: UserProfile,
    private val bookId: String,
    private val initialPageArg: Int?,
    private val repository: LibraryRepository
) : ViewModel() {

    private val uid = user.resolvedUid

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkItem>> = repository.observeBookBookmarks(uid, bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<PlatformSettingsItem> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlatformSettingsItem())

    val credits: StateFlow<ReadingCreditItem?> = repository.observeReadingCredits(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val bitmapCache = object : LruCache<Int, Bitmap>(12) {}
    private var tickerJob: Job? = null
    private var sessionSecondsElapsed = 0
    private var localCreditSnapshot: ReadingCreditItem? = null
    private var unsyncedCreditSeconds = 0

    init {
        loadBookAndPdf()
    }

    private fun loadBookAndPdf() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val book = repository.getBookById(bookId)
            if (book == null) {
                _uiState.update { it.copy(isLoading = false, error = "Book not found.") }
                return@launch
            }
            if (!book.onlineReadingEnabled) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        book = book,
                        error = "Online reading is disabled for this book by the administrator."
                    )
                }
                return@launch
            }

            val fileResult = repository.openPdfFileForBook(book, uid)
            if (fileResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        book = book,
                        error = fileResult.exceptionOrNull()?.localizedMessage ?: "Failed to load PDF."
                    )
                }
                return@launch
            }

            val file = fileResult.getOrThrow()
            val pageCount = runCatching { repository.getPdfPageCount(file) }.getOrDefault(book.totalPages)
            val savedProgress = repository.observeBookProgress(uid, bookId).first()
            val purchase = repository.observePurchase(uid, bookId).first()
            val currentSettings = repository.getSettings()
            val refreshedCredits = repository.refreshCredits(uid)
            localCreditSnapshot = refreshedCredits

            val unlimited = purchase != null || !currentSettings.rewardedAdsEnabled
            val remaining = refreshedCredits.bonusSecondsRemaining
            val exhausted = !unlimited && remaining <= 0

            val startPage = (initialPageArg ?: savedProgress?.currentPage ?: 0)
                .coerceIn(0, (pageCount - 1).coerceAtLeast(0))

            repository.recordBookOpened(uid, book)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    book = book,
                    pdfFile = file,
                    totalPages = pageCount,
                    currentPage = startPage,
                    isContinuousScroll = savedProgress?.continuousScroll ?: true,
                    isNightMode = savedProgress?.nightMode ?: false,
                    hasUnlimitedAccess = unlimited,
                    remainingReadingSeconds = remaining,
                    isAccessExhausted = exhausted,
                    showRewardPromptDialog = exhausted
                )
            }

            startAccessTicker()
        }
    }

    private fun startAccessTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value
                if (state.isLoading || state.error != null || state.isWatchingRewardedAd) continue
                if (state.hasUnlimitedAccess) {
                    sessionSecondsElapsed++
                    continue
                }
                if (state.isAccessExhausted) continue

                val current = localCreditSnapshot ?: continue
                val updated = if (current.bonusSecondsRemaining > 0) {
                    current.copy(bonusSecondsRemaining = current.bonusSecondsRemaining - 1)
                } else {
                    current
                }
                localCreditSnapshot = updated
                unsyncedCreditSeconds++
                sessionSecondsElapsed++
                val rem = updated.bonusSecondsRemaining

                if (unsyncedCreditSeconds >= 10 || rem == 0) {
                    unsyncedCreditSeconds = 0
                    repository.persistCreditsSnapshot(uid, updated)
                }

                _uiState.update {
                    it.copy(
                        remainingReadingSeconds = rem,
                        isAccessExhausted = rem <= 0,
                        showRewardPromptDialog = rem <= 0
                    )
                }
            }
        }
    }

    fun getCachedPageBitmap(pageIndex: Int): Bitmap? = bitmapCache.get(pageIndex)

    fun requestRenderPage(pageIndex: Int, targetWidthPx: Int = 1080) {
        if (bitmapCache.get(pageIndex) != null) return
        val file = _uiState.value.pdfFile ?: return
        viewModelScope.launch {
            val bmp = repository.renderPdfPage(file, pageIndex, targetWidthPx)
            if (bmp != null) {
                bitmapCache.put(pageIndex, bmp)
                _uiState.update { it.copy(pageCacheVersion = it.pageCacheVersion + 1) }
            }
        }
    }

    fun setCurrentPage(pageIndex: Int) {
        val state = _uiState.value
        val clamped = pageIndex.coerceIn(0, (state.totalPages - 1).coerceAtLeast(0))
        if (clamped == state.currentPage) return
        _uiState.update { it.copy(currentPage = clamped) }
        persistProgress()
    }

    fun toggleScrollMode() {
        _uiState.update { it.copy(isContinuousScroll = !it.isContinuousScroll) }
        persistProgress()
    }

    fun toggleNightMode() {
        _uiState.update { it.copy(isNightMode = !it.isNightMode) }
        persistProgress()
    }

    fun toggleFullScreen() {
        _uiState.update { it.copy(isFullScreen = !it.isFullScreen) }
    }

    fun adjustZoom(newScale: Float) {
        _uiState.update { it.copy(zoomScale = newScale.coerceIn(1f, 3f)) }
    }

    fun toggleBookmarkCurrentPage(note: String = "") {
        val state = _uiState.value
        val book = state.book ?: return
        viewModelScope.launch {
            val existing = bookmarks.value.firstOrNull { it.pageNumber == state.currentPage }
            if (existing != null && note.isBlank()) {
                repository.removeBookmark(uid, existing.id)
            } else {
                repository.addOrToggleBookmark(uid, book, state.currentPage, note)
            }
        }
    }

    fun searchPdf(query: String) {
        val file = _uiState.value.pdfFile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val hits = repository.searchInPdf(file, query)
            _uiState.update { it.copy(isSearching = false, searchHits = hits) }
        }
    }

    fun openRewardPrompt() {
        _uiState.update { it.copy(showRewardPromptDialog = true, rewardStatusMessage = null) }
    }

    fun dismissRewardPrompt() {
        _uiState.update { it.copy(showRewardPromptDialog = false) }
    }

    fun watchVoluntaryRewardedAd() {
        if (_uiState.value.isWatchingRewardedAd) return
        viewModelScope.launch {
            localCreditSnapshot?.let {
                if (unsyncedCreditSeconds > 0) {
                    unsyncedCreditSeconds = 0
                    repository.persistCreditsSnapshot(uid, it)
                }
            }
            val txId = repository.newRewardTransactionId()
            _uiState.update {
                it.copy(
                    isWatchingRewardedAd = true,
                    adCountdownSeconds = 5,
                    rewardStatusMessage = null
                )
            }
            val result = repository.watchAndVerifyRewardedAd(user, txId) { secLeft ->
                _uiState.update { it.copy(adCountdownSeconds = secLeft) }
            }
            when (result) {
                is RewardValidationResult.Granted -> {
                    val updatedCredits = repository.refreshCredits(uid)
                    localCreditSnapshot = updatedCredits
                    _uiState.update {
                        it.copy(
                            isWatchingRewardedAd = false,
                            adCountdownSeconds = 0,
                            remainingReadingSeconds = updatedCredits.bonusSecondsRemaining,
                            isAccessExhausted = false,
                            showRewardPromptDialog = false,
                            rewardStatusMessage = "Unlocked +${result.addedSeconds / 60} min reading access (${result.transactionId})."
                        )
                    }
                }
                is RewardValidationResult.Denied -> {
                    _uiState.update {
                        it.copy(
                            isWatchingRewardedAd = false,
                            adCountdownSeconds = 0,
                            rewardStatusMessage = result.reason
                        )
                    }
                }
            }
        }
    }

    fun clearRewardStatusMessage() {
        _uiState.update { it.copy(rewardStatusMessage = null) }
    }

    private fun persistProgress() {
        val state = _uiState.value
        val book = state.book ?: return
        viewModelScope.launch {
            repository.saveReadingProgress(
                userId = uid,
                bookId = book.id,
                pageIndex = state.currentPage,
                totalPages = state.totalPages,
                isContinuousScroll = state.isContinuousScroll,
                isNightMode = state.isNightMode
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        val book = _uiState.value.book
        val creditToPersist = localCreditSnapshot
        val shouldPersistCredit = unsyncedCreditSeconds > 0 && creditToPersist != null
        val elapsed = sessionSecondsElapsed
        CoroutineScope(Dispatchers.IO).launch {
            if (shouldPersistCredit && creditToPersist != null) {
                repository.persistCreditsSnapshot(uid, creditToPersist)
            }
            if (book != null && elapsed >= 3) {
                repository.logReadingSession(uid, book, elapsed)
            }
        }
        bitmapCache.evictAll()
    }

    class Factory(
        private val user: UserProfile,
        private val bookId: String,
        private val initialPage: Int?,
        private val repository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReaderViewModel(user, bookId, initialPage, repository) as T
    }
}
