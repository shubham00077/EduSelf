package com.example.data.repository

import android.net.Uri
import com.example.data.model.AdRewardEventItem
import com.example.data.model.AdminActivityLogItem
import com.example.data.model.BROADCAST_TARGET_ALL
import com.example.data.model.BookItem
import com.example.data.model.CategoryItem
import com.example.data.model.HomeBannerSlide
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentItem
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.PurchaseItem
import com.example.data.model.ReadingSessionItem
import com.example.data.model.RefundStatus
import com.example.data.model.SubcategoryItem
import com.example.data.model.SupportTicketItem
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.OperationType
import com.example.data.remote.StarterCatalogData
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toFirestoreMap
import com.example.data.service.PdfEngine
import com.example.data.service.PdfValidationResult
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AdminRepository(
    private val firestore: FirebaseFirestore,
    private val pdfEngine: PdfEngine
) {
    private inline fun <reified T : Any> observeCollection(
        path: String,
        crossinline buildQuery: (FirebaseFirestore) -> Query = { db -> db.collection(path) }
    ): Flow<List<T>> = callbackFlow {
        val registration = buildQuery(firestore).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty()
            trySend(list)
        }
        awaitClose { registration.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        handleFirestoreError(err, OperationType.LIST, path)
        emit(emptyList())
    }

    fun observeAllBooks(): Flow<List<BookItem>> =
        observeCollection<BookItem>("books").map { list ->
            val src = if (list.isEmpty()) StarterCatalogData.starterBooks() else list
            src.sortedByDescending { it.createdAtMillis }
        }

    fun observeAllCategories(): Flow<List<CategoryItem>> =
        observeCollection<CategoryItem>("categories").map { list ->
            val src = if (list.isEmpty()) StarterCatalogData.starterCategories() else list
            src.sortedBy { it.displayOrder }
        }

    fun observeAllSubcategories(): Flow<List<SubcategoryItem>> =
        observeCollection<SubcategoryItem>("subcategories").map { list ->
            if (list.isEmpty()) StarterCatalogData.starterSubcategories() else list
        }

    fun observeAllHomeBanners(): Flow<List<HomeBannerSlide>> =
        observeCollection<HomeBannerSlide>("home_banners").map { list ->
            val src = if (list.isEmpty()) StarterCatalogData.starterHomeBanners() else list
            src.sortedBy { it.displayOrder }
        }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        observeCollection<UserProfile>("users").map { list ->
            list.sortedByDescending { it.createdAt?.time ?: 0L }
        }

    fun observeAllPayments(): Flow<List<PaymentItem>> =
        observeCollection<PaymentItem>("payments").map { list ->
            list.sortedByDescending { it.createdAtMillis }
        }

    fun observeAllPurchases(): Flow<List<PurchaseItem>> =
        observeCollection("purchases")

    fun observeAllSessions(): Flow<List<ReadingSessionItem>> =
        observeCollection<ReadingSessionItem>("reading_sessions").map { list ->
            list.sortedByDescending { it.startedAtMillis }
        }

    fun observeAllRewardEvents(): Flow<List<AdRewardEventItem>> =
        observeCollection<AdRewardEventItem>("reward_events").map { list ->
            list.sortedByDescending { it.createdAt?.time ?: 0L }
        }

    fun observeAllTickets(): Flow<List<SupportTicketItem>> =
        observeCollection<SupportTicketItem>("support_tickets").map { list ->
            list.sortedByDescending { it.createdAt?.time ?: 0L }
        }

    fun observeAdminLogs(): Flow<List<AdminActivityLogItem>> =
        observeCollection<AdminActivityLogItem>("admin_logs").map { list ->
            list.sortedByDescending { it.createdAtMillis }
        }

    fun observeAllNotifications(): Flow<List<NotificationItem>> =
        observeCollection<NotificationItem>("notifications").map { list ->
            list.sortedByDescending { it.createdAt?.time ?: 0L }
        }

    fun observeSettings(): Flow<PlatformSettingsItem> = callbackFlow {
        val path = "platform_settings/global"
        val registration = firestore.document(path).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, path)
                trySend(PlatformSettingsItem())
                return@addSnapshotListener
            }
            val item = snapshot?.toObject(
                PlatformSettingsItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: PlatformSettingsItem()
            trySend(item)
        }
        awaitClose { registration.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        handleFirestoreError(err, OperationType.GET, "platform_settings/global")
        emit(PlatformSettingsItem())
    }

    private fun requireAdmin(actor: UserProfile) {
        require(actor.isAdminRole) {
            "Unauthorized: Admin privileges required."
        }
    }

    private suspend fun logAction(actor: UserProfile, action: String, summary: String) {
        val logId = "log_${UUID.randomUUID().toString().take(10)}"
        val path = "admin_logs/$logId"
        try {
            val log = AdminActivityLogItem(
                adminId = actor.resolvedUid,
                adminName = actor.fullName,
                action = action,
                targetSummary = summary
            )
            firestore.document(path).set(log.toFirestoreMap()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun validateUploadedPdf(uri: Uri): PdfValidationResult {
        val settings = try {
            firestore.document("platform_settings/global").get().await()
                .toObject(PlatformSettingsItem::class.java) ?: PlatformSettingsItem()
        } catch (_: Exception) {
            PlatformSettingsItem()
        }
        return pdfEngine.validatePdfUri(uri, settings.maxPdfUploadMb)
    }

    fun formatBytes(bytes: Long): String = pdfEngine.formatFileSize(bytes)

    suspend fun saveBook(actor: UserProfile, book: BookItem, isNew: Boolean): Result<Unit> {
        return try {
            requireAdmin(actor)
            require(book.title.trim().length >= 2) { "Book title is required." }
            require(book.author.trim().length >= 2) { "Author name is required." }
            if (book.published) {
                require(book.copyrightConfirmed) {
                    "Distribution rights confirmation is required before publishing."
                }
            }
            val bookId = book.id.ifBlank { "book_${UUID.randomUUID().toString().take(8)}" }
            val normalized = book.copy(
                id = bookId,
                title = book.title.trim(),
                author = book.author.trim(),
                description = book.description.trim(),
                downloadPriceInr = if (book.freeDownload) 0 else book.downloadPriceInr.coerceAtLeast(1)
            )
            val path = "books/$bookId"
            val docExists = firestore.document(path).get().await().exists()
            firestore.document(path).set(normalized.toFirestoreMap(isCreate = !docExists)).await()

            if (isNew && normalized.published) {
                val notifId = "notif_${UUID.randomUUID().toString().take(10)}"
                firestore.document("notifications/$notifId").set(
                    NotificationItem(
                        targetUserId = BROADCAST_TARGET_ALL,
                        title = "New E-Book Published",
                        message = "${normalized.title} by ${normalized.author} is now available in ${normalized.categoryName}.",
                        categoryTag = normalized.categoryName
                    ).toFirestoreMap()
                ).await()
            }
            logAction(
                actor,
                if (isNew) "CREATE_BOOK" else "UPDATE_BOOK",
                "${normalized.title} (${if (normalized.published) "Published" else "Draft"})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "books/${book.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to save E-Book.")))
        }
    }

    suspend fun toggleBookPublish(actor: UserProfile, book: BookItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            val next = !book.published
            if (next) {
                require(book.copyrightConfirmed) { "Confirm copyright distribution rights before publishing." }
            }
            val path = "books/${book.id}"
            val updated = book.copy(published = next)
            val docExists = firestore.document(path).get().await().exists()
            firestore.document(path).set(updated.toFirestoreMap(isCreate = !docExists)).await()
            logAction(actor, if (next) "PUBLISH_BOOK" else "UNPUBLISH_BOOK", book.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "books/${book.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to update publish state.")))
        }
    }

    suspend fun deleteBook(actor: UserProfile, book: BookItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            firestore.document("books/${book.id}").delete().await()
            logAction(actor, "DELETE_BOOK", "${book.title} (${book.id})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "books/${book.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to delete book.")))
        }
    }

    suspend fun saveCategory(actor: UserProfile, category: CategoryItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            require(category.name.trim().isNotEmpty()) { "Category name cannot be empty." }
            val catId = category.id.ifBlank { "cat_${UUID.randomUUID().toString().take(8)}" }
            val path = "categories/$catId"
            val docExists = firestore.document(path).get().await().exists()
            firestore.document(path).set(category.toFirestoreMap(isCreate = !docExists)).await()
            logAction(actor, "SAVE_CATEGORY", category.name.trim())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "categories/${category.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to save category.")))
        }
    }

    suspend fun deleteCategory(actor: UserProfile, category: CategoryItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            firestore.document("categories/${category.id}").delete().await()
            logAction(actor, "DELETE_CATEGORY", category.name)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "categories/${category.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to delete category.")))
        }
    }

    suspend fun saveSubcategory(actor: UserProfile, subcategory: SubcategoryItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            require(subcategory.name.trim().isNotEmpty()) { "Subcategory name cannot be empty." }
            val subId = subcategory.id.ifBlank { "sub_${UUID.randomUUID().toString().take(8)}" }
            firestore.document("subcategories/$subId").set(subcategory.toFirestoreMap()).await()
            logAction(actor, "SAVE_SUBCATEGORY", subcategory.name.trim())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "subcategories/${subcategory.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to save subcategory.")))
        }
    }

    suspend fun deleteSubcategory(actor: UserProfile, subcategory: SubcategoryItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            firestore.document("subcategories/${subcategory.id}").delete().await()
            logAction(actor, "DELETE_SUBCATEGORY", subcategory.name)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "subcategories/${subcategory.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to delete subcategory.")))
        }
    }

    suspend fun saveHomeBanner(actor: UserProfile, slide: HomeBannerSlide): Result<Unit> {
        return try {
            requireAdmin(actor)
            val bannerId = slide.id.ifBlank { "banner_${UUID.randomUUID().toString().take(8)}" }
            val normalized = slide.copy(id = bannerId)
            val path = "home_banners/$bannerId"
            val docExists = firestore.document(path).get().await().exists()
            firestore.document(path).set(normalized.toFirestoreMap(isCreate = !docExists)).await()
            logAction(actor, if (docExists) "UPDATE_HOME_BANNER" else "CREATE_HOME_BANNER", "Order #${normalized.displayOrder} (${normalized.imagePresetKey})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "home_banners/${slide.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to save home slider image.")))
        }
    }

    suspend fun toggleHomeBannerActive(actor: UserProfile, slide: HomeBannerSlide): Result<Unit> {
        return saveHomeBanner(actor, slide.copy(active = !slide.active))
    }

    suspend fun deleteHomeBanner(actor: UserProfile, slide: HomeBannerSlide): Result<Unit> {
        return try {
            requireAdmin(actor)
            firestore.document("home_banners/${slide.id}").delete().await()
            logAction(actor, "DELETE_HOME_BANNER", "Banner ${slide.id}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "home_banners/${slide.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to delete home slider image.")))
        }
    }

    suspend fun toggleUserSuspended(actor: UserProfile, target: UserProfile): Result<Unit> {
        val targetUid = target.resolvedUid
        return try {
            requireAdmin(actor)
            require(targetUid != actor.resolvedUid) { "You cannot suspend your own active admin account." }
            require(target.role != UserRole.SUPER_ADMIN.name) { "Super Admin accounts cannot be suspended." }
            val next = !target.suspended
            firestore.document("users/$targetUid").update(
                mapOf(
                    "suspended" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAction(actor, if (next) "SUSPEND_USER" else "ACTIVATE_USER", "${target.fullName} (${target.email})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to update user status.")))
        }
    }

    suspend fun setUserRole(actor: UserProfile, target: UserProfile, role: UserRole): Result<Unit> {
        val targetUid = target.resolvedUid
        return try {
            require(actor.isSuperAdminRole) {
                "Only Super Admin can promote or demote admin accounts."
            }
            require(targetUid != actor.resolvedUid) { "Cannot modify your own Super Admin role." }
            require(role == UserRole.STUDENT || role == UserRole.ADMIN) { "Target role must be STUDENT or ADMIN." }

            firestore.document("users/$targetUid").update(
                mapOf(
                    "role" to role.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val adminMarkerRef = firestore.document("admins/$targetUid")
            if (role == UserRole.ADMIN) {
                adminMarkerRef.set(
                    mapOf(
                        "uid" to targetUid,
                        "role" to UserRole.ADMIN.name,
                        "grantedBy" to actor.resolvedUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                adminMarkerRef.delete().await()
            }

            logAction(actor, "CHANGE_ROLE", "${target.email} -> ${role.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to update user role.")))
        }
    }

    suspend fun updateSettings(actor: UserProfile, settings: PlatformSettingsItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            firestore.document("platform_settings/global").set(settings.toFirestoreMap()).await()
            logAction(
                actor,
                "UPDATE_SETTINGS",
                "Rewarded=${settings.rewardedAdsEnabled} (${settings.rewardMinutesPerAd}m), Banner=${settings.bannerAdsEnabled}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platform_settings/global")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to update platform settings.")))
        }
    }

    suspend fun processRefund(actor: UserProfile, payment: PaymentItem): Result<Unit> {
        return try {
            requireAdmin(actor)
            require(payment.status == PaymentStatus.SUCCESS.name) { "Only successful payments can be refunded." }
            firestore.document("payments/${payment.id}").update(
                mapOf(
                    "status" to PaymentStatus.REFUNDED.name,
                    "refundStatus" to RefundStatus.REFUNDED.name
                )
            ).await()
            firestore.document("purchases/${payment.userId}_${payment.bookId}").delete().await()
            val notifId = "notif_${UUID.randomUUID().toString().take(10)}"
            firestore.document("notifications/$notifId").set(
                NotificationItem(
                    targetUserId = payment.userId,
                    title = "Refund Processed",
                    message = "Refund of ₹${payment.amountInr} for ${payment.bookTitle} (${payment.receiptNumber}) has been issued.",
                    categoryTag = "Payment"
                ).toFirestoreMap()
            ).await()
            logAction(actor, "REFUND_PAYMENT", "${payment.receiptNumber} (₹${payment.amountInr})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payments/${payment.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to process refund.")))
        }
    }

    suspend fun sendBroadcastNotification(
        actor: UserProfile,
        title: String,
        message: String,
        categoryTag: String
    ): Result<Unit> {
        return try {
            requireAdmin(actor)
            require(title.trim().length >= 3 && message.trim().length >= 5) {
                "Enter both a notification title (min 3 chars) and message (min 5 chars)."
            }
            val notifId = "notif_${UUID.randomUUID().toString().take(10)}"
            firestore.document("notifications/$notifId").set(
                NotificationItem(
                    targetUserId = BROADCAST_TARGET_ALL,
                    title = title.trim(),
                    message = message.trim(),
                    categoryTag = categoryTag.ifBlank { "Announcement" }
                ).toFirestoreMap()
            ).await()
            logAction(actor, "BROADCAST_NOTIFICATION", title.trim())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to send notification.")))
        }
    }

    suspend fun resolveTicket(
        actor: UserProfile,
        ticket: SupportTicketItem,
        status: TicketStatus,
        reply: String
    ): Result<Unit> {
        return try {
            requireAdmin(actor)
            firestore.document("support_tickets/${ticket.id}").update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to reply.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val notifId = "notif_${UUID.randomUUID().toString().take(10)}"
            firestore.document("notifications/$notifId").set(
                NotificationItem(
                    targetUserId = ticket.userId,
                    title = "Support Ticket ${status.name.replace('_', ' ')}",
                    message = "Update on '${ticket.subject}': ${reply.trim().ifBlank { "Status updated to ${status.name}." }}",
                    categoryTag = "Support"
                ).toFirestoreMap()
            ).await()
            logAction(actor, "UPDATE_TICKET", "${ticket.subject} -> ${status.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "support_tickets/${ticket.id}")
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to update support ticket.")))
        }
    }

    fun buildTransactionsCsv(payments: List<PaymentItem>): String {
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Receipt,TransactionId,Student,Email,Book,AmountINR,Method,GatewayRef,Status,RefundStatus,Timestamp")
        payments.forEach { p ->
            val ts = df.format(Date(p.createdAtMillis))
            val safeBook = p.bookTitle.replace(",", " ")
            val safeName = p.userName.replace(",", " ")
            sb.appendLine(
                "${p.receiptNumber},${p.id},$safeName,${p.userEmail},$safeBook,${p.amountInr},${p.paymentMethod},${p.gatewayReference},${p.status},${p.refundStatus},$ts"
            )
        }
        return sb.toString()
    }
}
