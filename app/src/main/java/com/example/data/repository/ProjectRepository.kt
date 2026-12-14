package com.example.data.repository

import com.example.data.local.AspectRatioPreset
import com.example.data.local.ClipVisualEffects
import com.example.data.local.OverlayLayerPayload
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectWithClips
import com.example.data.local.StudioDao
import com.example.data.local.TextOverlayPayload
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TimelineSnapshot
import com.example.data.local.TrackClipEntity
import com.example.data.local.TrackType
import com.example.data.remote.CloudStudioRepository
import com.example.data.remote.ProjectBackupDoc
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ProjectRepository(
    private val dao: StudioDao,
    private val cloudRepo: CloudStudioRepository? = null
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val textAdapter = moshi.adapter(TextOverlayPayload::class.java)
    private val overlayAdapter = moshi.adapter(OverlayLayerPayload::class.java)
    private val effectsAdapter = moshi.adapter(ClipVisualEffects::class.java)
    private val snapshotAdapter = moshi.adapter(TimelineSnapshot::class.java)
    private val waveformAdapter = moshi.adapter<List<Float>>(
        Types.newParameterizedType(List::class.java, Float::class.javaObjectType)
    )

    fun observeAllLocalProjects(): Flow<List<ProjectEntity>> = dao.observeAllProjects()

    fun observeProjectWithClips(projectId: String): Flow<ProjectWithClips?> =
        dao.observeProjectWithClips(projectId)

    suspend fun getProjectWithClips(projectId: String): ProjectWithClips? =
        dao.getProjectWithClips(projectId)

    suspend fun createProject(
        title: String,
        aspectRatio: String,
        targetResolution: String,
        targetFps: Int,
        clips: List<TimelineClipSnapshot>,
        ownerUid: String?
    ): String {
        val projectId = UUID.randomUUID().toString()
        val totalDuration = computeTimelineDurationMs(clips)
        val thumb = clips.firstOrNull {
            it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name
        }?.sourceUri

        val project = ProjectEntity(
            id = projectId,
            ownerUid = ownerUid,
            title = title.ifBlank { "HK Cut" },
            aspectRatio = aspectRatio,
            targetResolution = targetResolution,
            targetFps = targetFps,
            durationMs = totalDuration,
            thumbnailUri = thumb,
            lastModifiedMs = System.currentTimeMillis(),
            isBackedUp = false
        )
        dao.replaceProjectTimeline(project, clips.mapIndexed { idx, c -> c.toEntity(projectId, idx) })
        return projectId
    }

    suspend fun saveProjectTimeline(
        projectId: String,
        title: String? = null,
        aspectRatio: String,
        clips: List<TimelineClipSnapshot>,
        targetResolution: String? = null,
        targetFps: Int? = null,
        exportCodec: String? = null
    ) {
        val existing = dao.getProjectWithClips(projectId)?.project ?: return
        val totalDuration = computeTimelineDurationMs(clips)
        val thumb = clips.firstOrNull {
            it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name
        }?.sourceUri ?: existing.thumbnailUri

        val updated = existing.copy(
            title = title ?: existing.title,
            aspectRatio = aspectRatio,
            targetResolution = targetResolution ?: existing.targetResolution,
            targetFps = targetFps ?: existing.targetFps,
            exportCodec = exportCodec ?: existing.exportCodec,
            durationMs = totalDuration,
            thumbnailUri = thumb,
            lastModifiedMs = System.currentTimeMillis(),
            isBackedUp = false
        )
        dao.replaceProjectTimeline(updated, clips.mapIndexed { idx, c -> c.toEntity(projectId, idx) })
    }

    suspend fun duplicateProject(projectId: String): String? {
        val source = dao.getProjectWithClips(projectId) ?: return null
        val newId = UUID.randomUUID().toString()
        val copiedProject = source.project.copy(
            id = newId,
            title = "${source.project.title} (Copy)",
            lastModifiedMs = System.currentTimeMillis(),
            isBackedUp = false
        )
        val copiedClips = source.clips.map {
            it.copy(id = UUID.randomUUID().toString(), projectId = newId)
        }
        dao.replaceProjectTimeline(copiedProject, copiedClips)
        return newId
    }

    suspend fun deleteLocalProject(projectId: String) {
        dao.deleteProjectById(projectId)
    }

    suspend fun backupProjectToCloud(projectId: String): Result<Unit> {
        val cloud = cloudRepo ?: return Result.failure(IllegalStateException("Cloud sync unavailable"))
        val data = dao.getProjectWithClips(projectId)
            ?: return Result.failure(IllegalArgumentException("Project not found"))
        val clips = data.clips.sortedBy { it.orderIndex }.map { it.toSnapshot() }
        val snapshot = TimelineSnapshot(aspectRatio = data.project.aspectRatio, clips = clips)
        val json = snapshotAdapter.toJson(snapshot)

        val result = cloud.saveProjectBackup(
            projectId = data.project.id,
            title = data.project.title,
            aspectRatio = data.project.aspectRatio,
            durationMs = data.project.durationMs,
            clipCount = clips.size,
            timelineSnapshotJson = json
        )
        if (result.isSuccess) {
            dao.updateProject(data.project.copy(isBackedUp = true))
        }
        return result
    }

    suspend fun backupAllProjectsToCloud(): Result<Int> {
        val projects = dao.getAllProjectsSnapshot()
        var synced = 0
        for (project in projects) {
            val res = backupProjectToCloud(project.id)
            if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: Exception("Sync failed"))
            synced++
        }
        return Result.success(synced)
    }

    suspend fun restoreFromCloudBackup(backup: ProjectBackupDoc, ownerUid: String): Result<String> {
        return try {
            val snapshot = snapshotAdapter.fromJson(backup.timelineSnapshotJson)
                ?: TimelineSnapshot(aspectRatio = backup.aspectRatio, clips = emptyList())
            val targetId = backup.localProjectId.ifBlank { backup.id }
            val project = ProjectEntity(
                id = targetId,
                ownerUid = ownerUid,
                title = backup.title,
                aspectRatio = AspectRatioPreset.fromLabel(backup.aspectRatio).label,
                durationMs = backup.durationMs,
                lastModifiedMs = System.currentTimeMillis(),
                isBackedUp = true
            )
            dao.replaceProjectTimeline(
                project,
                snapshot.clips.mapIndexed { idx, clip -> clip.toEntity(targetId, idx) }
            )
            Result.success(targetId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun toSnapshots(entities: List<TrackClipEntity>): List<TimelineClipSnapshot> =
        entities.sortedBy { it.orderIndex }.map { it.toSnapshot() }

    private fun TimelineClipSnapshot.toEntity(projectId: String, order: Int): TrackClipEntity =
        TrackClipEntity(
            id = id,
            projectId = projectId,
            trackType = trackType,
            orderIndex = order,
            sourceUri = sourceUri,
            title = title,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            sourceDurationMs = sourceDurationMs,
            timelineStartMs = timelineStartMs,
            speed = speed,
            volume = volume,
            isMuted = isMuted,
            rotationDegrees = rotationDegrees,
            textPayloadJson = textPayload?.let { textAdapter.toJson(it) },
            overlayJson = overlayPayload?.let { overlayAdapter.toJson(it) },
            waveformJson = if (waveformPeaks.isNotEmpty()) waveformAdapter.toJson(waveformPeaks) else null,
            effectsJson = if (visualEffects.hasAnyEffect) effectsAdapter.toJson(visualEffects) else null
        )

    private fun TrackClipEntity.toSnapshot(): TimelineClipSnapshot {
        val payload = textPayloadJson?.let { runCatching { textAdapter.fromJson(it) }.getOrNull() }
        val overlay = overlayJson?.let { runCatching { overlayAdapter.fromJson(it) }.getOrNull() }
        val peaks = waveformJson?.let { runCatching { waveformAdapter.fromJson(it) }.getOrNull() } ?: emptyList()
        val effects = effectsJson?.let { runCatching { effectsAdapter.fromJson(it) }.getOrNull() } ?: ClipVisualEffects()
        return TimelineClipSnapshot(
            id = id,
            trackType = trackType,
            orderIndex = orderIndex,
            sourceUri = sourceUri,
            title = title,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            sourceDurationMs = sourceDurationMs,
            timelineStartMs = timelineStartMs,
            speed = speed,
            volume = volume,
            isMuted = isMuted,
            rotationDegrees = rotationDegrees,
            textPayload = payload,
            overlayPayload = overlay,
            waveformPeaks = peaks,
            visualEffects = effects
        )
    }

    companion object {
        fun computeTimelineDurationMs(clips: List<TimelineClipSnapshot>): Long {
            val visualEnd = clips
                .filter { it.trackType == TrackType.VIDEO.name || it.trackType == TrackType.IMAGE.name }
                .sumOf { it.effectiveDurationMs }
            val overlayEnd = clips
                .filter {
                    it.trackType == TrackType.AUDIO.name ||
                        it.trackType == TrackType.TEXT.name ||
                        it.trackType == TrackType.OVERLAY.name ||
                        it.trackType == TrackType.PIP_VIDEO.name
                }
                .maxOfOrNull { it.timelineStartMs + it.effectiveDurationMs } ?: 0L
            return maxOf(visualEnd, overlayEnd).coerceAtLeast(0L)
        }
    }
}
