package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdRewardEventItem
import com.example.data.model.AdminActivityLogItem
import com.example.data.model.PaymentItem
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.PurchaseItem
import com.example.data.model.ReadingSessionItem
import com.example.data.model.SupportTicketItem
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminStudentsScreen(
    actor: UserProfile,
    users: List<UserProfile>,
    purchases: List<PurchaseItem>,
    sessions: List<ReadingSessionItem>,
    payments: List<PaymentItem>,
    onToggleSuspend: (UserProfile) -> Unit,
    onChangeRole: (UserProfile, UserRole) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var inspectUser by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = remember(users, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) users else users.filter {
            it.fullName.lowercase().contains(q) || it.email.lowercase().contains(q) || it.college.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Student & Account Management", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search students by name, email, or college...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.resolvedUid }) { u ->
                val uid = u.resolvedUid
                val userPurchases = purchases.count { it.userId == uid }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectUser = u },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${u.role} · $userPurchases purchases · ${if (u.suspended) "SUSPENDED" else "Active"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (u.suspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            if (u.role != UserRole.SUPER_ADMIN.name && uid != actor.resolvedUid) {
                                OutlinedButton(onClick = { onToggleSuspend(u) }) {
                                    Text(if (u.suspended) "Unblock" else "Block")
                                }
                            }
                        }
                        if (actor.role == UserRole.SUPER_ADMIN.name && uid != actor.resolvedUid && u.role != UserRole.SUPER_ADMIN.name) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = u.role == UserRole.STUDENT.name,
                                    onClick = { onChangeRole(u, UserRole.STUDENT) },
                                    label = { Text("Student") }
                                )
                                FilterChip(
                                    selected = u.role == UserRole.ADMIN.name,
                                    onClick = { onChangeRole(u, UserRole.ADMIN) },
                                    label = { Text("Admin") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectUser?.let { u ->
        val uid = u.resolvedUid
        val uPurchases = purchases.filter { it.userId == uid }
        val uSessions = sessions.filter { it.userId == uid }
        val uPayments = payments.filter { it.userId == uid }
        AlertDialog(
            onDismissRequest = { inspectUser = null },
            title = { Text(u.fullName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Email: ${u.email}", style = MaterialTheme.typography.bodySmall)
                    Text("College: ${u.college.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Degree: ${u.courseDegree.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Purchased Books: ${uPurchases.size}", style = MaterialTheme.typography.titleSmall)
                    uPurchases.take(4).forEach { Text("• ${it.bookTitle} (₹${it.amountInr})", style = MaterialTheme.typography.bodySmall) }
                    Text("Reading Sessions: ${uSessions.size}", style = MaterialTheme.typography.titleSmall)
                    Text("Payments Logged: ${uPayments.size}", style = MaterialTheme.typography.titleSmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectUser = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun AdminAdsAndPaymentsScreen(
    settings: PlatformSettingsItem,
    rewardEvents: List<AdRewardEventItem>,
    payments: List<PaymentItem>,
    onUpdateSettings: (PlatformSettingsItem) -> Unit,
    onRefundPayment: (PaymentItem) -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }
    var txSearch by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    val filteredPayments = remember(payments, txSearch, statusFilter) {
        val q = txSearch.trim().lowercase()
        payments.filter { p ->
            val matchQ = q.isEmpty() || p.receiptNumber.lowercase().contains(q) ||
                p.id.lowercase().contains(q) || p.userName.lowercase().contains(q) ||
                p.bookTitle.lowercase().contains(q)
            val matchStatus = statusFilter == "ALL" || p.status == statusFilter
            matchQ && matchStatus
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Ads & Payment Control", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rewarded Ad Monetization", style = MaterialTheme.typography.titleMedium)
                    ToggleRow("Enable Rewarded Ads", draft.rewardedAdsEnabled) {
                        draft = draft.copy(rewardedAdsEnabled = it)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Min / Ad", draft.rewardMinutesPerAd, Modifier.weight(1f)) {
                            draft = draft.copy(rewardMinutesPerAd = it)
                        }
                        NumberField("Daily Cap", draft.maxRewardedAdsPerDay, Modifier.weight(1f)) {
                            draft = draft.copy(maxRewardedAdsPerDay = it)
                        }
                        NumberField("Free Min/Day", draft.dailyFreeReadingMinutes, Modifier.weight(1f)) {
                            draft = draft.copy(dailyFreeReadingMinutes = it)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Cooldown (s)", draft.rewardCooldownSeconds, Modifier.weight(1f)) {
                            draft = draft.copy(rewardCooldownSeconds = it)
                        }
                        NumberField("Expiry (hrs)", draft.rewardExpirationHours, Modifier.weight(1f)) {
                            draft = draft.copy(rewardExpirationHours = it)
                        }
                    }
                    OutlinedTextField(
                        value = draft.rewardedAdUnitId,
                        onValueChange = { draft = draft.copy(rewardedAdUnitId = it) },
                        label = { Text("Rewarded Ad Unit ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Banner Ad Placements", style = MaterialTheme.typography.titleMedium)
                    ToggleRow("Enable Banner Ads", draft.bannerAdsEnabled) {
                        draft = draft.copy(bannerAdsEnabled = it)
                    }
                    ToggleRow("Home Banner", draft.bannerOnHome) { draft = draft.copy(bannerOnHome = it) }
                    ToggleRow("Explore & Search Banner", draft.bannerOnExplore) { draft = draft.copy(bannerOnExplore = it) }
                    ToggleRow("Book Details Banner", draft.bannerOnDetails) { draft = draft.copy(bannerOnDetails = it) }
                    ToggleRow("PDF Reader Banner", draft.bannerOnReader) { draft = draft.copy(bannerOnReader = it) }
                    OutlinedTextField(
                        value = draft.bannerAdUnitId,
                        onValueChange = { draft = draft.copy(bannerAdUnitId = it) },
                        label = { Text("Banner Ad Unit ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateSettings(draft) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Ad Configuration")
                    }
                }
            }
        }

        item {
            Text("Payment Transactions (${filteredPayments.size})", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = txSearch,
                onValueChange = { txSearch = it },
                label = { Text("Search receipt, student, or book...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", "SUCCESS", "FAILED", "REFUNDED").forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st) }
                    )
                }
            }
        }

        items(filteredPayments, key = { it.id }) { p ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.receiptNumber} · ₹${p.amountInr}", style = MaterialTheme.typography.titleSmall)
                        Text("${p.userName} · ${p.bookTitle}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${p.paymentMethod} · ${p.gatewayReference} · ${p.status}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (p.status == PaymentStatus.SUCCESS.name && p.amountInr > 0) {
                        OutlinedButton(onClick = { onRefundPayment(p) }) {
                            Text("Refund")
                        }
                    }
                }
            }
        }

        item {
            Text("Recent Reward Verification Logs (${rewardEvents.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(rewardEvents.take(10), key = { it.id }) { ev ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ev.userName} · ${if (ev.verified) "Verified" else "Rejected"}", style = MaterialTheme.typography.titleSmall)
                        Text(ev.rewardTransactionId, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("+${ev.grantedSeconds / 60}m", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun AdminOperationsScreen(
    settings: PlatformSettingsItem,
    tickets: List<SupportTicketItem>,
    logs: List<AdminActivityLogItem>,
    onBroadcastNotification: (String, String, String) -> Unit,
    onResolveTicket: (SupportTicketItem, TicketStatus, String) -> Unit,
    onUpdateSettings: (PlatformSettingsItem) -> Unit
) {
    var notifTitle by remember { mutableStateOf("") }
    var notifMessage by remember { mutableStateOf("") }
    var notifTag by remember { mutableStateOf("Announcement") }
    var draftSettings by remember(settings) { mutableStateOf(settings) }
    var selectedTicket by remember { mutableStateOf<SupportTicketItem?>(null) }
    val df = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Operations, Support & Settings", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Send Student Notification", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = notifTitle, onValueChange = { notifTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notifMessage, onValueChange = { notifMessage = it }, label = { Text("Announcement message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notifTag, onValueChange = { notifTag = it }, label = { Text("Category Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onBroadcastNotification(notifTitle, notifMessage, notifTag)
                            notifTitle = ""
                            notifMessage = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Broadcast to All Students")
                    }
                }
            }
        }

        item {
            Text("Support & Copyright Tickets (${tickets.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (tickets.isEmpty()) {
            item {
                Text("No open support or copyright tickets.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(tickets, key = { it.id }) { t ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedTicket = t },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("[${t.type}] ${t.subject}", style = MaterialTheme.typography.titleSmall)
                            Text(t.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${t.userName} (${t.userEmail})", style = MaterialTheme.typography.bodySmall)
                        Text(t.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Platform Settings", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = draftSettings.supportEmail,
                        onValueChange = { draftSettings = draftSettings.copy(supportEmail = it) },
                        label = { Text("Support Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    NumberField("Max PDF Upload (MB)", draftSettings.maxPdfUploadMb, Modifier.fillMaxWidth()) {
                        draftSettings = draftSettings.copy(maxPdfUploadMb = it)
                    }
                    ToggleRow("Razorpay Checkout Enabled", draftSettings.razorpayEnabled) {
                        draftSettings = draftSettings.copy(razorpayEnabled = it)
                    }
                    ToggleRow("Play Billing Enabled", draftSettings.playBillingEnabled) {
                        draftSettings = draftSettings.copy(playBillingEnabled = it)
                    }
                    ToggleRow("UPI Enabled", draftSettings.upiEnabled) {
                        draftSettings = draftSettings.copy(upiEnabled = it)
                    }
                    Button(
                        onClick = { onUpdateSettings(draftSettings) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Platform Settings")
                    }
                }
            }
        }

        item {
            Text("Admin Activity Audit Log (${logs.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(logs.take(15), key = { it.id }) { log ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(df.format(Date(log.createdAtMillis)), style = MaterialTheme.typography.labelSmall)
                    }
                    Text("${log.adminName}: ${log.targetSummary}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    selectedTicket?.let { t ->
        var reply by remember { mutableStateOf(t.adminReply) }
        AlertDialog(
            onDismissRequest = { selectedTicket = null },
            title = { Text("Resolve Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t.subject, style = MaterialTheme.typography.titleSmall)
                    Text(t.description, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin response") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onResolveTicket(t, TicketStatus.RESOLVED, reply)
                    selectedTicket = null
                }) { Text("Mark Resolved") }
            },
            dismissButton = {
                TextButton(onClick = { selectedTicket = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NumberField(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit
) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { txt -> onChange(txt.filter { it.isDigit() }.toIntOrNull() ?: 0) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}
