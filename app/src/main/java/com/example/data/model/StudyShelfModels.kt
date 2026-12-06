package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

const val SUPER_ADMIN_EMAIL = "shubhamjan297@gmail.com"
const val BROADCAST_TARGET_ALL = "__ALL__"

enum class UserRole {
    STUDENT,
    ADMIN,
    SUPER_ADMIN;

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class PdfSourceType {
    ASSET,
    LOCAL_URI,
    REMOTE_URL;

    companion object {
        fun fromRaw(raw: String): PdfSourceType =
            entries.firstOrNull { it.name == raw } ?: ASSET
    }
}

enum class PaymentStatus {
    SUCCESS,
    FAILED,
    REFUNDED;

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: SUCCESS
    }
}

enum class RefundStatus {
    NONE,
    REQUESTED,
    REFUNDED;

    companion object {
        fun fromRaw(raw: String): RefundStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class TicketStatus {
    OPEN,
    IN_REVIEW,
    RESOLVED;

    companion object {
        fun fromRaw(raw: String): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = UserRole.STUDENT.name,
    val avatarUri: String? = null,
    val mobileNumber: String = "",
    val college: String = "",
    val courseDegree: String = "",
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
) {
    val resolvedUid: String get() = uid.ifBlank { id }
    val isAdminRole: Boolean get() = role == UserRole.ADMIN.name || role == UserRole.SUPER_ADMIN.name
    val isSuperAdminRole: Boolean get() = role == UserRole.SUPER_ADMIN.name
}

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val iconKey: String = "menu_book",
    val displayOrder: Int = 0,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class SubcategoryItem(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val name: String = "",
    val enabled: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class BookItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val author: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val subcategoryName: String = "",
    val publisher: String = "",
    val publicationYear: Int = 2026,
    val language: String = "English",
    val totalPages: Int = 1,
    val fileSizeLabel: String = "1.0 MB",
    val isbn: String = "",
    val keywords: String = "",
    val coverKey: String = "cover_cs",
    val coverUri: String? = null,
    val pdfSourceType: String = PdfSourceType.ASSET.name,
    val pdfPathOrUri: String = "",
    val downloadPriceInr: Int = 0,
    val freeDownload: Boolean = true,
    val onlineReadingEnabled: Boolean = true,
    val published: Boolean = true,
    val featured: Boolean = false,
    val trending: Boolean = false,
    val ratingAvg: Double = 4.6,
    val ratingCount: Int = 0,
    val readCount: Int = 0,
    val downloadCount: Int = 0,
    val copyrightConfirmed: Boolean = true,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
) {
    val createdAtMillis: Long get() = createdAt?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class BookReviewItem(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @ServerTimestamp val createdAt: Date? = null
) {
    val createdAtMillis: Long get() = createdAt?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class ReadingProgressItem(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val continuousScroll: Boolean = true,
    val nightMode: Boolean = false,
    @ServerTimestamp val lastReadAt: Date? = null
) {
    val lastReadMillis: Long get() = lastReadAt?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val pageNumber: Int = 0,
    val note: String = "",
    @ServerTimestamp val createdAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class ReadingSessionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val durationSeconds: Int = 0,
    @ServerTimestamp val startedAt: Date? = null
) {
    val startedAtMillis: Long get() = startedAt?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class ReadingCreditItem(
    @DocumentId val id: String = "",
    val freeSecondsRemaining: Int = 0,
    val bonusSecondsRemaining: Int = 0,
    val dailyRewardsClaimed: Int = 0,
    val lastResetDate: String = "",
    val lastRewardAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class AdRewardEventItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val rewardTransactionId: String = "",
    val adUnitId: String = "",
    val grantedSeconds: Int = 0,
    val verified: Boolean = true,
    val failureReason: String? = null,
    @ServerTimestamp val createdAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val amountInr: Int = 0,
    val paymentId: String = "",
    @ServerTimestamp val purchasedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val amountInr: Int = 0,
    val paymentMethod: String = "",
    val gatewayReference: String = "",
    val receiptNumber: String = "",
    val status: String = PaymentStatus.SUCCESS.name,
    val refundStatus: String = RefundStatus.NONE.name,
    @ServerTimestamp val createdAt: Date? = null
) {
    val createdAtMillis: Long get() = createdAt?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class DownloadItem(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val localFilePath: String = "",
    val fileSizeBytes: Long = 0L,
    @ServerTimestamp val downloadedAt: Date? = null
) {
    val downloadedAtMillis: Long get() = downloadedAt?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val targetUserId: String = BROADCAST_TARGET_ALL,
    val title: String = "",
    val message: String = "",
    val categoryTag: String = "Platform",
    @ServerTimestamp val createdAt: Date? = null,
    val isReadLocal: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class SupportTicketItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val type: String = "Support",
    val subject: String = "",
    val description: String = "",
    val bookId: String? = null,
    val status: String = TicketStatus.OPEN.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class AdminActivityLogItem(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminName: String = "",
    val action: String = "",
    val targetSummary: String = "",
    @ServerTimestamp val createdAt: Date? = null
) {
    val createdAtMillis: Long get() = createdAt?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class HomeBannerSlide(
    @DocumentId val id: String = "",
    val imagePresetKey: String = "hero_library",
    val imageUrl: String? = null,
    val linkedBookId: String? = null,
    val displayOrder: Int = 1,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettingsItem(
    val platformName: String = "StudyShelf",
    val appVersion: String = "2.0.0",
    val supportEmail: String = "support@studyshelf.edu",
    val privacyPolicyUrl: String = "https://studyshelf.edu/privacy",
    val termsUrl: String = "https://studyshelf.edu/terms",
    val maxPdfUploadMb: Int = 50,
    val rewardedAdsEnabled: Boolean = true,
    val rewardMinutesPerAd: Int = 10,
    val maxRewardedAdsPerDay: Int = 10,
    val dailyFreeReadingMinutes: Int = 0,
    val rewardCooldownSeconds: Int = 15,
    val rewardExpirationHours: Int = 24,
    val rewardedAdUnitId: String = "ca-app-pub-3940256099942544/5224354917",
    val bannerAdsEnabled: Boolean = true,
    val bannerAdUnitId: String = "ca-app-pub-3940256099942544/6300978111",
    val bannerOnHome: Boolean = true,
    val bannerOnExplore: Boolean = true,
    val bannerOnDetails: Boolean = true,
    val bannerOnReader: Boolean = true,
    val playBillingEnabled: Boolean = true,
    val upiEnabled: Boolean = true,
    val razorpayEnabled: Boolean = true
)
