package com.example.data.repository

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.local.SessionDataStore
import com.example.data.model.SUPER_ADMIN_EMAIL
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.OperationType
import com.example.data.remote.StarterCatalogData
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.toCreateMap
import com.example.data.remote.toFirestoreMap
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository(
    private val appContext: Context,
    private val firestore: FirebaseFirestore,
    private val sessionDataStore: SessionDataStore
) {
    private val auth: FirebaseAuth = Firebase.auth

    val darkModePreferenceFlow: Flow<String> = sessionDataStore.darkModePreferenceFlow

    val firebaseUserFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserFlow: Flow<UserProfile?> = firebaseUserFlow.flatMapLatest { fbUser ->
        if (fbUser == null) {
            flowOf(null)
        } else {
            observeUserProfile(fbUser)
        }
    }

    private fun observeUserProfile(fbUser: FirebaseUser): Flow<UserProfile?> = callbackFlow {
        val docPath = "users/${fbUser.uid}"
        val registration = firestore.document(docPath)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, docPath)
                    trySend(
                        UserProfile(
                            id = fbUser.uid,
                            uid = fbUser.uid,
                            fullName = fbUser.displayName ?: "StudyShelf Reader",
                            email = fbUser.email.orEmpty(),
                            role = if (fbUser.email.equals(SUPER_ADMIN_EMAIL, true) && fbUser.isEmailVerified) {
                                UserRole.SUPER_ADMIN.name
                            } else {
                                UserRole.STUDENT.name
                            },
                            avatarUri = fbUser.photoUrl?.toString()
                        )
                    )
                    return@addSnapshotListener
                }
                val mapped = snapshot?.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                trySend(mapped)
            }
        awaitClose { registration.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        handleFirestoreError(err, OperationType.GET, "users/${fbUser.uid}")
        emit(null)
    }

    suspend fun trySilentGoogleSignIn(context: Context): Result<UserProfile?> {
        if (auth.currentUser != null) {
            return ensureUserDocument(auth.currentUser!!)
        }
        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(context.getString(R.string.default_web_client_id))
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(context = context, request = request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val authResult = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(googleCred.idToken, null)
                ).await()
                val fbUser = authResult.user
                    ?: return Result.failure(IllegalStateException("Google authentication succeeded without a user."))
                ensureUserDocument(fbUser)
            } else {
                Result.success(null)
            }
        } catch (_: NoCredentialException) {
            Result.success(null)
        } catch (_: GetCredentialCancellationException) {
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(null)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<UserProfile> {
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val signInOption = GetSignInWithGoogleOption.Builder(
                activityContext.getString(R.string.default_web_client_id)
            ).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val response = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            val credential = response.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(IllegalStateException("Unsupported credential type returned."))
            }
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            val fbUser = authResult.user
                ?: return Result.failure(IllegalStateException("Failed to resolve authenticated Firebase user."))

            val ensured = ensureUserDocument(fbUser).getOrElse { return Result.failure(it) }
            Result.success(ensured!!)
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Google Sign-In was cancelled."))
        } catch (e: NoCredentialException) {
            Result.failure(IllegalStateException("No Google account available on this device. Add a Google account in device settings."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Google Sign-In failed. Please try again.")))
        }
    }

    suspend fun ensureUserDocument(fbUser: FirebaseUser): Result<UserProfile?> {
        val userPath = "users/${fbUser.uid}"
        return try {
            val docRef = firestore.document(userPath)
            val snap = docRef.get().await()
            val isBootstrappedSuperAdmin =
                fbUser.email.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) && fbUser.isEmailVerified

            val profile = if (!snap.exists()) {
                val role = if (isBootstrappedSuperAdmin) UserRole.SUPER_ADMIN.name else UserRole.STUDENT.name
                val newProfile = UserProfile(
                    id = fbUser.uid,
                    uid = fbUser.uid,
                    fullName = fbUser.displayName?.trim()?.takeIf { it.length >= 2 } ?: "StudyShelf Reader",
                    email = fbUser.email.orEmpty(),
                    role = role,
                    avatarUri = fbUser.photoUrl?.toString(),
                    college = if (isBootstrappedSuperAdmin) "StudyShelf Academic Council" else "",
                    courseDegree = if (isBootstrappedSuperAdmin) "Platform Administrator" else ""
                )
                docRef.set(
                    newProfile.toCreateMap(
                        uid = fbUser.uid,
                        email = fbUser.email.orEmpty(),
                        role = role
                    )
                ).await()
                newProfile
            } else {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(
                        id = fbUser.uid,
                        uid = fbUser.uid,
                        fullName = fbUser.displayName ?: "StudyShelf Reader",
                        email = fbUser.email.orEmpty()
                    )
            }

            if (isBootstrappedSuperAdmin || profile.isAdminRole) {
                ensureAdminMarkerAndSeedCatalog(fbUser.uid, profile.fullName, profile.role)
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Unable to sync your StudyShelf profile.")))
        }
    }

    private suspend fun ensureAdminMarkerAndSeedCatalog(uid: String, fullName: String, role: String) {
        try {
            val adminDocPath = "admins/$uid"
            val adminRef = firestore.document(adminDocPath)
            if (!adminRef.get().await().exists()) {
                adminRef.set(
                    mapOf(
                        "uid" to uid,
                        "role" to if (role == UserRole.SUPER_ADMIN.name) UserRole.SUPER_ADMIN.name else UserRole.ADMIN.name,
                        "grantedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val settingsRef = firestore.document("platform_settings/global")
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(StarterCatalogData.defaultSettings().toFirestoreMap()).await()
            }

            val existingBooks = firestore.collection("books").limit(1).get().await()
            if (existingBooks.isEmpty) {
                val batch = firestore.batch()
                StarterCatalogData.starterCategories().forEach { cat ->
                    batch.set(firestore.document("categories/${cat.id}"), cat.toFirestoreMap(isCreate = true))
                }
                StarterCatalogData.starterSubcategories().forEach { sub ->
                    batch.set(firestore.document("subcategories/${sub.id}"), sub.toFirestoreMap())
                }
                StarterCatalogData.starterBooks().forEach { book ->
                    batch.set(firestore.document("books/${book.id}"), book.toFirestoreMap(isCreate = true))
                }
                batch.set(
                    firestore.document("notifications/notif_welcome"),
                    mapOf(
                        "targetUserId" to "__ALL__",
                        "title" to "Welcome to StudyShelf",
                        "message" to "Explore curated academic E-Books with daily free reading credits, voluntary rewarded study boosts, and offline PDF downloads.",
                        "categoryTag" to "Announcement",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    firestore.document("admin_logs/log_init_cloud"),
                    mapOf(
                        "adminId" to uid,
                        "adminName" to fullName.ifBlank { "Admin" },
                        "action" to "INITIALIZE_CLOUD_CATALOG",
                        "targetSummary" to "Published 8 starter academic E-Books and 14 categories to Firestore",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }

            val existingBanners = firestore.collection("home_banners").limit(1).get().await()
            if (existingBanners.isEmpty) {
                val bannerBatch = firestore.batch()
                StarterCatalogData.starterHomeBanners().forEach { slide ->
                    bannerBatch.set(
                        firestore.document("home_banners/${slide.id}"),
                        slide.toFirestoreMap(isCreate = true)
                    )
                }
                bannerBatch.set(
                    settingsRef,
                    mapOf(
                        "dailyFreeReadingMinutes" to 0,
                        "razorpayEnabled" to true
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
                bannerBatch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "books")
        }
    }

    suspend fun updateProfile(
        userId: String,
        fullName: String,
        mobileNumber: String,
        college: String,
        courseDegree: String,
        avatarUri: String?
    ): Result<Unit> {
        val cleanName = fullName.trim()
        if (cleanName.length < 2 || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("Name must be 2 to 80 characters."))
        }
        val path = "users/$userId"
        return try {
            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "mobileNumber" to mobileNumber.trim().take(30),
                "college" to college.trim().take(120),
                "courseDegree" to courseDegree.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarUri.isNullOrBlank()) {
                updates["avatarUri"] = avatarUri.trim().take(600)
            }
            firestore.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(IllegalStateException(friendlyFirestoreMessage(e, "Failed to update profile.")))
        }
    }

    suspend fun setDarkModePreference(mode: String) {
        sessionDataStore.setDarkModePreference(mode)
    }

    suspend fun logout() {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(appContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            auth.signOut()
        }
    }
}
