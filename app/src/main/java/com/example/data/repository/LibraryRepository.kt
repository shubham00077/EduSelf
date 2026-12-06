package com.example.data.repository

import com.example.data.model.BROADCAST_TARGET_ALL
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
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.remote.OperationType
import com.example.data.remote.StarterCatalogData
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toFirestoreMap
import com.example.data.service.AdMobTestGateway
import com.example.data.service.CheckoutOutcome
import com.example.data.service.PdfEngine
import com.example.data.service.PdfSearchHit
import com.example.data.service.PlayBillingTestGateway
import com.example.data.service.RewardValidationResult
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.UUID

class LibraryRepository(
    private val firestore: FirebaseFirestore,
    private val pdfEngine: PdfEngine,
    private val adGateway: AdMobTestGateway,
    private val billingGateway: PlayBillingTestGateway
) {
    private inline fun <reified T : Any> observeQueryList(
        path: String,
        crossinline buildQuery: (FirebaseFirestore) -> Query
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

    private inline fun <reified T : Any> observeDocument(
        docPath: String
    ): Flow<T?> = callbackFlow {
        val registration = firestore.document(docPath).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, docPath)
                trySend(null)
                return@addSnapshotListener
            }
            val item = snapshot?.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            trySend(item)
        }
        awaitClose { registration.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        handleFirestoreError(err, OperationType.GET, docPath)
        emit(null)
    }

    fun observePublishedBooks(): Flow<List<BookItem>> =
        observeQueryList<BookItem>("books") { db ->
            db.collection("books").whereEqualTo("published", true)
        }.map { remote ->
            val source = if (remote.isEmpty()) StarterCatalogData.starterBooks() else remote
            source.sortedByDescending { it.createdAtMillis }
        }

    fun observeEnabledCategories(): Flow<List<CategoryItem>> =
        observeQueryList<CategoryItem>("categories") { db ->
            db.collection("categories")
        }.map { remote ->
            val source = if (remote.isEmpty()) StarterCatalogData.starterCategories() else remote
            source.filter { it.enabled }.sortedBy { it.displayOrder }
        }

    fun observeSubcategories(): Flow<List<SubcategoryItem>> =
        observeQueryList<SubcategoryItem>("subcategories") { db ->
            db.collection("subcategories")
        }.map { remote ->
            if (remote.isEmpty()) StarterCatalogData.starterSubcategories() else remote
        }

    fun observeActiveHomeBanners(): Flow<List<HomeBannerSlide>> =
        observeQueryList<HomeBannerSlide>("home_banners") { db ->
            db.collection("home_banners").whereEqualTo("active", true)
        }.map { remote ->
            val src = if (remote.isEmpty()) StarterCatalogData.starterHomeBanners() else remote
            src.sortedBy { it.displayOrder }
        }

    fun observeBook(bookId: String): Flow<BookItem?> =
        observeDocument<BookItem>("books/$bookId").map { remote ->
            remote ?: StarterCatalogData.starterBooks().firstOrNull { it.id == bookId }
        }

    fun observeReviews(bookId: String): Flow<List<BookReviewItem>> =
        observeQueryList<BookReviewItem>("books/$bookId/reviews") { db ->
            db.collection("books").document(bookId).collection("reviews")
        }.map { list -> list.sortedByDescending { it.createdAtMillis } }

    fun observeSettings(): Flow<PlatformSettingsItem> =
        observeDocument<PlatformSettingsItem>("platform_settings/global").map {
            it ?: PlatformSettingsItem()
        }

    fun observeUserProgress(userId: String): Flow<List<ReadingProgressItem>> =
        observeQueryList<ReadingProgressItem>("users/$userId/reading_progress") { db ->
            db.collection("users").document(userId).collection("reading_progress")
        }.map { list -> list.sortedByDescending { it.lastReadMillis } }

    fun observeBookProgress(userId: String, bookId: String): Flow<ReadingProgressItem?> =
        observeDocument("users/$userId/reading_progress/$bookId")

    fun observeUserBookmarks(userId: String): Flow<List<BookmarkItem>> =
        observeQueryList<BookmarkItem>("users/$userId/bookmarks") { db ->
            db.collection("users").document(userId).collection("bookmarks")
        }.map { list -> list.sortedByDescending { it.createdAt?.time ?: 0L } }

    fun observeBookBookmarks(userId: String, bookId: String): Flow<List<BookmarkItem>> =
        observeQueryList<BookmarkItem>("users/$userId/bookmarks") { db ->
            db.collection("users").document(userId).collection("bookmarks")
                .whereEqualTo("bookId", bookId)
        }.map { list -> list.sortedBy { it.pageNumber } }

    fun observeUserSessions(userId: String): Flow<List<ReadingSessionItem>> =
        observeQueryList<ReadingSessionItem>("reading_sessions") { db ->
            db.collection("reading_sessions").whereEqualTo("userId", userId)
        }.map { list -> list.sortedByDescending { it.startedAtMillis } }

    fun observeReadingCredits(userId: String): Flow<ReadingCreditItem?> =
        observeDocument("users/$userId/reading_credits/current")

    fun observeUserPurchases(userId: String): Flow<List<PurchaseItem>> =
        observeQueryList<PurchaseItem>("purchases") { db ->
            db.collection("purchases").whereEqualTo("userId", userId)
        }.map { list -> list.sortedByDescending { it.purchasedAt?.time ?: 0L } }

    fun observePurchase(userId: String, bookId: String): Flow<PurchaseItem?> =
        observeDocument("purchases/${userId}_$bookId")

    fun observeUserPayments(userId: String): Flow<List<PaymentItem>> =
        observeQueryList<PaymentItem>("payments") { db ->
            db.collection("payments").whereEqualTo("userId", userId)
        }.map { list -> list.sortedByDescending { it.createdAtMillis } }

    fun observeUserDownloads(userId: String): Flow<List<DownloadItem>> =
        observeQueryList<DownloadItem>("users/$userId/downloads") { db ->
            db.collection("users").document(userId).collection("downloads")
        }.map { list -> list.sortedByDescending { it.downloadedAtMillis } }

    fun observeDownload(userId: String, bookId: String): Flow<DownloadItem?> =
        observeDocument("users/$userId/downloads/$bookId")

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> {
        val notifFlow = observeQueryList<NotificationItem>("notifications") { db ->
            db.collection("notifications")
                .whereIn("targetUserId", listOf(userId, BROADCAST_TARGET_ALL))
        }
        val readIdsFlow = callbackFlow {
            val path = "users/$userId/notification_reads"
            val registration = firestore.collection(path).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptySet())
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.map { it.id }?.toSet().orEmpty())
            }
            awaitClose { registration.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, "users/$userId/notification_reads")
            emit(emptySet())
        }

        return combine(notifFlow, readIdsFlow) { notifs, readIds ->
            notifs
                .map { it.copy(isReadLocal = readIds.contains(it.id)) }
                .sortedByDescending { it.createdAt?.time ?: 0L }
        }
    }

    fun observeUserTickets(userId: String): Flow<List<SupportTicketItem>> =
        observeQueryList<SupportTicketItem>("support_tickets") { db ->
            db.collection("support_tickets").whereEqualTo("userId", userId)
        }.map { list -> list.sortedByDescending { it.createdAt?.time ?: 0L } }

    suspend fun getBookById(bookId: String): BookItem? {
        val path = "books/$bookId"
        return try {
            val snap = firestore.document(path).get().await()
            snap.toObject(BookItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: StarterCatalogData.starterBooks().firstOrNull { it.id == bookId }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            StarterCatalogData.starterBooks().firstOrNull { it.id == bookId }
        }
    }

    suspend fun getSettings(): PlatformSettingsItem {
        val path = "platform_settings/global"
        return try {
            firestore.document(path).get().await()
                .toObject(PlatformSettingsItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: PlatformSettingsItem()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            PlatformSettingsItem()
        }
    }

    suspend fun refreshCredits(userId: String): ReadingCreditItem {
        val settings = getSettings()
        return adGateway.getOrRefreshCredits(userId, settings)
    }

    suspend fun persistCreditsSnapshot(userId: String, credit: ReadingCreditItem) {
        adGateway.persistConsumedCredits(userId, credit)
    }

    fun newRewardTransactionId(): String = adGateway.generatePendingRewardTransactionId()

    suspend fun watchAndVerifyRewardedAd(
        user: UserProfile,
        txId: String,
        onTick: (Int) -> Unit
    ): RewardValidationResult {
        val settings = getSettings()
        return adGateway.completeAndVerifyTestRewardedAd(
            userId = user.resolvedUid,
            userName = user.fullName,
            rewardTransactionId = txId,
            settings = settings,
            onCountdownTick = onTick
        )
    }

    suspend fun openPdfFileForBook(book: BookItem, userId: String): Result<File> {
        val downloadPath = "users/$userId/downloads/${book.id}"
        try {
            val snap = firestore.document(downloadPath).get().await()
            val existing = snap.toObject(DownloadItem::class.java)
            if (existing != null && existing.localFilePath.isNotBlank()) {
                val f = File(existing.localFilePath)
                if (f.exists() && f.length() > 0L) {
                    return Result.success(f)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, downloadPath)
        }
        return pdfEngine.resolveLocalPdfFile(
            bookId = book.id,
            sourceType = book.pdfSourceType,
            pathOrUri = book.pdfPathOrUri
        )
    }

    suspend fun getPdfPageCount(file: File): Int = pdfEngine.getPageCount(file)

    suspend fun renderPdfPage(file: File, pageIndex: Int, targetWidthPx: Int = 1080) =
        pdfEngine.renderPage(file, pageIndex, targetWidthPx)

    suspend fun searchInPdf(file: File, query: String): List<PdfSearchHit> =
        pdfEngine.searchTextInPdf(file, query)

    suspend fun recordBookOpened(userId: String, book: BookItem) {
        val path = "users/$userId/reading_progress/${book.id}"
        try {
            val snap = firestore.document(path).get().await()
            val existing = snap.toObject(ReadingProgressItem::class.java)
            val progress = existing ?: ReadingProgressItem(
                bookId = book.id,
                currentPage = 0,
                totalPages = book.totalPages.coerceAtLeast(1)
            )
            firestore.document(path).set(progress.toFirestoreMap()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun saveReadingProgress(
        userId: String,
        bookId: String,
        pageIndex: Int,
        totalPages: Int,
        isContinuousScroll: Boolean,
        isNightMode: Boolean
    ) {
        val path = "users/$userId/reading_progress/$bookId"
        try {
            val item = ReadingProgressItem(
                bookId = bookId,
                currentPage = pageIndex.coerceIn(0, 10000),
                totalPages = totalPages.coerceAtLeast(1),
                continuousScroll = isContinuousScroll,
                nightMode = isNightMode
            )
            firestore.document(path).set(item.toFirestoreMap()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun logReadingSession(
        userId: String,
        book: BookItem,
        durationSeconds: Int
    ) {
        if (durationSeconds < 3) return
        val sessionId = "sess_${UUID.randomUUID().toString().take(10)}"
        val path = "reading_sessions/$sessionId"
        try {
            val session = ReadingSessionItem(
                userId = userId,
                bookId = book.id,
                bookTitle = book.title,
                durationSeconds = durationSeconds
            )
            firestore.document(path).set(session.toFirestoreMap()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun addOrToggleBookmark(
        userId: String,
        book: BookItem,
        pageIndex: Int,
        note: String = ""
    ) {
        val bmId = "bm_${book.id}_$pageIndex"
        val path = "users/$userId/bookmarks/$bmId"
        try {
            val bookmark = BookmarkItem(
                bookId = book.id,
                bookTitle = book.title,
                pageNumber = pageIndex,
                note = note.ifBlank { "Page ${pageIndex + 1} bookmark" }
            )
            firestore.document(path).set(bookmark.toFirestoreMap()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun removeBookmark(userId: String, bookmarkId: String) {
        val path = "users/$userId/bookmarks/$bookmarkId"
        try {
            firestore.document(path).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    suspend fun submitReview(
        user: UserProfile,
        bookId: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val cleanComment = comment.trim()
        if (cleanComment.length < 3) {
            return Result.failure(IllegalArgumentException("Please write a short review (at least 3 characters)."))
        }
        val uid = user.resolvedUid
        val path = "books/$bookId/reviews/$uid"
        return try {
            val review = BookReviewItem(
                bookId = bookId,
                userId = uid,
                userName = user.fullName,
                rating = rating.coerceIn(1, 5),
                comment = cleanComment
            )
            firestore.document(path).set(review.toFirestoreMap(isCreate = true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to post review.")))
        }
    }

    suspend fun purchaseAndDownload(
        user: UserProfile,
        book: BookItem,
        paymentMethod: String,
        simulateFailure: Boolean = false
    ): CheckoutOutcome = billingGateway.purchaseAndDownloadBook(user, book, paymentMethod, simulateFailure)

    suspend fun recordVerifiedRazorpayPayment(
        user: UserProfile,
        book: BookItem,
        razorpayPaymentId: String,
        paymentMethod: String
    ): CheckoutOutcome = billingGateway.recordVerifiedRazorpayPayment(user, book, razorpayPaymentId, paymentMethod)

    suspend fun recordFailedRazorpayPayment(
        user: UserProfile,
        book: BookItem,
        paymentMethod: String,
        reason: String
    ): CheckoutOutcome = billingGateway.recordFailedRazorpayPayment(user, book, paymentMethod, reason)

    suspend fun redownloadOwnedBook(user: UserProfile, book: BookItem): Result<DownloadItem> =
        billingGateway.downloadAlreadyOwnedBook(user, book)

    suspend fun markNotificationRead(userId: String, notifId: String) {
        val path = "users/$userId/notification_reads/$notifId"
        try {
            firestore.document(path).set(mapOf("readAt" to FieldValue.serverTimestamp())).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun submitSupportTicket(
        user: UserProfile,
        type: String,
        subject: String,
        description: String,
        bookId: String? = null
    ): Result<Unit> {
        val cleanSubject = subject.trim()
        val cleanDesc = description.trim()
        if (cleanSubject.length < 3 || cleanDesc.length < 6) {
            return Result.failure(IllegalArgumentException("Please enter a subject (min 3 chars) and description (min 6 chars)."))
        }
        val ticketId = "tkt_${UUID.randomUUID().toString().take(10)}"
        val path = "support_tickets/$ticketId"
        return try {
            val ticket = SupportTicketItem(
                userId = user.resolvedUid,
                userName = user.fullName,
                userEmail = user.email,
                type = if (type == "Copyright Complaint") "Copyright Complaint" else "Support",
                subject = cleanSubject,
                description = cleanDesc,
                bookId = bookId,
                status = TicketStatus.OPEN.name,
                adminReply = ""
            )
            firestore.document(path).set(ticket.toFirestoreMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to submit ticket.")))
        }
    }
}
