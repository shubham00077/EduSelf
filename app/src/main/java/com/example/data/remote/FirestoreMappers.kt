package com.example.data.remote

import com.example.data.model.AdRewardEventItem
import com.example.data.model.AdminActivityLogItem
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
import com.google.firebase.firestore.FieldValue

fun UserProfile.toCreateMap(uid: String, email: String, role: String): Map<String, Any> =
    mapOf(
        "uid" to uid,
        "fullName" to fullName.trim().ifBlank { "StudyShelf Reader" }.take(80),
        "email" to email.trim().take(160),
        "role" to role,
        "avatarUri" to avatarUri?.trim()?.take(600),
        "mobileNumber" to mobileNumber.trim().take(30),
        "college" to college.trim().take(120),
        "courseDegree" to courseDegree.trim().take(120),
        "suspended" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }

fun CategoryItem.toFirestoreMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any>(
        "name" to name.trim().take(80),
        "iconKey" to iconKey.trim().ifBlank { "menu_book" }.take(40),
        "displayOrder" to displayOrder.coerceIn(0, 999),
        "enabled" to enabled
    )
    if (isCreate || createdAt == null) {
        map["createdAt"] = FieldValue.serverTimestamp()
    } else {
        map["createdAt"] = createdAt
    }
    return map
}

fun SubcategoryItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "categoryId" to categoryId.trim(),
    "name" to name.trim().take(80),
    "enabled" to enabled
)

fun BookItem.toFirestoreMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
        "title" to title.trim().take(140),
        "author" to author.trim().take(100),
        "description" to description.trim().take(2000),
        "categoryId" to categoryId.trim(),
        "categoryName" to categoryName.trim().ifBlank { "Other" }.take(80),
        "subcategoryName" to subcategoryName.trim().take(80),
        "publisher" to publisher.trim().take(120),
        "publicationYear" to publicationYear.coerceIn(1900, 2100),
        "language" to language.trim().ifBlank { "English" }.take(40),
        "totalPages" to totalPages.coerceIn(1, 10000),
        "fileSizeLabel" to fileSizeLabel.trim().ifBlank { "1.0 MB" }.take(30),
        "isbn" to isbn.trim().take(40),
        "keywords" to keywords.trim().take(300),
        "coverKey" to coverKey.trim().ifBlank { "cover_cs" }.take(40),
        "coverUri" to coverUri?.trim()?.take(600),
        "pdfSourceType" to pdfSourceType,
        "pdfPathOrUri" to pdfPathOrUri.trim().take(600),
        "downloadPriceInr" to (if (freeDownload) 0 else downloadPriceInr.coerceIn(1, 100000)),
        "freeDownload" to freeDownload,
        "onlineReadingEnabled" to onlineReadingEnabled,
        "published" to published,
        "featured" to featured,
        "trending" to trending,
        "ratingAvg" to ratingAvg.coerceIn(0.0, 5.0),
        "ratingCount" to ratingCount.coerceAtLeast(0),
        "readCount" to readCount.coerceAtLeast(0),
        "downloadCount" to downloadCount.coerceAtLeast(0),
        "copyrightConfirmed" to copyrightConfirmed,
        "createdAt" to if (isCreate || createdAt == null) FieldValue.serverTimestamp() else createdAt,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    return map.filterValues { it != null }.mapValues { it.value!! }
}

fun BookReviewItem.toFirestoreMap(isCreate: Boolean): Map<String, Any> = mapOf(
    "bookId" to bookId,
    "userId" to userId,
    "userName" to userName.trim().ifBlank { "Student" }.take(80),
    "rating" to rating.coerceIn(1, 5),
    "comment" to comment.trim().take(800),
    "createdAt" to if (isCreate || createdAt == null) FieldValue.serverTimestamp() else createdAt
)

fun ReadingProgressItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "bookId" to bookId,
    "currentPage" to currentPage.coerceIn(0, 10000),
    "totalPages" to totalPages.coerceIn(1, 10000),
    "continuousScroll" to continuousScroll,
    "nightMode" to nightMode,
    "lastReadAt" to FieldValue.serverTimestamp()
)

fun BookmarkItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "bookId" to bookId,
    "bookTitle" to bookTitle.trim().take(140),
    "pageNumber" to pageNumber.coerceIn(0, 10000),
    "note" to note.trim().take(300),
    "createdAt" to FieldValue.serverTimestamp()
)

fun ReadingCreditItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "freeSecondsRemaining" to freeSecondsRemaining.coerceIn(0, 86400),
    "bonusSecondsRemaining" to bonusSecondsRemaining.coerceIn(0, 604800),
    "dailyRewardsClaimed" to dailyRewardsClaimed.coerceIn(0, 50),
    "lastResetDate" to lastResetDate,
    "lastRewardAtMillis" to lastRewardAtMillis.coerceAtLeast(0L),
    "expiresAtMillis" to expiresAtMillis.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun DownloadItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "bookId" to bookId,
    "bookTitle" to bookTitle.trim().take(140),
    "localFilePath" to localFilePath.take(500),
    "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
    "downloadedAt" to FieldValue.serverTimestamp()
)

fun ReadingSessionItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "bookId" to bookId,
    "bookTitle" to bookTitle.trim().take(140),
    "durationSeconds" to durationSeconds.coerceIn(1, 86400),
    "startedAt" to FieldValue.serverTimestamp()
)

fun AdRewardEventItem.toFirestoreMap(): Map<String, Any> = mapOf<String, Any?>(
    "userId" to userId,
    "userName" to userName.trim().ifBlank { "Student" }.take(80),
    "rewardTransactionId" to rewardTransactionId.take(100),
    "adUnitId" to adUnitId.take(100),
    "grantedSeconds" to grantedSeconds.coerceIn(0, 7200),
    "verified" to verified,
    "failureReason" to failureReason?.take(200),
    "createdAt" to FieldValue.serverTimestamp()
).filterValues { it != null }.mapValues { it.value!! }

fun PurchaseItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "bookId" to bookId,
    "bookTitle" to bookTitle.trim().take(140),
    "amountInr" to amountInr.coerceIn(0, 100000),
    "paymentId" to paymentId,
    "purchasedAt" to FieldValue.serverTimestamp()
)

fun PaymentItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "userName" to userName.trim().ifBlank { "Student" }.take(80),
    "userEmail" to userEmail.trim().take(160),
    "bookId" to bookId,
    "bookTitle" to bookTitle.trim().take(140),
    "amountInr" to amountInr.coerceIn(0, 100000),
    "paymentMethod" to paymentMethod.take(50),
    "gatewayReference" to gatewayReference.take(80),
    "receiptNumber" to receiptNumber.take(60),
    "status" to status,
    "refundStatus" to refundStatus,
    "createdAt" to FieldValue.serverTimestamp()
)

fun NotificationItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "targetUserId" to targetUserId,
    "title" to title.trim().take(120),
    "message" to message.trim().take(600),
    "categoryTag" to categoryTag.trim().ifBlank { "Announcement" }.take(40),
    "createdAt" to FieldValue.serverTimestamp()
)

fun SupportTicketItem.toFirestoreMap(): Map<String, Any> = mapOf<String, Any?>(
    "userId" to userId,
    "userName" to userName.trim().ifBlank { "Student" }.take(80),
    "userEmail" to userEmail.trim().take(160),
    "type" to type,
    "subject" to subject.trim().take(140),
    "description" to description.trim().take(1500),
    "bookId" to bookId,
    "status" to status,
    "adminReply" to adminReply.trim().take(1000),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
).filterValues { it != null }.mapValues { it.value!! }

fun AdminActivityLogItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "adminId" to adminId,
    "adminName" to adminName.trim().ifBlank { "Admin" }.take(80),
    "action" to action.trim().take(60),
    "targetSummary" to targetSummary.trim().take(300),
    "createdAt" to FieldValue.serverTimestamp()
)

fun HomeBannerSlide.toFirestoreMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
        "imagePresetKey" to imagePresetKey.trim().ifBlank { "hero_library" }.take(40),
        "imageUrl" to imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(600),
        "linkedBookId" to linkedBookId?.trim()?.takeIf { it.isNotBlank() }?.take(128),
        "displayOrder" to displayOrder.coerceIn(0, 999),
        "active" to active,
        "createdAt" to if (isCreate || createdAt == null) FieldValue.serverTimestamp() else createdAt
    )
    return map.filterValues { it != null }.mapValues { it.value!! }
}

fun PlatformSettingsItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "platformName" to platformName.trim().ifBlank { "StudyShelf" }.take(60),
    "appVersion" to appVersion.trim().ifBlank { "2.0.0" }.take(20),
    "supportEmail" to supportEmail.trim().ifBlank { "support@studyshelf.edu" }.take(120),
    "privacyPolicyUrl" to privacyPolicyUrl.trim().take(240),
    "termsUrl" to termsUrl.trim().take(240),
    "maxPdfUploadMb" to maxPdfUploadMb.coerceIn(1, 500),
    "rewardedAdsEnabled" to rewardedAdsEnabled,
    "rewardMinutesPerAd" to rewardMinutesPerAd.coerceIn(1, 180),
    "maxRewardedAdsPerDay" to maxRewardedAdsPerDay.coerceIn(1, 50),
    "dailyFreeReadingMinutes" to dailyFreeReadingMinutes.coerceIn(0, 240),
    "rewardCooldownSeconds" to rewardCooldownSeconds.coerceIn(0, 3600),
    "rewardExpirationHours" to rewardExpirationHours.coerceIn(1, 720),
    "rewardedAdUnitId" to rewardedAdUnitId.trim().take(120),
    "bannerAdsEnabled" to bannerAdsEnabled,
    "bannerAdUnitId" to bannerAdUnitId.trim().take(120),
    "bannerOnHome" to bannerOnHome,
    "bannerOnExplore" to bannerOnExplore,
    "bannerOnDetails" to bannerOnDetails,
    "bannerOnReader" to bannerOnReader,
    "playBillingEnabled" to playBillingEnabled,
    "upiEnabled" to upiEnabled,
    "razorpayEnabled" to razorpayEnabled
)
