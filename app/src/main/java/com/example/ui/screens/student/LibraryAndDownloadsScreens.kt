package com.example.ui.screens.student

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.BookmarkItem
import com.example.data.model.DownloadItem
import com.example.data.model.PaymentItem
import com.example.data.model.PaymentStatus
import com.example.data.model.PurchaseItem
import com.example.data.model.ReadingProgressItem
import com.example.ui.components.BookListRowCard
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyLibraryScreen(
    books: List<BookItem>,
    purchases: List<PurchaseItem>,
    progressList: List<ReadingProgressItem>,
    bookmarks: List<BookmarkItem>,
    downloads: List<DownloadItem>,
    onExploreClick: () -> Unit,
    onBookDetailsClick: (String) -> Unit,
    onOpenReader: (String, Int?) -> Unit,
    onRemoveBookmark: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 Purchased, 1 History, 2 Bookmarks, 3 Offline
    val tabs = listOf("Purchased", "History", "Bookmarks", "Offline")

    val purchasedIds = purchases.map { it.bookId }.toSet()
    val purchasedBooks = books.filter { purchasedIds.contains(it.id) }
    val recentBooks = progressList.mapNotNull { p ->
        books.firstOrNull { it.id == p.bookId }?.let { it to p }
    }
    val downloadedIds = downloads.map { it.bookId }.toSet()
    val downloadedBooks = books.filter { downloadedIds.contains(it.id) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "My Library",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "${purchasedBooks.size} purchased · ${bookmarks.size} bookmarks · ${downloadedBooks.size} offline",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("library_tab_$label")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (purchasedBooks.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No Purchased Books Yet",
                                subtitle = "Books you purchase unlock permanent offline PDF downloads and unlimited reading.",
                                actionLabel = "Browse Catalog",
                                onAction = onExploreClick
                            )
                        }
                    } else {
                        items(purchasedBooks, key = { it.id }) { book ->
                            BookListRowCard(
                                book = book,
                                isPurchased = true,
                                onClick = { onBookDetailsClick(book.id) },
                                onPrimaryAction = { onOpenReader(book.id, null) },
                                primaryActionLabel = "Read Book"
                            )
                        }
                    }
                }

                1 -> {
                    if (recentBooks.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No Reading History",
                                subtitle = "Start reading any E-Book to automatically save your page progress to the cloud.",
                                actionLabel = "Explore Books",
                                onAction = onExploreClick
                            )
                        }
                    } else {
                        items(recentBooks, key = { it.first.id }) { (book, prog) ->
                            val frac = (prog.currentPage + 1).toFloat() / prog.totalPages.coerceAtLeast(1)
                            BookListRowCard(
                                book = book,
                                isPurchased = purchasedIds.contains(book.id),
                                progressFraction = frac,
                                onClick = { onBookDetailsClick(book.id) },
                                onPrimaryAction = { onOpenReader(book.id, prog.currentPage) },
                                primaryActionLabel = "Resume p.${prog.currentPage + 1}"
                            )
                        }
                    }
                }

                2 -> {
                    if (bookmarks.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No Bookmarks Saved",
                                subtitle = "Tap the bookmark icon inside the PDF reader to jump back to key pages anytime."
                            )
                        }
                    } else {
                        items(bookmarks, key = { it.id }) { bm ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenReader(bm.bookId, bm.pageNumber) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bookmark,
                                            contentDescription = "Bookmark",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bm.bookTitle,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Page ${bm.pageNumber + 1} · ${bm.note}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRemoveBookmark(bm.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove bookmark"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (downloadedBooks.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No Offline PDFs",
                                subtitle = "Download free or purchased books from their details page to read offline.",
                                actionLabel = "Find Free PDFs",
                                onAction = onExploreClick
                            )
                        }
                    } else {
                        items(downloadedBooks, key = { it.id }) { book ->
                            BookListRowCard(
                                book = book,
                                isPurchased = true,
                                onClick = { onBookDetailsClick(book.id) },
                                onPrimaryAction = { onOpenReader(book.id, null) },
                                primaryActionLabel = "Open Offline PDF"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    downloads: List<DownloadItem>,
    payments: List<PaymentItem>,
    books: List<BookItem>,
    onExploreClick: () -> Unit,
    onOpenReader: (String) -> Unit
) {
    var selectedReceipt by remember { mutableStateOf<PaymentItem?>(null) }
    val df = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Offline Vault & Receipts",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Authorized offline PDF files stored in private app storage",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (downloads.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No Downloaded PDFs",
                        subtitle = "Download free academic books or purchase downloadable PDFs to build your offline shelf.",
                        actionLabel = "Browse Books",
                        onAction = onExploreClick
                    )
                }
            } else {
                items(downloads, key = { it.bookId.ifBlank { it.id } }) { dl ->
                    val book = books.firstOrNull { it.id == dl.bookId }
                    val payment = payments.firstOrNull { it.bookId == dl.bookId && it.status == PaymentStatus.SUCCESS.name }
                    val sizeKb = (dl.fileSizeBytes / 1024L).coerceAtLeast(1)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = EmeraldContainer,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DownloadDone,
                                            contentDescription = "Downloaded",
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = dl.bookTitle,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${book?.author ?: "StudyShelf"} · ${sizeKb} KB · ${df.format(Date(dl.downloadedAtMillis))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenReader(dl.bookId) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Read Offline")
                                }
                                if (payment != null) {
                                    OutlinedButton(
                                        onClick = { selectedReceipt = payment },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                            contentDescription = "Receipt",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Receipt")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedReceipt?.let { receipt ->
        InvoiceDialog(
            payment = receipt,
            onDismiss = { selectedReceipt = null }
        )
    }
}

@Composable
fun InvoiceDialog(
    payment: PaymentItem,
    onDismiss: () -> Unit
) {
    val df = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment Receipt", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReceiptLine("Receipt No", payment.receiptNumber)
                ReceiptLine("Book", payment.bookTitle)
                ReceiptLine("Amount", if (payment.amountInr == 0) "Free (₹0)" else "₹${payment.amountInr}")
                ReceiptLine("Method", payment.paymentMethod)
                ReceiptLine("Gateway Ref", payment.gatewayReference)
                ReceiptLine("Status", payment.status)
                if (payment.refundStatus != "NONE") {
                    ReceiptLine("Refund", payment.refundStatus)
                }
                ReceiptLine("Date", df.format(Date(payment.createdAtMillis)))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ReceiptLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
            fontWeight = FontWeight.SemiBold
        )
    }
}
