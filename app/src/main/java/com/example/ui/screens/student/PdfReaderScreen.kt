package com.example.ui.screens.student

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BookmarkItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.ReadingCreditItem
import com.example.ui.components.TestAdMobBanner
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.PrimaryNavy
import com.example.ui.viewmodel.ReaderUiState
import com.example.ui.viewmodel.ReaderViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    bookmarks: List<BookmarkItem>,
    settings: PlatformSettingsItem,
    credits: ReadingCreditItem?,
    onBack: () -> Unit,
    onOpenPurchase: (String) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = uiState.currentPage)
    val scope = rememberCoroutineScope()

    var showJumpDialog by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.rewardStatusMessage) {
        uiState.rewardStatusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearRewardStatusMessage()
        }
    }

    LaunchedEffect(listState.firstVisibleItemIndex, uiState.isContinuousScroll) {
        if (uiState.isContinuousScroll && !uiState.isLoading && uiState.totalPages > 0) {
            viewModel.setCurrentPage(listState.firstVisibleItemIndex)
        }
    }

    val nightFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.88f, 0f, 0f, 0f, 232f,
                    0f, -0.88f, 0f, 0f, 232f,
                    0f, 0f, -0.85f, 0f, 236f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val isCurrentBookmarked = bookmarks.any { it.pageNumber == uiState.currentPage }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (!uiState.isFullScreen) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = uiState.book?.title ?: "PDF Reader",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            if (uiState.totalPages > 0) {
                                Text(
                                    text = "Page ${uiState.currentPage + 1} of ${uiState.totalPages}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (!uiState.hasUnlimitedAccess) {
                            val min = uiState.remainingReadingSeconds / 60
                            val sec = uiState.remainingReadingSeconds % 60
                            Surface(
                                color = if (uiState.remainingReadingSeconds <= 60) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable { viewModel.openRewardPrompt() }
                                    .padding(end = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = "Time left", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "%d:%02d".format(min, sec),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { showSearchSheet = true }) {
                            Icon(Icons.Filled.Search, contentDescription = "Search PDF")
                        }
                        IconButton(onClick = { viewModel.toggleBookmarkCurrentPage() }) {
                            Icon(
                                imageVector = if (isCurrentBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Toggle bookmark",
                                tint = if (isCurrentBookmarked) AcademicGold else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleFullScreen() }) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = "Full screen")
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!uiState.isFullScreen && !uiState.isLoading && uiState.error == null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    val target = (uiState.currentPage - 1).coerceAtLeast(0)
                                    viewModel.setCurrentPage(target)
                                    if (uiState.isContinuousScroll) {
                                        scope.launch { listState.animateScrollToItem(target) }
                                    }
                                },
                                enabled = uiState.currentPage > 0
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page")
                            }

                            if (uiState.totalPages > 1) {
                                Slider(
                                    value = uiState.currentPage.toFloat(),
                                    onValueChange = { idx ->
                                        val p = idx.toInt().coerceIn(0, uiState.totalPages - 1)
                                        viewModel.setCurrentPage(p)
                                        if (uiState.isContinuousScroll) {
                                            scope.launch { listState.scrollToItem(p) }
                                        }
                                    },
                                    valueRange = 0f..(uiState.totalPages - 1).toFloat(),
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            IconButton(
                                onClick = {
                                    val target = (uiState.currentPage + 1).coerceAtMost(uiState.totalPages - 1)
                                    viewModel.setCurrentPage(target)
                                    if (uiState.isContinuousScroll) {
                                        scope.launch { listState.animateScrollToItem(target) }
                                    }
                                },
                                enabled = uiState.currentPage < uiState.totalPages - 1
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page")
                            }

                            TextButton(onClick = { showJumpDialog = true }) {
                                Text("${uiState.currentPage + 1}/${uiState.totalPages}", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.toggleScrollMode() }) {
                                Icon(
                                    imageVector = if (uiState.isContinuousScroll) Icons.Filled.SwapVert else Icons.Filled.ViewCarousel,
                                    contentDescription = "Toggle scroll mode"
                                )
                            }
                            IconButton(onClick = { viewModel.toggleNightMode() }) {
                                Icon(
                                    imageVector = if (uiState.isNightMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "Toggle night mode"
                                )
                            }
                            IconButton(onClick = { viewModel.adjustZoom(uiState.zoomScale - 0.25f) }) {
                                Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
                            }
                            Text(
                                text = "${(uiState.zoomScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall
                            )
                            IconButton(onClick = { viewModel.adjustZoom(uiState.zoomScale + 0.25f) }) {
                                Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
                            }
                            IconButton(onClick = { showBookmarksSheet = true }) {
                                Icon(Icons.Filled.Bookmarks, contentDescription = "View bookmarks")
                            }
                        }

                        if (settings.bannerAdsEnabled && settings.bannerOnReader) {
                            TestAdMobBanner(
                                adUnitId = settings.bannerAdUnitId,
                                placementLabel = "PDF Reader"
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(if (uiState.isNightMode) Color(0xFF0E131D) else Color(0xFFE7E2D8))
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Preparing PDF pages...")
                    }
                }

                uiState.error != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.error,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onBack) { Text("Back") }
                    }
                }

                uiState.isAccessExhausted -> {
                    Card(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = AcademicGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Watch Rewarded Ad to Read Online",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Online reading requires watching a short rewarded ad (+${settings.rewardMinutesPerAd} min access), or purchase the downloadable PDF via Razorpay for unlimited reading.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.openRewardPrompt() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reader_unlock_ad_button")
                            ) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Watch Ad (+${settings.rewardMinutesPerAd} min)")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            uiState.book?.let { b ->
                                if (!b.freeDownload && b.downloadPriceInr > 0) {
                                    OutlinedButton(
                                        onClick = { onOpenPurchase(b.id) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Buy via Razorpay (₹${b.downloadPriceInr})")
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    val transformModifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (zoom != 1f) {
                                    viewModel.adjustZoom(uiState.zoomScale * zoom)
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    viewModel.adjustZoom(if (uiState.zoomScale > 1.2f) 1f else 1.8f)
                                }
                            )
                        }

                    if (uiState.isContinuousScroll) {
                        LazyColumn(
                            state = listState,
                            modifier = transformModifier,
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.totalPages) { pageIdx ->
                                PdfPageSurface(
                                    pageIndex = pageIdx,
                                    cacheVersion = uiState.pageCacheVersion,
                                    zoomScale = uiState.zoomScale,
                                    colorFilter = if (uiState.isNightMode) nightFilter else null,
                                    getBitmap = { viewModel.getCachedPageBitmap(pageIdx) },
                                    requestRender = { viewModel.requestRenderPage(pageIdx) }
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = transformModifier.padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PdfPageSurface(
                                pageIndex = uiState.currentPage,
                                cacheVersion = uiState.pageCacheVersion,
                                zoomScale = uiState.zoomScale,
                                colorFilter = if (uiState.isNightMode) nightFilter else null,
                                getBitmap = { viewModel.getCachedPageBitmap(uiState.currentPage) },
                                requestRender = { viewModel.requestRenderPage(uiState.currentPage) }
                            )
                        }
                    }

                    if (uiState.isFullScreen) {
                        Surface(
                            color = PrimaryNavy.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                        ) {
                            IconButton(onClick = { viewModel.toggleFullScreen() }) {
                                Icon(
                                    imageVector = Icons.Filled.FullscreenExit,
                                    contentDescription = "Exit full screen",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showRewardPromptDialog) {
        val claimedToday = credits?.dailyRewardsClaimed ?: 0
        AlertDialog(
            onDismissRequest = {
                if (!uiState.isWatchingRewardedAd) viewModel.dismissRewardPrompt()
            },
            title = {
                Text(
                    text = if (uiState.isWatchingRewardedAd) "Test Rewarded Ad Playing..." else "Unlock Reading Access",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                if (uiState.isWatchingRewardedAd) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Reward verification in ${uiState.adCountdownSeconds}s",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "AdMob Test Unit: ${settings.rewardedAdUnitId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Watch a short rewarded ad to unlock +${settings.rewardMinutesPerAd} minutes of online PDF reading.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Daily rewards used: $claimedToday / ${settings.maxRewardedAdsPerDay}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                if (!uiState.isWatchingRewardedAd) {
                    Button(
                        onClick = { viewModel.watchVoluntaryRewardedAd() },
                        modifier = Modifier.testTag("confirm_watch_rewarded_ad")
                    ) {
                        Text("Watch Ad (+${settings.rewardMinutesPerAd} min)")
                    }
                }
            },
            dismissButton = {
                if (!uiState.isWatchingRewardedAd) {
                    TextButton(onClick = { viewModel.dismissRewardPrompt() }) {
                        Text("Not Now")
                    }
                }
            }
        )
    }

    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf((uiState.currentPage + 1).toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Go to Page (1 - ${uiState.totalPages})") },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter { ch -> ch.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    label = { Text("Page number") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    val p = ((pageInput.toIntOrNull() ?: 1) - 1).coerceIn(0, (uiState.totalPages - 1).coerceAtLeast(0))
                    viewModel.setCurrentPage(p)
                    if (uiState.isContinuousScroll) {
                        scope.launch { listState.scrollToItem(p) }
                    }
                    showJumpDialog = false
                }) { Text("Jump") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBookmarksSheet) {
        ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bookmarked Pages", style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = { viewModel.toggleBookmarkCurrentPage("Bookmarked p.${uiState.currentPage + 1}") }) {
                        Text("Bookmark p.${uiState.currentPage + 1}")
                    }
                }
                if (bookmarks.isEmpty()) {
                    Text(
                        text = "No pages bookmarked in this E-Book yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    bookmarks.forEach { bm ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setCurrentPage(bm.pageNumber)
                                    if (uiState.isContinuousScroll) {
                                        scope.launch { listState.scrollToItem(bm.pageNumber) }
                                    }
                                    showBookmarksSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Bookmark, contentDescription = null, tint = AcademicGold)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Page ${bm.pageNumber + 1}", style = MaterialTheme.typography.titleSmall)
                                    Text(bm.note, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSearchSheet) {
        var searchQuery by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showSearchSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Search Inside PDF", style = MaterialTheme.typography.headlineSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Keyword or topic") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { viewModel.searchPdf(searchQuery) }) {
                        Text("Find")
                    }
                }
                if (uiState.isSearching) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                } else if (uiState.searchHits.isEmpty()) {
                    Text(
                        text = "Enter a word (e.g. 'Chapter', 'Theorem', 'Memory') to locate matching pages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.searchHits) { hit ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setCurrentPage(hit.pageIndex)
                                        if (uiState.isContinuousScroll) {
                                            scope.launch { listState.scrollToItem(hit.pageIndex) }
                                        }
                                        showSearchSheet = false
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Page ${hit.pageIndex + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("...${hit.snippet}...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun PdfPageSurface(
    pageIndex: Int,
    cacheVersion: Int,
    zoomScale: Float,
    colorFilter: ColorFilter?,
    getBitmap: () -> Bitmap?,
    requestRender: () -> Unit
) {
    LaunchedEffect(pageIndex) {
        requestRender()
    }
    val bitmap = remember(pageIndex, cacheVersion) { getBitmap() }

    Card(
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(612f / 792f)
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
            }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "PDF Page ${pageIndex + 1}",
                    colorFilter = colorFilter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        }
    }
}
