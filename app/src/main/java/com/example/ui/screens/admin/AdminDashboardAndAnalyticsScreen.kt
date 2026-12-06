package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdRewardEventItem
import com.example.data.model.BookItem
import com.example.data.model.PaymentItem
import com.example.data.model.PaymentStatus
import com.example.data.model.ReadingSessionItem
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    books: List<BookItem>,
    payments: List<PaymentItem>,
    sessions: List<ReadingSessionItem>,
    rewardEvents: List<AdRewardEventItem>,
    activeBannersCount: Int,
    totalBannersCount: Int,
    onManageHomeSlider: () -> Unit,
    buildCsvReport: () -> String,
    onExportFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(buildCsvReport().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onExportFeedback("CSV analytics & transaction report exported.")
            }.onFailure { err ->
                onExportFeedback("Export failed: ${err.localizedMessage}")
            }
        }
    }

    val studentsCount = users.count { it.role == UserRole.STUDENT.name }
    val publishedBooksCount = books.count { it.published }
    val successPayments = payments.filter { it.status == PaymentStatus.SUCCESS.name }
    val totalRevenue = successPayments.sumOf { it.amountInr }
    val verifiedRewards = rewardEvents.count { it.verified }
    val totalDownloads = books.sumOf { it.downloadCount }

    val topBooks = remember(books) {
        books.sortedByDescending { it.readCount + it.downloadCount * 2 }.take(5)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Admin Overview", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Live Firebase KPIs & monetization analytics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        createCsvLauncher.launch("studyshelf_report_$stamp.csv")
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("admin_export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV")
                }
            }
        }

        // 2x2 KPI Cards Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminKpiCard(
                        title = "Students",
                        value = studentsCount.toString(),
                        subtitle = "${users.count { it.suspended }} suspended",
                        icon = Icons.Filled.Group,
                        accent = RoyalBlue,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        title = "E-Books",
                        value = publishedBooksCount.toString(),
                        subtitle = "${books.size} total in catalog",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        accent = AcademicGold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminKpiCard(
                        title = "Revenue",
                        value = "₹$totalRevenue",
                        subtitle = "${successPayments.size} paid orders",
                        icon = Icons.Filled.AttachMoney,
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        title = "Reads & Ads",
                        value = "${sessions.size} / $verifiedRewards",
                        subtitle = "$totalDownloads total downloads",
                        icon = Icons.Filled.Timer,
                        accent = RoyalBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Revenue & Engagement Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Top Books Engagement (Reads + Downloads)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (topBooks.isEmpty()) {
                        Text(
                            text = "Engagement bars populate as students read and download books.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxScore = topBooks.maxOf { it.readCount + it.downloadCount }.coerceAtLeast(1)
                        val barColor = MaterialTheme.colorScheme.primary
                        val dlColor = AcademicGold
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant

                        topBooks.forEach { book ->
                            val score = book.readCount + book.downloadCount
                            val ratio = score.toFloat() / maxScore.toFloat()
                            Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${book.readCount} reads · ${book.downloadCount} dl",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                ) {
                                    drawRoundRect(
                                        color = trackColor,
                                        cornerRadius = CornerRadius(8f, 8f),
                                        size = size
                                    )
                                    val readRatio = book.readCount.toFloat() / maxScore.toFloat()
                                    drawRoundRect(
                                        color = barColor,
                                        cornerRadius = CornerRadius(8f, 8f),
                                        size = Size(size.width * ratio.coerceIn(0.04f, 1f), size.height)
                                    )
                                    drawRoundRect(
                                        color = dlColor,
                                        cornerRadius = CornerRadius(8f, 8f),
                                        topLeft = Offset(size.width * readRatio, 0f),
                                        size = Size(
                                            (size.width * (ratio - readRatio)).coerceAtLeast(0f),
                                            size.height
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Rewarded Ad Activity Summary Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Rewarded Ad Verifications", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "$verifiedRewards verified · ${rewardEvents.count { !it.verified }} rejected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "${rewardEvents.sumOf { it.grantedSeconds } / 60} min",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Home Image Slider Quick-Manage Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Collections,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Home Image Slider", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "$activeBannersCount active / $totalBannersCount slides · 5s auto-slide",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onManageHomeSlider,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_manage_slider_button")
                    ) {
                        Text("Manage")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
