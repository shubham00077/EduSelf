package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BookItem
import com.example.data.model.BookReviewItem
import com.example.data.model.DownloadItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.PurchaseItem
import com.example.data.model.UserProfile
import com.example.ui.components.BookCoverArt
import com.example.ui.components.TestAdMobBanner
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.CheckoutUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    user: UserProfile,
    book: BookItem?,
    reviews: List<BookReviewItem>,
    purchase: PurchaseItem?,
    download: DownloadItem?,
    checkoutState: CheckoutUiState,
    settings: PlatformSettingsItem,
    isRazorpayLiveConfigured: Boolean,
    onBack: () -> Unit,
    onReadOnline: () -> Unit,
    onPurchaseOrDownload: (String, Boolean) -> Unit,
    onRedownload: () -> Unit,
    onSubmitReview: (Int, String, (String?) -> Unit) -> Unit,
    onClearCheckoutMessages: () -> Unit
) {
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var reviewError by remember { mutableStateOf<String?>(null) }

    val isFree = book?.let { it.freeDownload || it.downloadPriceInr == 0 } ?: true
    val isOwned = purchase != null || isFree

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(book?.title ?: "E-Book Details", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            if (book != null) {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onReadOnline,
                            enabled = book.onlineReadingEnabled,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("detail_read_online_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (book.onlineReadingEnabled) "Read Online" else "Disabled")
                        }

                        OutlinedButton(
                            onClick = {
                                if (purchase != null) {
                                    onRedownload()
                                } else if (isFree) {
                                    onPurchaseOrDownload("Free Entitlement", false)
                                } else {
                                    onClearCheckoutMessages()
                                    showCheckoutSheet = true
                                }
                            },
                            enabled = !checkoutState.isProcessing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("detail_download_buy_button")
                        ) {
                            Icon(
                                imageVector = if (download != null) Icons.Filled.CheckCircle else Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    download != null -> "Re-Download"
                                    purchase != null || isFree -> "Download PDF"
                                    else -> "Buy ₹${book.downloadPriceInr}"
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (book == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Cover & Title Showcase Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        BookCoverArt(
                            book = book,
                            isPurchased = purchase != null,
                            modifier = Modifier
                                .width(134.dp)
                                .height(192.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = book.categoryName + if (book.subcategoryName.isNotBlank()) " · ${book.subcategoryName}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "by ${book.author}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Rating",
                                    tint = AcademicGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${"%.1f".format(book.ratingAvg)} (${book.ratingCount} reviews)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = if (isOwned) EmeraldContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = when {
                                        download != null -> "Downloaded Offline"
                                        purchase != null -> "Purchased · Ready to Download"
                                        isFree -> "Free Download (₹0)"
                                        else -> "Download Price: ₹${book.downloadPriceInr}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isOwned) EmeraldSuccess else MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (checkoutState.message != null) {
                item {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = checkoutState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            if (checkoutState.error != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = checkoutState.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Description & Metadata Grid
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Overview & Edition Specs", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = book.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        MetadataPair("Publisher", "${book.publisher} (${book.publicationYear})")
                        MetadataPair("Language", book.language)
                        MetadataPair("Pages & Size", "${book.totalPages} pages · ${book.fileSizeLabel}")
                        if (book.isbn.isNotBlank()) {
                            MetadataPair("ISBN", book.isbn)
                        }
                        MetadataPair(
                            "Online Access",
                            if (book.onlineReadingEnabled) "Available (Unlock via Rewarded Ad)" else "Unavailable"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Authorized Academic Distribution · Protected Offline Vault",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Banner Ad on Book Details
            if (settings.bannerAdsEnabled && settings.bannerOnDetails) {
                item {
                    TestAdMobBanner(
                        adUnitId = settings.bannerAdUnitId,
                        placementLabel = "Book Details"
                    )
                }
            }

            // Reviews Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student Reviews (${reviews.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(onClick = { reviewError = null; showReviewDialog = true }) {
                        Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Write Review")
                    }
                }
            }

            if (reviews.isEmpty()) {
                item {
                    Text(
                        text = "No student reviews yet. Share your study experience!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(reviews, key = { it.id }) { rev ->
                    val df = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(rev.userName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "★".repeat(rev.rating) + " · ${df.format(Date(rev.createdAtMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcademicGold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = rev.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutSheet && book != null) {
        CheckoutBottomSheet(
            user = user,
            book = book,
            settings = settings,
            isRazorpayLiveConfigured = isRazorpayLiveConfigured,
            isProcessing = checkoutState.isProcessing,
            onDismiss = { showCheckoutSheet = false },
            onPay = { method, simulateFail ->
                onPurchaseOrDownload(method, simulateFail)
                showCheckoutSheet = false
            }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate & Review Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) AcademicGold else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Your review") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (reviewError != null) {
                        Text(
                            text = reviewError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(rating, comment) { err ->
                        if (err == null) showReviewDialog = false else reviewError = err
                    }
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
    user: UserProfile,
    book: BookItem,
    settings: PlatformSettingsItem,
    isRazorpayLiveConfigured: Boolean,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onPay: (String, Boolean) -> Unit
) {
    val methods = buildList {
        if (settings.razorpayEnabled) add("Razorpay (UPI / Cards / NetBanking)")
        if (settings.upiEnabled) add("UPI")
        add("Debit Card")
        add("Credit Card")
        add("Net Banking")
        if (settings.playBillingEnabled) add("Google Play Billing")
    }
    var selectedMethod by remember { mutableStateOf(methods.firstOrNull() ?: "Razorpay (UPI / Cards / NetBanking)") }
    var simulateFailure by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Razorpay Secure Checkout", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${book.title} · Cloud-synced entitlement for ${user.email}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isRazorpayLiveConfigured) {
                        "Razorpay Key configured · Opens native Razorpay payment sheet"
                    } else {
                        "Razorpay Sandbox Mode · Configure RAZORPAY_KEY_ID in AI Studio Secrets for live gateway"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total Payable", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "₹${book.downloadPriceInr}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text("Select Payment Method", style = MaterialTheme.typography.titleSmall)
            methods.forEach { method ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selectedMethod == method) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedMethod = method }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(method, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = simulateFailure,
                    onCheckedChange = { simulateFailure = it }
                )
                Text(
                    text = "Simulate test gateway decline (QA check)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onPay(selectedMethod, simulateFailure) },
                enabled = !isProcessing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("checkout_confirm_button")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        if (selectedMethod.contains("Razorpay", ignoreCase = true)) {
                            "Pay ₹${book.downloadPriceInr} via Razorpay"
                        } else {
                            "Pay ₹${book.downloadPriceInr} & Download"
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MetadataPair(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
