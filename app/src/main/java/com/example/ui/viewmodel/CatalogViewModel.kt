package com.example.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.RazorpayBridge
import com.example.data.RazorpaySdkEvent
import com.example.data.model.BookItem
import com.example.data.model.BookReviewItem
import com.example.data.model.BookmarkItem
import com.example.data.model.CategoryItem
import com.example.data.model.DownloadItem
import com.example.data.model.HomeBannerSlide
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.PurchaseItem
import com.example.data.model.ReadingCreditItem
import com.example.data.model.ReadingProgressItem
import com.example.data.model.ReadingSessionItem
import com.example.data.model.SubcategoryItem
import com.example.data.model.SupportTicketItem
import com.example.data.model.UserProfile
import com.example.data.remote.StarterCatalogData
import com.example.data.repository.LibraryRepository
import com.example.data.service.CheckoutOutcome
import com.razorpay.Checkout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class PriceFilter(val label: String) {
    ALL("All"),
    FREE("Free"),
    PAID("Paid")
}

enum class SortOption(val label: String) {
    RECENT("Recently Added"),
    POPULAR("Most Popular"),
    TOP_RATED("Highest Rated"),
    ALPHABETICAL("A - Z")
}

data class ExploreFilterState(
    val query: String = "",
    val selectedCategoryId: String? = null,
    val selectedSubcategory: String? = null,
    val priceFilter: PriceFilter = PriceFilter.ALL,
    val sortOption: SortOption = SortOption.RECENT
)

data class CheckoutUiState(
    val isProcessing: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val completedPayment: PaymentItem? = null
)

fun filterAndSortBooks(list: List<BookItem>, filter: ExploreFilterState): List<BookItem> {
    val q = filter.query.trim().lowercase()
    return list.filter { book ->
        val matchesQuery = q.isEmpty() ||
            book.title.lowercase().contains(q) ||
            book.author.lowercase().contains(q) ||
            book.categoryName.lowercase().contains(q) ||
            book.subcategoryName.lowercase().contains(q) ||
            book.keywords.lowercase().contains(q) ||
            book.isbn.lowercase().contains(q) ||
            book.description.lowercase().contains(q)

        val matchesCat = filter.selectedCategoryId == null || book.categoryId == filter.selectedCategoryId
        val matchesSub = filter.selectedSubcategory == null || book.subcategoryName == filter.selectedSubcategory
        val matchesPrice = when (filter.priceFilter) {
            PriceFilter.ALL -> true
            PriceFilter.FREE -> book.freeDownload || book.downloadPriceInr == 0
            PriceFilter.PAID -> !book.freeDownload && book.downloadPriceInr > 0
        }
        matchesQuery && matchesCat && matchesSub && matchesPrice
    }.let { filtered ->
        when (filter.sortOption) {
            SortOption.RECENT -> filtered.sortedByDescending { it.createdAtMillis }
            SortOption.POPULAR -> filtered.sortedByDescending { it.readCount + it.downloadCount }
            SortOption.TOP_RATED -> filtered.sortedByDescending { it.ratingAvg }
            SortOption.ALPHABETICAL -> filtered.sortedBy { it.title.lowercase() }
        }
    }
}

class CatalogViewModel(
    private val userId: String,
    private val repository: LibraryRepository,
    private val razorpayBridge: RazorpayBridge? = null
) : ViewModel() {

    val books: StateFlow<List<BookItem>> = repository.observePublishedBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryItem>> = repository.observeEnabledCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subcategories: StateFlow<List<SubcategoryItem>> = repository.observeSubcategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeBanners: StateFlow<List<HomeBannerSlide>> = repository.observeActiveHomeBanners()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StarterCatalogData.starterHomeBanners()
        )

    val settings: StateFlow<PlatformSettingsItem> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlatformSettingsItem())

    val readingProgress: StateFlow<List<ReadingProgressItem>> = repository.observeUserProgress(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkItem>> = repository.observeUserBookmarks(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingSessions: StateFlow<List<ReadingSessionItem>> = repository.observeUserSessions(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingCredits: StateFlow<ReadingCreditItem?> = repository.observeReadingCredits(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val purchases: StateFlow<List<PurchaseItem>> = repository.observeUserPurchases(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentItem>> = repository.observeUserPayments(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadItem>> = repository.observeUserDownloads(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = repository.observeNotifications(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supportTickets: StateFlow<List<SupportTicketItem>> = repository.observeUserTickets(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _recentlyViewedIds = MutableStateFlow<List<String>>(emptyList())
    val recentlyViewedIds: StateFlow<List<String>> = _recentlyViewedIds.asStateFlow()

    private val _filterState = MutableStateFlow(ExploreFilterState())
    val filterState: StateFlow<ExploreFilterState> = _filterState.asStateFlow()

    val filteredBooks: StateFlow<List<BookItem>> = combine(books, _filterState) { list, filter ->
        filterAndSortBooks(list, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _checkoutState = MutableStateFlow(CheckoutUiState())
    val checkoutState: StateFlow<CheckoutUiState> = _checkoutState.asStateFlow()

    private var pendingRazorpayOrder: Triple<UserProfile, BookItem, String>? = null

    init {
        viewModelScope.launch {
            repository.refreshCredits(userId)
        }
        if (razorpayBridge != null) {
            viewModelScope.launch {
                razorpayBridge.events.collect { event ->
                    val pending = pendingRazorpayOrder ?: return@collect
                    pendingRazorpayOrder = null
                    val (user, book, method) = pending
                    when (event) {
                        is RazorpaySdkEvent.Success -> {
                            val outcome = repository.recordVerifiedRazorpayPayment(
                                user = user,
                                book = book,
                                razorpayPaymentId = event.razorpayPaymentId,
                                paymentMethod = method
                            )
                            handleCheckoutOutcome(user, book, outcome)
                        }
                        is RazorpaySdkEvent.Error -> {
                            val outcome = repository.recordFailedRazorpayPayment(
                                user = user,
                                book = book,
                                paymentMethod = method,
                                reason = event.message
                            )
                            handleCheckoutOutcome(user, book, outcome)
                        }
                    }
                }
            }
        }
    }

    fun observeBook(bookId: String): Flow<BookItem?> = repository.observeBook(bookId)
    fun observeBookReviews(bookId: String): Flow<List<BookReviewItem>> = repository.observeReviews(bookId)
    fun observePurchase(bookId: String): Flow<PurchaseItem?> = repository.observePurchase(userId, bookId)
    fun observeDownload(bookId: String): Flow<DownloadItem?> = repository.observeDownload(userId, bookId)

    fun markBookViewed(bookId: String) {
        _recentlyViewedIds.update { current ->
            (listOf(bookId) + current.filterNot { it == bookId }).take(10)
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun selectCategory(categoryId: String?) {
        _filterState.update { it.copy(selectedCategoryId = categoryId, selectedSubcategory = null) }
    }

    fun selectSubcategory(sub: String?) {
        _filterState.update { it.copy(selectedSubcategory = sub) }
    }

    fun setPriceFilter(priceFilter: PriceFilter) {
        _filterState.update { it.copy(priceFilter = priceFilter) }
    }

    fun setSortOption(sortOption: SortOption) {
        _filterState.update { it.copy(sortOption = sortOption) }
    }

    fun clearFilters() {
        _filterState.value = ExploreFilterState()
    }

    fun clearCheckoutMessages() {
        _checkoutState.value = CheckoutUiState()
    }

    fun isRazorpayConfigured(): Boolean =
        BuildConfig.RAZORPAY_KEY_ID.isNotBlank() && BuildConfig.RAZORPAY_KEY_ID != "MY_RAZORPAY_KEY_ID"

    fun launchOrProcessRazorpayCheckout(
        activity: Activity?,
        user: UserProfile,
        book: BookItem,
        paymentMethod: String,
        simulateFailure: Boolean = false
    ) {
        if (book.freeDownload || book.downloadPriceInr == 0) {
            purchaseOrDownloadBook(user, book, "Free Entitlement", false)
            return
        }

        if (paymentMethod.contains("Razorpay", ignoreCase = true) &&
            !simulateFailure &&
            isRazorpayConfigured() &&
            activity != null
        ) {
            _checkoutState.value = CheckoutUiState(isProcessing = true)
            pendingRazorpayOrder = Triple(user, book, paymentMethod)
            try {
                val checkout = Checkout()
                checkout.setKeyID(BuildConfig.RAZORPAY_KEY_ID)
                val options = JSONObject().apply {
                    put("name", "StudyShelf")
                    put("description", book.title)
                    put("currency", "INR")
                    put("amount", book.downloadPriceInr * 100)
                    put("prefill", JSONObject().apply {
                        put("email", user.email)
                        if (user.mobileNumber.isNotBlank()) {
                            put("contact", user.mobileNumber)
                        }
                    })
                    put("theme", JSONObject().apply {
                        put("color", "#2563EB")
                    })
                }
                checkout.open(activity, options)
            } catch (e: Exception) {
                pendingRazorpayOrder = null
                _checkoutState.value = CheckoutUiState(
                    isProcessing = false,
                    error = e.localizedMessage ?: "Unable to launch Razorpay Checkout."
                )
            }
            return
        }

        purchaseOrDownloadBook(user, book, paymentMethod, simulateFailure)
    }

    fun purchaseOrDownloadBook(
        user: UserProfile,
        book: BookItem,
        paymentMethod: String,
        simulateFailure: Boolean = false
    ) {
        viewModelScope.launch {
            _checkoutState.value = CheckoutUiState(isProcessing = true)
            val outcome = repository.purchaseAndDownload(user, book, paymentMethod, simulateFailure)
            handleCheckoutOutcome(user, book, outcome)
        }
    }

    private suspend fun handleCheckoutOutcome(
        user: UserProfile,
        book: BookItem,
        outcome: CheckoutOutcome
    ) {
        when (outcome) {
            is CheckoutOutcome.Success -> {
                _checkoutState.value = CheckoutUiState(
                    isProcessing = false,
                    message = if (outcome.payment.amountInr == 0) {
                        "Saved ${book.title} to Downloads for offline reading."
                    } else {
                        "Purchase complete via Razorpay! Receipt ${outcome.payment.receiptNumber} issued."
                    },
                    completedPayment = outcome.payment
                )
            }
            is CheckoutOutcome.AlreadyOwned -> {
                repository.redownloadOwnedBook(user, book)
                _checkoutState.value = CheckoutUiState(
                    isProcessing = false,
                    message = outcome.message
                )
            }
            is CheckoutOutcome.Failed -> {
                _checkoutState.value = CheckoutUiState(
                    isProcessing = false,
                    error = outcome.reason
                )
            }
        }
    }

    fun redownloadBook(user: UserProfile, book: BookItem) {
        viewModelScope.launch {
            _checkoutState.value = CheckoutUiState(isProcessing = true)
            val res = repository.redownloadOwnedBook(user, book)
            _checkoutState.value = res.fold(
                onSuccess = {
                    CheckoutUiState(
                        isProcessing = false,
                        message = "${book.title} downloaded to offline vault."
                    )
                },
                onFailure = { err ->
                    CheckoutUiState(
                        isProcessing = false,
                        error = err.localizedMessage ?: "Download failed."
                    )
                }
            )
        }
    }

    fun submitReview(user: UserProfile, bookId: String, rating: Int, comment: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.submitReview(user, bookId, rating, comment)
            onDone(res.exceptionOrNull()?.message)
        }
    }

    fun removeBookmark(bookmarkId: String) {
        viewModelScope.launch { repository.removeBookmark(userId, bookmarkId) }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(userId, id) }
    }

    fun submitSupportTicket(
        user: UserProfile,
        type: String,
        subject: String,
        description: String,
        bookId: String? = null,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.submitSupportTicket(user, type, subject, description, bookId))
        }
    }

    class Factory(
        private val userId: String,
        private val repository: LibraryRepository,
        private val razorpayBridge: RazorpayBridge? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CatalogViewModel(userId, repository, razorpayBridge) as T
    }
}
