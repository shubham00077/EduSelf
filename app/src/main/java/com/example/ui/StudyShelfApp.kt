package com.example.ui

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.AppContainer
import com.example.data.model.UserProfile
import com.example.ui.screens.admin.AdminConsoleScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.auth.SuspendedAccountScreen
import com.example.ui.screens.student.BookDetailScreen
import com.example.ui.screens.student.DownloadsScreen
import com.example.ui.screens.student.ExploreScreen
import com.example.ui.screens.student.HomeScreen
import com.example.ui.screens.student.MyLibraryScreen
import com.example.ui.screens.student.NotificationsBottomSheet
import com.example.ui.screens.student.PdfReaderScreen
import com.example.ui.screens.student.ProfileScreen
import com.example.ui.theme.StudyShelfTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.ReaderViewModel

private object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val LIBRARY = "library"
    const val DOWNLOADS = "downloads"
    const val PROFILE = "profile"
    const val BOOK_DETAIL = "book_detail/{bookId}"
    const val PDF_READER = "pdf_reader/{bookId}?page={page}"
    const val ADMIN_CONSOLE = "admin_console"

    fun bookDetail(bookId: String) = "book_detail/$bookId"
    fun pdfReader(bookId: String, page: Int? = null) =
        if (page != null) "pdf_reader/$bookId?page=$page" else "pdf_reader/$bookId?page=-1"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun StudyShelfApp(container: AppContainer) {
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(container.authRepository)
    )
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val darkPref by authViewModel.darkModePreference.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        authViewModel.initializeSession(context)
    }

    val isDark = when (darkPref) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    StudyShelfTheme(darkTheme = isDark) {
        val user = currentUser
        when {
            authUiState.isSplashVisible -> {
                SplashScreen()
            }
            user == null -> {
                AuthScreen(
                    uiState = authUiState,
                    onSignInWithGoogle = { authViewModel.signInWithGoogle(context) },
                    onClearMessages = authViewModel::clearMessages
                )
            }
            user.suspended -> {
                SuspendedAccountScreen(
                    email = user.email,
                    supportEmail = "support@studyshelf.edu",
                    onLogout = authViewModel::logout
                )
            }
            else -> {
                key(user.resolvedUid) {
                    AuthenticatedShell(
                        user = user,
                        darkPref = darkPref,
                        container = container,
                        authViewModel = authViewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    user: UserProfile,
    darkPref: String,
    container: AppContainer,
    authViewModel: AuthViewModel
) {
    val context = LocalContext.current
    val uid = user.resolvedUid
    val catalogViewModel: CatalogViewModel = viewModel(
        key = "catalog_$uid",
        factory = CatalogViewModel.Factory(uid, container.libraryRepository, container.razorpayBridge)
    )

    val books by catalogViewModel.books.collectAsStateWithLifecycle()
    val filteredBooks by catalogViewModel.filteredBooks.collectAsStateWithLifecycle()
    val categories by catalogViewModel.categories.collectAsStateWithLifecycle()
    val subcategories by catalogViewModel.subcategories.collectAsStateWithLifecycle()
    val homeBanners by catalogViewModel.homeBanners.collectAsStateWithLifecycle()
    val filterState by catalogViewModel.filterState.collectAsStateWithLifecycle()
    val progressList by catalogViewModel.readingProgress.collectAsStateWithLifecycle()
    val bookmarks by catalogViewModel.bookmarks.collectAsStateWithLifecycle()
    val sessions by catalogViewModel.readingSessions.collectAsStateWithLifecycle()
    val credits by catalogViewModel.readingCredits.collectAsStateWithLifecycle()
    val purchases by catalogViewModel.purchases.collectAsStateWithLifecycle()
    val payments by catalogViewModel.payments.collectAsStateWithLifecycle()
    val downloads by catalogViewModel.downloads.collectAsStateWithLifecycle()
    val notifications by catalogViewModel.notifications.collectAsStateWithLifecycle()
    val tickets by catalogViewModel.supportTickets.collectAsStateWithLifecycle()
    val settings by catalogViewModel.settings.collectAsStateWithLifecycle()
    val recentlyViewedIds by catalogViewModel.recentlyViewedIds.collectAsStateWithLifecycle()
    val checkoutState by catalogViewModel.checkoutState.collectAsStateWithLifecycle()

    val purchasedBookIds = remember(purchases) { purchases.map { it.bookId }.toSet() }
    val unreadNotifCount = remember(notifications) { notifications.count { !it.isReadLocal } }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var showNotificationsSheet by remember { mutableStateOf(false) }

    val bottomTabs = remember {
        listOf(
            BottomNavTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            BottomNavTab(Routes.EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
            BottomNavTab(Routes.LIBRARY, "Library", Icons.AutoMirrored.Filled.LibraryBooks, Icons.AutoMirrored.Outlined.LibraryBooks),
            BottomNavTab(Routes.DOWNLOADS, "Vault", Icons.Filled.Download, Icons.Outlined.Download),
            BottomNavTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val isMainTab = bottomTabs.any { it.route == currentRoute }
    val isAdminUser = user.isAdminRole

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (isMainTab) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        navigationIcon = {
                            Image(
                                painter = painterResource(id = R.drawable.img_launcher_crest_1796574774997),
                                contentDescription = "StudyShelf Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .padding(start = 12.dp, end = 4.dp)
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { navigateToTab(Routes.HOME) }
                                    .testTag("top_nav_logo")
                            )
                        },
                        title = {
                            Column {
                                Text(
                                    text = "StudyShelf",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bottomTabs.firstOrNull { it.route == currentRoute }?.label ?: "Library",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            if (currentRoute != Routes.EXPLORE) {
                                IconButton(
                                    onClick = { navigateToTab(Routes.EXPLORE) },
                                    modifier = Modifier.testTag("top_nav_search")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = "Search Catalog"
                                    )
                                }
                            }
                            if (isAdminUser) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .clickable { navController.navigate(Routes.ADMIN_CONSOLE) }
                                        .testTag("top_nav_admin")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = "Open Admin Console",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Admin",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier.testTag("top_nav_notifications")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifCount > 0) {
                                            Badge { Text(unreadNotifCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = "Notifications"
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (isMainTab && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("bottom_nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isMainTab && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                user = user,
                                books = books,
                                categories = categories,
                                homeBanners = homeBanners,
                                progressList = progressList,
                                recentlyViewedIds = recentlyViewedIds,
                                purchasedBookIds = purchasedBookIds,
                                credits = credits,
                                settings = settings,
                                onSearchClick = { navigateToTab(Routes.EXPLORE) },
                                onCategoryClick = { catId ->
                                    catalogViewModel.selectCategory(catId)
                                    navigateToTab(Routes.EXPLORE)
                                },
                                onBookDetailsClick = { bookId ->
                                    catalogViewModel.markBookViewed(bookId)
                                    navController.navigate(Routes.bookDetail(bookId))
                                },
                                onReadBookClick = { bookId, page ->
                                    catalogViewModel.markBookViewed(bookId)
                                    navController.navigate(Routes.pdfReader(bookId, page))
                                }
                            )
                        }

                        composable(Routes.EXPLORE) {
                            ExploreScreen(
                                books = filteredBooks,
                                categories = categories,
                                subcategories = subcategories,
                                filterState = filterState,
                                purchasedBookIds = purchasedBookIds,
                                settings = settings,
                                onQueryChange = catalogViewModel::updateSearchQuery,
                                onSelectCategory = catalogViewModel::selectCategory,
                                onSelectSubcategory = catalogViewModel::selectSubcategory,
                                onSelectPriceFilter = catalogViewModel::setPriceFilter,
                                onSelectSortOption = catalogViewModel::setSortOption,
                                onClearFilters = catalogViewModel::clearFilters,
                                onBookDetailsClick = { bookId ->
                                    catalogViewModel.markBookViewed(bookId)
                                    navController.navigate(Routes.bookDetail(bookId))
                                },
                                onReadBookClick = { bookId ->
                                    catalogViewModel.markBookViewed(bookId)
                                    navController.navigate(Routes.pdfReader(bookId))
                                }
                            )
                        }

                        composable(Routes.LIBRARY) {
                            MyLibraryScreen(
                                books = books,
                                purchases = purchases,
                                progressList = progressList,
                                bookmarks = bookmarks,
                                downloads = downloads,
                                onExploreClick = { navigateToTab(Routes.EXPLORE) },
                                onBookDetailsClick = { bookId ->
                                    navController.navigate(Routes.bookDetail(bookId))
                                },
                                onOpenReader = { bookId, page ->
                                    navController.navigate(Routes.pdfReader(bookId, page))
                                },
                                onRemoveBookmark = catalogViewModel::removeBookmark
                            )
                        }

                        composable(Routes.DOWNLOADS) {
                            DownloadsScreen(
                                downloads = downloads,
                                payments = payments,
                                books = books,
                                onExploreClick = { navigateToTab(Routes.EXPLORE) },
                                onOpenReader = { bookId ->
                                    navController.navigate(Routes.pdfReader(bookId))
                                }
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                user = user,
                                darkModePreference = darkPref,
                                sessions = sessions,
                                payments = payments,
                                notifications = notifications,
                                tickets = tickets,
                                settings = settings,
                                onUpdateProfile = { name, phone, college, degree, avatar ->
                                    authViewModel.updateProfile(uid, name, phone, college, degree, avatar)
                                },
                                onSetDarkMode = authViewModel::setDarkMode,
                                onMarkNotificationRead = catalogViewModel::markNotificationRead,
                                onSubmitTicket = { type, subj, desc, onRes ->
                                    catalogViewModel.submitSupportTicket(user, type, subj, desc, null, onRes)
                                },
                                onSwitchToAdmin = {
                                    if (isAdminUser) navController.navigate(Routes.ADMIN_CONSOLE)
                                },
                                onLogout = authViewModel::logout
                            )
                        }

                        composable(
                            route = Routes.BOOK_DETAIL,
                            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                        ) { entry ->
                            val bookId = entry.arguments?.getString("bookId").orEmpty()
                            val book by catalogViewModel.observeBook(bookId).collectAsStateWithLifecycle(initialValue = null)
                            val reviews by catalogViewModel.observeBookReviews(bookId).collectAsStateWithLifecycle(initialValue = emptyList())
                            val purchase by catalogViewModel.observePurchase(bookId).collectAsStateWithLifecycle(initialValue = null)
                            val download by catalogViewModel.observeDownload(bookId).collectAsStateWithLifecycle(initialValue = null)

                            BookDetailScreen(
                                user = user,
                                book = book,
                                reviews = reviews,
                                purchase = purchase,
                                download = download,
                                checkoutState = checkoutState,
                                settings = settings,
                                isRazorpayLiveConfigured = catalogViewModel.isRazorpayConfigured(),
                                onBack = { navController.popBackStack() },
                                onReadOnline = { navController.navigate(Routes.pdfReader(bookId)) },
                                onPurchaseOrDownload = { method, fail ->
                                    book?.let {
                                        catalogViewModel.launchOrProcessRazorpayCheckout(
                                            activity = context as? Activity,
                                            user = user,
                                            book = it,
                                            paymentMethod = method,
                                            simulateFailure = fail
                                        )
                                    }
                                },
                                onRedownload = {
                                    book?.let { catalogViewModel.redownloadBook(user, it) }
                                },
                                onSubmitReview = { rating, comment, onDone ->
                                    catalogViewModel.submitReview(user, bookId, rating, comment, onDone)
                                },
                                onClearCheckoutMessages = catalogViewModel::clearCheckoutMessages
                            )
                        }

                        composable(
                            route = Routes.PDF_READER,
                            arguments = listOf(
                                navArgument("bookId") { type = NavType.StringType },
                                navArgument("page") { type = NavType.IntType; defaultValue = -1 }
                            )
                        ) { entry ->
                            val bookId = entry.arguments?.getString("bookId").orEmpty()
                            val pageArg = entry.arguments?.getInt("page")?.takeIf { it >= 0 }
                            val readerViewModel: ReaderViewModel = viewModel(
                                key = "reader_${uid}_${bookId}_${pageArg ?: -1}",
                                factory = ReaderViewModel.Factory(
                                    user = user,
                                    bookId = bookId,
                                    initialPage = pageArg,
                                    repository = container.libraryRepository
                                )
                            )
                            val readerState by readerViewModel.uiState.collectAsStateWithLifecycle()
                            val bookBookmarks by readerViewModel.bookmarks.collectAsStateWithLifecycle()
                            val readerSettings by readerViewModel.settings.collectAsStateWithLifecycle()
                            val readerCredits by readerViewModel.credits.collectAsStateWithLifecycle()

                            PdfReaderScreen(
                                viewModel = readerViewModel,
                                uiState = readerState,
                                bookmarks = bookBookmarks,
                                settings = readerSettings,
                                credits = readerCredits,
                                onBack = { navController.popBackStack() },
                                onOpenPurchase = { id ->
                                    navController.popBackStack()
                                    navController.navigate(Routes.bookDetail(id))
                                }
                            )
                        }

                        composable(Routes.ADMIN_CONSOLE) {
                            if (isAdminUser) {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_$uid",
                                    factory = AdminViewModel.Factory(user, container.adminRepository)
                                )
                                AdminConsoleScreen(
                                    actor = user,
                                    viewModel = adminViewModel,
                                    onExitAdmin = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = notifications,
            onMarkRead = catalogViewModel::markNotificationRead,
            onDismiss = { showNotificationsSheet = false }
        )
    }
}
