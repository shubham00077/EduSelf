package com.example.ui.screens.student

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.ReadingSessionItem
import com.example.data.model.SupportTicketItem
import com.example.data.model.UserProfile
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.PrimaryNavy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    user: UserProfile,
    darkModePreference: String,
    sessions: List<ReadingSessionItem>,
    payments: List<PaymentItem>,
    notifications: List<NotificationItem>,
    tickets: List<SupportTicketItem>,
    settings: PlatformSettingsItem,
    onUpdateProfile: (String, String, String, String, String?) -> Unit,
    onSetDarkMode: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSubmitTicket: (String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onSwitchToAdmin: () -> Unit,
    onLogout: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showPaymentsSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf<String?>(null) }

    val unreadCount = notifications.count { !it.isReadLocal }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateProfile(
                user.fullName,
                user.mobileNumber,
                user.college,
                user.courseDegree,
                uri.toString()
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(68.dp)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            if (!user.avatarUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = user.avatarUri,
                                    contentDescription = "Profile photo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = "Select avatar",
                                        modifier = Modifier.size(34.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = AcademicGold,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = user.role.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryNavy,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit")
                        }
                    }

                    if (user.college.isNotBlank() || user.courseDegree.isNotBlank() || user.mobileNumber.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = listOf(user.college, user.courseDegree, user.mobileNumber)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (user.isAdminRole) {
            item {
                Button(
                    onClick = onSwitchToAdmin,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("profile_admin_console_button")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Admin Dashboard Console", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Theme Mode Selector
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Appearance", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val modes = listOf("system" to "System", "light" to "Light", "dark" to "Dark")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = darkModePreference == key,
                                onClick = { onSetDarkMode(key) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size)
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
            }
        }

        // Profile Navigation Rows
        item {
            ProfileMenuRow(
                icon = Icons.Filled.History,
                title = "Reading History",
                subtitle = "${sessions.size} cloud-synced reading sessions",
                onClick = { showHistorySheet = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
            ProfileMenuRow(
                icon = Icons.Filled.Payments,
                title = "My Purchases & Payment History",
                subtitle = "${payments.size} transactions & digital invoices",
                onClick = { showPaymentsSheet = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
            ProfileMenuRow(
                icon = Icons.Filled.Notifications,
                title = "Notifications",
                subtitle = if (unreadCount > 0) "$unreadCount unread updates" else "All caught up",
                badgeCount = unreadCount,
                onClick = { showNotificationsSheet = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
            ProfileMenuRow(
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                title = "Help, Support & Copyright Reports",
                subtitle = "${tickets.size} submitted requests · ${settings.supportEmail}",
                onClick = { showSupportDialog = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
            ProfileMenuRow(
                icon = Icons.Filled.PrivacyTip,
                title = "Privacy Policy",
                subtitle = settings.privacyPolicyUrl,
                onClick = { showPolicyDialog = "Privacy Policy" }
            )
            Spacer(modifier = Modifier.height(8.dp))
            ProfileMenuRow(
                icon = Icons.Filled.Gavel,
                title = "Terms & Conditions",
                subtitle = settings.termsUrl,
                onClick = { showPolicyDialog = "Terms & Conditions" }
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(user.fullName) }
        var phone by remember { mutableStateOf(user.mobileNumber) }
        var college by remember { mutableStateOf(user.college) }
        var degree by remember { mutableStateOf(user.courseDegree) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, singleLine = true)
                    OutlinedTextField(value = college, onValueChange = { college = it }, label = { Text("College / University") }, singleLine = true)
                    OutlinedTextField(value = degree, onValueChange = { degree = it }, label = { Text("Course / Degree") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, phone, college, degree, null)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showHistorySheet) {
        ReadingHistoryBottomSheet(sessions = sessions, onDismiss = { showHistorySheet = false })
    }
    if (showPaymentsSheet) {
        PaymentHistoryBottomSheet(payments = payments, onDismiss = { showPaymentsSheet = false })
    }
    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = notifications,
            onMarkRead = onMarkNotificationRead,
            onDismiss = { showNotificationsSheet = false }
        )
    }
    if (showSupportDialog) {
        SupportTicketDialog(
            onSubmit = { type, subject, desc, onDone ->
                onSubmitTicket(type, subject, desc, onDone)
            },
            onDismiss = { showSupportDialog = false }
        )
    }
    showPolicyDialog?.let { title ->
        AlertDialog(
            onDismissRequest = { showPolicyDialog = null },
            title = { Text(title) },
            text = {
                Text(
                    if (title == "Privacy Policy") {
                        "StudyShelf syncs your reading progress, bookmarks, and purchases securely via Firebase under your Google account. Personal profile details (college, degree, mobile) are never shared with third parties. Rewarded ads are strictly optional and verified per transaction."
                    } else {
                        "E-Books on StudyShelf are provided for personal educational study. Purchased PDF downloads grant a permanent personal license on your account. Redistribution or unauthorized commercial copying is prohibited."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = null }) { Text("Understood") }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badgeCount > 0) {
                Badge { Text(badgeCount.toString()) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingHistoryBottomSheet(
    sessions: List<ReadingSessionItem>,
    onDismiss: () -> Unit
) {
    val df = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Reading History", style = MaterialTheme.typography.headlineSmall)
            if (sessions.isEmpty()) {
                Text("No reading sessions recorded yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sessions, key = { it.id }) { s ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.bookTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(df.format(Date(s.startedAtMillis)), style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${(s.durationSeconds / 60).coerceAtLeast(1)} min", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentHistoryBottomSheet(
    payments: List<PaymentItem>,
    onDismiss: () -> Unit
) {
    var receiptToShow by remember { mutableStateOf<PaymentItem?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Payment History", style = MaterialTheme.typography.headlineSmall)
            if (payments.isEmpty()) {
                Text("No purchases or downloads yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(payments, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { receiptToShow = p }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.bookTitle, style = MaterialTheme.typography.titleSmall)
                                    Text("${p.receiptNumber} · ${p.paymentMethod} · ${p.status}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    text = if (p.amountInr == 0) "Free" else "₹${p.amountInr}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
    receiptToShow?.let { InvoiceDialog(it) { receiptToShow = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBottomSheet(
    notifications: List<NotificationItem>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Notifications", style = MaterialTheme.typography.headlineSmall)
            if (notifications.isEmpty()) {
                Text("No notifications yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications, key = { it.id }) { n ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (n.isReadLocal) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMarkRead(n.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    Text(n.categoryTag, style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(n.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SupportTicketDialog(
    onSubmit: (String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf("Support") }
    var subject by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Help & Copyright Desk") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val options = listOf("Support", "Copyright Complaint")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { idx, opt ->
                        SegmentedButton(
                            selected = type == opt,
                            onClick = { type = opt },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size)
                        ) {
                            Text(opt, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details") }, minLines = 3)
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(type, subject, desc) { res ->
                    if (res.isSuccess) onDismiss() else error = res.exceptionOrNull()?.message
                }
            }) { Text("Submit") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
