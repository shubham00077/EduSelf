package com.example.data.service

import com.example.data.model.AdRewardEventItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.ReadingCreditItem
import com.example.data.remote.OperationType
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toFirestoreMap
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class RewardValidationResult {
    data class Granted(
        val addedSeconds: Int,
        val totalRemainingSeconds: Int,
        val transactionId: String
    ) : RewardValidationResult()

    data class Denied(val reason: String) : RewardValidationResult()
}

class AdMobTestGateway(
    private val firestore: FirebaseFirestore
) {
    private val dayFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = dayFormatter.format(Date())

    private fun creditPath(userId: String) = "users/$userId/reading_credits/current"

    suspend fun getOrRefreshCredits(
        userId: String,
        settings: PlatformSettingsItem
    ): ReadingCreditItem {
        val path = creditPath(userId)
        val today = todayKey()
        val now = System.currentTimeMillis()
        return try {
            val snap = firestore.document(path).get().await()
            val existing = snap.toObject(
                ReadingCreditItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            if (existing == null || existing.lastResetDate != today) {
                val fresh = ReadingCreditItem(
                    id = "current",
                    freeSecondsRemaining = settings.dailyFreeReadingMinutes * 60,
                    bonusSecondsRemaining = if (existing != null && existing.expiresAtMillis > now) {
                        existing.bonusSecondsRemaining
                    } else {
                        0
                    },
                    dailyRewardsClaimed = 0,
                    lastResetDate = today,
                    lastRewardAtMillis = existing?.lastRewardAtMillis ?: 0L,
                    expiresAtMillis = existing?.expiresAtMillis ?: 0L
                )
                firestore.document(path).set(fresh.toFirestoreMap()).await()
                fresh
            } else if (existing.bonusSecondsRemaining > 0 && existing.expiresAtMillis in 1 until now) {
                val expired = existing.copy(
                    freeSecondsRemaining = if (settings.dailyFreeReadingMinutes <= 0) 0 else existing.freeSecondsRemaining,
                    bonusSecondsRemaining = 0
                )
                firestore.document(path).set(expired.toFirestoreMap()).await()
                expired
            } else if (settings.dailyFreeReadingMinutes <= 0 && existing.freeSecondsRemaining > 0) {
                val clearedFree = existing.copy(freeSecondsRemaining = 0)
                firestore.document(path).set(clearedFree.toFirestoreMap()).await()
                clearedFree
            } else {
                existing
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            ReadingCreditItem(
                id = "current",
                freeSecondsRemaining = settings.dailyFreeReadingMinutes * 60,
                lastResetDate = today
            )
        }
    }

    suspend fun persistConsumedCredits(
        userId: String,
        updated: ReadingCreditItem
    ) {
        val path = creditPath(userId)
        try {
            firestore.document(path).set(updated.toFirestoreMap()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    fun generatePendingRewardTransactionId(): String =
        "ADMOB-TEST-TX-${UUID.randomUUID().toString().take(12).uppercase()}"

    suspend fun completeAndVerifyTestRewardedAd(
        userId: String,
        userName: String,
        rewardTransactionId: String,
        settings: PlatformSettingsItem,
        onCountdownTick: (Int) -> Unit
    ): RewardValidationResult {
        if (!settings.rewardedAdsEnabled) {
            return RewardValidationResult.Denied("Rewarded ads are currently disabled by platform admin.")
        }

        val credits = getOrRefreshCredits(userId, settings)
        if (credits.dailyRewardsClaimed >= settings.maxRewardedAdsPerDay) {
            return RewardValidationResult.Denied(
                "Daily limit of ${settings.maxRewardedAdsPerDay} rewarded ads reached. Come back tomorrow or purchase offline download."
            )
        }
        val now = System.currentTimeMillis()
        val elapsedSec = (now - credits.lastRewardAtMillis) / 1000L
        if (credits.lastRewardAtMillis > 0L && elapsedSec < settings.rewardCooldownSeconds) {
            val waitSec = settings.rewardCooldownSeconds - elapsedSec
            return RewardValidationResult.Denied("Please wait ${waitSec}s before starting another rewarded ad.")
        }

        // Simulate test-mode rewarded video ad playback (5s deterministic countdown)
        for (sec in 5 downTo 1) {
            onCountdownTick(sec)
            delay(1000L)
        }

        val eventDocId = "${userId}_$rewardTransactionId"
        val eventPath = "reward_events/$eventDocId"
        return try {
            val existingEvent = firestore.document(eventPath).get().await()
            if (existingEvent.exists()) {
                return RewardValidationResult.Denied("Duplicate reward transaction rejected.")
            }

            val addedSeconds = settings.rewardMinutesPerAd * 60
            val event = AdRewardEventItem(
                userId = userId,
                userName = userName,
                rewardTransactionId = rewardTransactionId,
                adUnitId = settings.rewardedAdUnitId,
                grantedSeconds = addedSeconds,
                verified = true
            )
            firestore.document(eventPath).set(event.toFirestoreMap()).await()

            val expiresAt = System.currentTimeMillis() + settings.rewardExpirationHours * 3600_000L
            val updatedCredits = credits.copy(
                bonusSecondsRemaining = credits.bonusSecondsRemaining + addedSeconds,
                dailyRewardsClaimed = credits.dailyRewardsClaimed + 1,
                lastRewardAtMillis = System.currentTimeMillis(),
                expiresAtMillis = expiresAt
            )
            firestore.document(creditPath(userId)).set(updatedCredits.toFirestoreMap()).await()

            RewardValidationResult.Granted(
                addedSeconds = addedSeconds,
                totalRemainingSeconds = updatedCredits.freeSecondsRemaining + updatedCredits.bonusSecondsRemaining,
                transactionId = rewardTransactionId
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, eventPath)
            RewardValidationResult.Denied(friendlyFirestoreMessage(e, "Reward verification failed."))
        }
    }
}
