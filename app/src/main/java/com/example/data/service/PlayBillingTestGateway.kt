package com.example.data.service

import com.example.data.model.BookItem
import com.example.data.model.DownloadItem
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentItem
import com.example.data.model.PaymentStatus
import com.example.data.model.PurchaseItem
import com.example.data.model.RefundStatus
import com.example.data.model.UserProfile
import com.example.data.remote.OperationType
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toFirestoreMap
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed class CheckoutOutcome {
    data class Success(
        val purchase: PurchaseItem,
        val payment: PaymentItem,
        val download: DownloadItem
    ) : CheckoutOutcome()

    data class AlreadyOwned(val message: String) : CheckoutOutcome()
    data class Failed(val reason: String) : CheckoutOutcome()
}

class PlayBillingTestGateway(
    private val firestore: FirebaseFirestore,
    private val pdfEngine: PdfEngine
) {
    suspend fun purchaseAndDownloadBook(
        user: UserProfile,
        book: BookItem,
        paymentMethod: String,
        simulateFailure: Boolean = false
    ): CheckoutOutcome {
        val uid = user.resolvedUid
        val purchaseId = "${uid}_${book.id}"
        val purchasePath = "purchases/$purchaseId"

        try {
            val existingPurchase = firestore.document(purchasePath).get().await()
            if (existingPurchase.exists() && !book.freeDownload) {
                return CheckoutOutcome.AlreadyOwned("You already own ${book.title}. Downloading offline copy.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, purchasePath)
        }

        val paymentId = "pay_${UUID.randomUUID().toString().take(10)}"
        val receiptNo = "INV-2026-${(1000..9999).random()}"
        val gatewayPrefix = when {
            paymentMethod.contains("Razorpay", ignoreCase = true) -> "RZP-TEST"
            paymentMethod == "Google Play Billing" -> "GPB-TEST"
            paymentMethod == "UPI" -> "UPI-TEST"
            paymentMethod == "Debit Card" || paymentMethod == "Credit Card" -> "CARD-TEST"
            else -> "NB-TEST"
        }
        val gatewayRef = "$gatewayPrefix-${UUID.randomUUID().toString().take(8).uppercase()}"

        if (!book.freeDownload && book.downloadPriceInr > 0) {
            delay(850L)
        }

        if (simulateFailure && !book.freeDownload) {
            return recordFailedRazorpayPayment(
                user = user,
                book = book,
                paymentMethod = paymentMethod,
                reason = "Payment declined by test gateway ($gatewayRef). Please try another method.",
                explicitPaymentId = paymentId,
                explicitGatewayRef = gatewayRef,
                explicitReceipt = receiptNo
            )
        }

        return finalizeEntitlementAndDownload(
            user = user,
            book = book,
            paymentId = paymentId,
            receiptNo = receiptNo,
            gatewayRef = gatewayRef,
            paymentMethod = paymentMethod
        )
    }

    suspend fun recordVerifiedRazorpayPayment(
        user: UserProfile,
        book: BookItem,
        razorpayPaymentId: String,
        paymentMethod: String
    ): CheckoutOutcome {
        val paymentId = "pay_${UUID.randomUUID().toString().take(10)}"
        val receiptNo = "RZP-2026-${(1000..9999).random()}"
        val cleanRef = razorpayPaymentId.trim().ifBlank { "RZP-${UUID.randomUUID().toString().take(8).uppercase()}" }
        return finalizeEntitlementAndDownload(
            user = user,
            book = book,
            paymentId = paymentId,
            receiptNo = receiptNo,
            gatewayRef = cleanRef,
            paymentMethod = paymentMethod
        )
    }

    suspend fun recordFailedRazorpayPayment(
        user: UserProfile,
        book: BookItem,
        paymentMethod: String,
        reason: String,
        explicitPaymentId: String? = null,
        explicitGatewayRef: String? = null,
        explicitReceipt: String? = null
    ): CheckoutOutcome {
        val uid = user.resolvedUid
        val paymentId = explicitPaymentId ?: "pay_${UUID.randomUUID().toString().take(10)}"
        val receiptNo = explicitReceipt ?: "INV-2026-${(1000..9999).random()}"
        val gatewayRef = explicitGatewayRef ?: "RZP-ERR-${UUID.randomUUID().toString().take(8).uppercase()}"
        val failedPayment = PaymentItem(
            id = paymentId,
            userId = uid,
            userName = user.fullName,
            userEmail = user.email,
            bookId = book.id,
            bookTitle = book.title,
            amountInr = book.downloadPriceInr,
            paymentMethod = paymentMethod,
            gatewayReference = gatewayRef,
            receiptNumber = receiptNo,
            status = PaymentStatus.FAILED.name,
            refundStatus = RefundStatus.NONE.name
        )
        try {
            firestore.document("payments/$paymentId").set(failedPayment.toFirestoreMap()).await()
            val notifId = "notif_${UUID.randomUUID().toString().take(10)}"
            firestore.document("notifications/$notifId").set(
                NotificationItem(
                    targetUserId = uid,
                    title = "Payment Failed",
                    message = "Payment for ${book.title} via $paymentMethod was not completed: $reason",
                    categoryTag = "Payment"
                ).toFirestoreMap()
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "payments/$paymentId")
        }
        return CheckoutOutcome.Failed(reason)
    }

    private suspend fun finalizeEntitlementAndDownload(
        user: UserProfile,
        book: BookItem,
        paymentId: String,
        receiptNo: String,
        gatewayRef: String,
        paymentMethod: String
    ): CheckoutOutcome {
        val uid = user.resolvedUid
        val purchaseId = "${uid}_${book.id}"
        val purchasePath = "purchases/$purchaseId"

        val sourceFile = pdfEngine.resolveLocalPdfFile(
            bookId = book.id,
            sourceType = book.pdfSourceType,
            pathOrUri = book.pdfPathOrUri
        ).getOrElse { err ->
            return CheckoutOutcome.Failed(err.localizedMessage ?: "Unable to prepare PDF file for download.")
        }

        val privateCopy = pdfEngine.copyToPrivateDownloads(
            sourceFile = sourceFile,
            userId = uid,
            bookId = book.id
        )

        val amount = if (book.freeDownload) 0 else book.downloadPriceInr
        val payment = PaymentItem(
            id = paymentId,
            userId = uid,
            userName = user.fullName,
            userEmail = user.email,
            bookId = book.id,
            bookTitle = book.title,
            amountInr = amount,
            paymentMethod = if (amount == 0) "Free Entitlement" else paymentMethod,
            gatewayReference = gatewayRef,
            receiptNumber = receiptNo,
            status = PaymentStatus.SUCCESS.name,
            refundStatus = RefundStatus.NONE.name
        )
        val purchase = PurchaseItem(
            id = purchaseId,
            userId = uid,
            bookId = book.id,
            bookTitle = book.title,
            amountInr = amount,
            paymentId = paymentId
        )
        val download = DownloadItem(
            id = book.id,
            bookId = book.id,
            bookTitle = book.title,
            localFilePath = privateCopy.absolutePath,
            fileSizeBytes = privateCopy.length()
        )

        return try {
            val batch = firestore.batch()
            batch.set(firestore.document("payments/$paymentId"), payment.toFirestoreMap())
            batch.set(firestore.document(purchasePath), purchase.toFirestoreMap())
            batch.set(firestore.document("users/$uid/downloads/${book.id}"), download.toFirestoreMap())
            val notifId = "notif_${UUID.randomUUID().toString().take(10)}"
            batch.set(
                firestore.document("notifications/$notifId"),
                NotificationItem(
                    targetUserId = uid,
                    title = if (amount == 0) "Download Ready" else "Purchase Confirmed",
                    message = "${book.title} is now unlocked for offline PDF reading (Receipt $receiptNo).",
                    categoryTag = "Purchase"
                ).toFirestoreMap()
            )
            batch.commit().await()
            CheckoutOutcome.Success(purchase, payment, download)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, purchasePath)
            CheckoutOutcome.Failed(friendlyFirestoreMessage(e, "Failed to save purchase entitlement."))
        }
    }

    suspend fun downloadAlreadyOwnedBook(
        user: UserProfile,
        book: BookItem
    ): Result<DownloadItem> {
        val uid = user.resolvedUid
        val downloadPath = "users/$uid/downloads/${book.id}"
        return try {
            val sourceFile = pdfEngine.resolveLocalPdfFile(
                bookId = book.id,
                sourceType = book.pdfSourceType,
                pathOrUri = book.pdfPathOrUri
            ).getOrThrow()
            val privateCopy = pdfEngine.copyToPrivateDownloads(sourceFile, uid, book.id)
            val download = DownloadItem(
                id = book.id,
                bookId = book.id,
                bookTitle = book.title,
                localFilePath = privateCopy.absolutePath,
                fileSizeBytes = privateCopy.length()
            )
            firestore.document(downloadPath).set(download.toFirestoreMap()).await()
            Result.success(download)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, downloadPath)
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Offline PDF download failed.")))
        }
    }
}
