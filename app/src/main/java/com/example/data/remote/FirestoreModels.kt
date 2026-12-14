package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    val uid: String = "",
    val displayName: String = "",
    val phoneNumber: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredLanguage: String = "en",
    val linkedProviders: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectBackupDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localProjectId: String = "",
    val title: String = "",
    val aspectRatio: String = "9:16",
    val durationMs: Long = 0L,
    val clipCount: Long = 0L,
    val timelineSnapshotJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioCatalogDoc(
    @DocumentId val id: String = "",
    val category: String = "",
    val title: String = "",
    val subtitle: String = "",
    val published: Boolean = true
)
