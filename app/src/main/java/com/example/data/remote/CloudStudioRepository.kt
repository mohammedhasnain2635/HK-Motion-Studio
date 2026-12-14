package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudStudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Authentication required for cloud studio sync.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        phoneNumber: String?,
        email: String?,
        photoUrl: String?,
        preferredLanguage: String,
        linkedProviders: List<String>
    ): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val path = "users/${currentUid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "HK Creator" }.take(80)
            val cleanLang = if (preferredLanguage in listOf("en", "hi", "ur")) preferredLanguage else "en"
            val cleanProviders = linkedProviders.distinct().take(5)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "preferredLanguage" to cleanLang,
                    "linkedProviders" to cleanProviders,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!phoneNumber.isNullOrBlank()) updates["phoneNumber"] = phoneNumber.take(24)
                if (!email.isNullOrBlank()) updates["email"] = email.take(160)
                if (!photoUrl.isNullOrBlank()) updates["photoUrl"] = photoUrl.take(512)
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to cleanName,
                    "phoneNumber" to phoneNumber?.takeIf { it.isNotBlank() }?.take(24),
                    "email" to email?.takeIf { it.isNotBlank() }?.take(160),
                    "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(512),
                    "preferredLanguage" to cleanLang,
                    "linkedProviders" to cleanProviders,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProjectBackups(userId: String): Flow<List<ProjectBackupDoc>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/projectBackups"
        emitAll(
            db.collection("users").document(userId).collection("projectBackups")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProjectBackupDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProjectBackup(
        projectId: String,
        title: String,
        aspectRatio: String,
        durationMs: Long,
        clipCount: Int,
        timelineSnapshotJson: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val safeDocId = projectId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/${uid ?: "unauthenticated"}/projectBackups/$safeDocId"
        return try {
            val activeUid = requireUserId()
            require(safeDocId.isNotBlank())
            val cleanTitle = title.trim().ifBlank { "Untitled Project" }.take(100)
            val cleanRatio = if (aspectRatio in listOf("9:16", "16:9", "1:1", "4:5")) aspectRatio else "9:16"
            val cleanJson = timelineSnapshotJson.take(195_000).ifBlank { "{}" }
            val docRef = db.collection("users").document(activeUid)
                .collection("projectBackups").document(safeDocId)

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "aspectRatio" to cleanRatio,
                        "durationMs" to durationMs.coerceAtLeast(0L),
                        "clipCount" to clipCount.coerceIn(0, 500),
                        "timelineSnapshotJson" to cleanJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "localProjectId" to safeDocId,
                        "title" to cleanTitle,
                        "aspectRatio" to cleanRatio,
                        "durationMs" to durationMs.coerceAtLeast(0L),
                        "clipCount" to clipCount.coerceIn(0, 500),
                        "timelineSnapshotJson" to cleanJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserCloudData(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val backups = db.collection("users").document(activeUid)
                .collection("projectBackups").get().await()
            for (doc in backups.documents) {
                doc.reference.delete().await()
            }
            db.collection("users").document(activeUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observePublishedCatalog(): Flow<List<StudioCatalogDoc>> = flow {
        requireUserId()
        val path = "studioCatalog"
        emitAll(
            db.collection("studioCatalog")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot -> snapshot.toObjects(StudioCatalogDoc::class.java) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }
}
