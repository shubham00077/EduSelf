package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserProfile
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.PrimaryNavy
import com.example.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

private data class AdminNavTab(
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    actor: UserProfile,
    viewModel: AdminViewModel,
    onExitAdmin: () -> Unit
) {
    val books by viewModel.allBooks.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val subcategories by viewModel.allSubcategories.collectAsStateWithLifecycle()
    val banners by viewModel.allHomeBanners.collectAsStateWithLifecycle()
    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    val payments by viewModel.allPayments.collectAsStateWithLifecycle()
    val purchases by viewModel.allPurchases.collectAsStateWithLifecycle()
    val sessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val rewardEvents by viewModel.allRewardEvents.collectAsStateWithLifecycle()
    val tickets by viewModel.allTickets.collectAsStateWithLifecycle()
    val logs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var catalogSection by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(feedback.message, feedback.error) {
        val msg = feedback.error ?: feedback.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val tabs = remember {
        listOf(
            AdminNavTab("Overview", Icons.Filled.Dashboard),
            AdminNavTab("Books", Icons.AutoMirrored.Filled.MenuBook),
            AdminNavTab("Subjects", Icons.Filled.Category),
            AdminNavTab("Students", Icons.Filled.Group),
            AdminNavTab("Ads & Pay", Icons.Filled.AdsClick),
            AdminNavTab("Ops", Icons.Filled.SettingsApplications)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = PrimaryNavy,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = AcademicGold
                    ),
                    title = {
                        Column {
                            Text("StudyShelf Admin Console", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${actor.fullName} · ${actor.role.replace('_', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AcademicGold
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onExitAdmin,
                            modifier = Modifier.testTag("admin_exit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Return to Student App")
                        }
                    },
                    actions = {
                        TextButton(onClick = onExitAdmin) {
                            Text("Student View", color = AcademicGold)
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("admin_nav_${tab.label}")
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
                if (isWide) {
                    NavigationRail(
                        containerColor = PrimaryNavy,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (selectedTab) {
                        0 -> AdminDashboardScreen(
                            users = users,
                            books = books,
                            payments = payments,
                            sessions = sessions,
                            rewardEvents = rewardEvents,
                            activeBannersCount = banners.count { it.active },
                            totalBannersCount = banners.size,
                            onManageHomeSlider = {
                                catalogSection = 1
                                selectedTab = 1
                            },
                            buildCsvReport = { viewModel.generateCsvReport() },
                            onExportFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                        1 -> AdminCatalogScreen(
                            books = books,
                            categories = categories,
                            subcategories = subcategories,
                            banners = banners,
                            selectedSection = catalogSection,
                            onSectionChange = { catalogSection = it },
                            onValidatePdfUri = viewModel::validatePdfUri,
                            onFormatBytes = viewModel::formatBytes,
                            onSaveBook = { book, isNew -> viewModel.saveBook(book, isNew) },
                            onTogglePublish = viewModel::toggleBookPublish,
                            onDeleteBook = viewModel::deleteBook,
                            onSaveBanner = viewModel::saveHomeBanner,
                            onToggleBannerActive = viewModel::toggleHomeBannerActive,
                            onDeleteBanner = viewModel::deleteHomeBanner
                        )
                        2 -> AdminCategoriesScreen(
                            categories = categories,
                            subcategories = subcategories,
                            onSaveCategory = viewModel::saveCategory,
                            onDeleteCategory = viewModel::deleteCategory,
                            onSaveSubcategory = viewModel::saveSubcategory,
                            onDeleteSubcategory = viewModel::deleteSubcategory
                        )
                        3 -> AdminStudentsScreen(
                            actor = actor,
                            users = users,
                            purchases = purchases,
                            sessions = sessions,
                            payments = payments,
                            onToggleSuspend = viewModel::toggleUserSuspended,
                            onChangeRole = viewModel::changeUserRole
                        )
                        4 -> AdminAdsAndPaymentsScreen(
                            settings = settings,
                            rewardEvents = rewardEvents,
                            payments = payments,
                            onUpdateSettings = viewModel::updateSettings,
                            onRefundPayment = viewModel::processRefund
                        )
                        else -> AdminOperationsScreen(
                            settings = settings,
                            tickets = tickets,
                            logs = logs,
                            onBroadcastNotification = { t, m, tag -> viewModel.sendBroadcast(t, m, tag) },
                            onResolveTicket = viewModel::resolveTicket,
                            onUpdateSettings = viewModel::updateSettings
                        )
                    }
                }
            }
        }
    }
}
