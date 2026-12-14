package com.example.ui.home

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthRepository
import com.example.data.local.AspectRatioPreset
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProjectEntity
import com.example.data.local.StudioPreferences
import com.example.data.local.TimelineClipSnapshot
import com.example.data.local.TrackType
import com.example.data.remote.CloudStudioRepository
import com.example.data.remote.ProjectBackupDoc
import com.example.data.remote.StudioCatalogDoc
import com.example.data.remote.UserProfileDoc
import com.example.data.repository.ProjectRepository
import com.example.editor.engine.BuiltInAudioTrack
import com.example.editor.engine.CategoryStudioBlueprint
import com.example.editor.engine.MediaMetadataInspector
import com.example.editor.engine.StudioCategoryCatalog
import com.example.editor.engine.VideoEditCategory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Idle : CloudUiState<Nothing>
    data object Loading : CloudUiState<Nothing>
    data class Ready<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class HomeViewModel(
    private val appContext: Context,
    private val projectRepository: ProjectRepository,
    private val cloudRepository: CloudStudioRepository,
    private val authRepository: AuthRepository,
    private val prefsRepository: PreferencesRepository,
    private val currentUserId: String?
) : ViewModel() {

    val preferences: StateFlow<StudioPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioPreferences())

    val localProjects: StateFlow<List<ProjectEntity>> = projectRepository.observeAllLocalProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _starterAudio = MutableStateFlow<List<BuiltInAudioTrack>>(emptyList())
    val starterAudio: StateFlow<List<BuiltInAudioTrack>> = _starterAudio.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val cloudProfile: StateFlow<CloudUiState<UserProfileDoc?>> = if (!currentUserId.isNullOrBlank()) {
        cloudRepository.observeUserProfile(currentUserId)
            .map<UserProfileDoc?, CloudUiState<UserProfileDoc?>> { CloudUiState.Ready(it) }
            .catch { err ->
                val fs = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && err is CancellationException) throw err
                Log.w("HomeVM", "Profile stream error", fs ?: err)
                emit(CloudUiState.Error((fs ?: err).localizedMessage ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)
    } else {
        MutableStateFlow(CloudUiState.Idle)
    }

    val cloudBackups: StateFlow<CloudUiState<List<ProjectBackupDoc>>> = if (!currentUserId.isNullOrBlank()) {
        cloudRepository.observeProjectBackups(currentUserId)
            .map<List<ProjectBackupDoc>, CloudUiState<List<ProjectBackupDoc>>> { CloudUiState.Ready(it) }
            .catch { err ->
                val fs = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && err is CancellationException) throw err
                Log.w("HomeVM", "Backups stream error", fs ?: err)
                emit(CloudUiState.Error((fs ?: err).localizedMessage ?: "Failed to load cloud backups"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)
    } else {
        MutableStateFlow(CloudUiState.Idle)
    }

    val cloudCatalog: StateFlow<CloudUiState<List<StudioCatalogDoc>>> = if (!currentUserId.isNullOrBlank()) {
        cloudRepository.observePublishedCatalog()
            .map<List<StudioCatalogDoc>, CloudUiState<List<StudioCatalogDoc>>> { CloudUiState.Ready(it) }
            .catch { err ->
                val fs = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && err is CancellationException) throw err
                Log.w("HomeVM", "Catalog stream error", fs ?: err)
                emit(CloudUiState.Error((fs ?: err).localizedMessage ?: "Catalog unavailable"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)
    } else {
        flowOf<CloudUiState<List<StudioCatalogDoc>>>(CloudUiState.Idle)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Idle)
    }

    init {
        viewModelScope.launch {
            _starterAudio.value = MediaMetadataInspector.ensureBuiltInStarterAudio(appContext)
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefsRepository.setLanguage(code)
            val user = authRepository.currentUser()
            if (user != null) {
                authRepository.syncUserProfileToFirestore(user, code)
            }
        }
    }

    fun setDefaultResolution(res: String) {
        viewModelScope.launch { prefsRepository.setDefaultResolution(res) }
    }

    fun setDefaultFps(fps: Int) {
        viewModelScope.launch { prefsRepository.setDefaultFps(fps) }
    }

    fun setSnapToPlayhead(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setSnapToPlayhead(enabled) }
    }

    fun setAutosaveEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAutosaveEnabled(enabled) }
    }

    fun createProjectFromUris(
        uris: List<Uri>,
        title: String = "HK Motion Cut",
        aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
        onCreated: (String) -> Unit
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val prefs = prefsRepository.preferencesFlow.first()
                var timelineCursor = 0L
                val clips = uris.mapIndexed { idx, uri ->
                    val inspected = MediaMetadataInspector.inspectAndPersistUri(appContext, uri)
                    val trackType = if (inspected.isVideo) TrackType.VIDEO.name else TrackType.IMAGE.name
                    val clip = TimelineClipSnapshot(
                        trackType = trackType,
                        orderIndex = idx,
                        sourceUri = inspected.accessibleUri,
                        title = inspected.title,
                        trimStartMs = 0L,
                        trimEndMs = inspected.durationMs,
                        sourceDurationMs = inspected.durationMs,
                        timelineStartMs = timelineCursor,
                        waveformPeaks = inspected.waveformPeaks
                    )
                    timelineCursor += clip.effectiveDurationMs
                    clip
                }
                val id = projectRepository.createProject(
                    title = title,
                    aspectRatio = aspectRatio.label,
                    targetResolution = prefs.defaultResolution,
                    targetFps = prefs.defaultFps,
                    clips = clips,
                    ownerUid = currentUserId
                )
                onCreated(id)
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to import selected media"
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun createEmptyTemplateProject(
        title: String,
        aspectRatio: AspectRatioPreset,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            val id = projectRepository.createProject(
                title = title,
                aspectRatio = aspectRatio.label,
                targetResolution = prefs.defaultResolution,
                targetFps = prefs.defaultFps,
                clips = emptyList(),
                ownerUid = currentUserId
            )
            onCreated(id)
        }
    }

    fun createCategoryBlueprintProject(
        category: VideoEditCategory,
        blueprint: CategoryStudioBlueprint? = null,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            val starters = _starterAudio.value.ifEmpty {
                MediaMetadataInspector.ensureBuiltInStarterAudio(appContext).also { _starterAudio.value = it }
            }
            val starterClips = StudioCategoryCatalog.buildStarterClipsForCategory(
                category = category,
                starterAudio = starters,
                blueprint = blueprint
            )
            val ratio = blueprint?.aspectRatio ?: category.defaultAspectRatio
            val title = blueprint?.title ?: "${category.title} Studio"
            val id = projectRepository.createProject(
                title = title,
                aspectRatio = ratio.label,
                targetResolution = prefs.defaultResolution,
                targetFps = prefs.defaultFps,
                clips = starterClips,
                ownerUid = currentUserId
            )
            onCreated(id)
        }
    }

    fun createCategoryProjectFromUris(
        uris: List<Uri>,
        category: VideoEditCategory,
        blueprint: CategoryStudioBlueprint? = null,
        onCreated: (String) -> Unit
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val prefs = prefsRepository.preferencesFlow.first()
                val starters = _starterAudio.value.ifEmpty {
                    MediaMetadataInspector.ensureBuiltInStarterAudio(appContext).also { _starterAudio.value = it }
                }
                val fx = category.buildVisualEffects()
                var timelineCursor = 0L
                val visualClips = uris.mapIndexed { idx, uri ->
                    val inspected = MediaMetadataInspector.inspectAndPersistUri(appContext, uri)
                    val trackType = if (inspected.isVideo) TrackType.VIDEO.name else TrackType.IMAGE.name
                    val clip = TimelineClipSnapshot(
                        trackType = trackType,
                        orderIndex = idx,
                        sourceUri = inspected.accessibleUri,
                        title = inspected.title,
                        trimStartMs = 0L,
                        trimEndMs = inspected.durationMs,
                        sourceDurationMs = inspected.durationMs,
                        timelineStartMs = timelineCursor,
                        waveformPeaks = inspected.waveformPeaks,
                        visualEffects = fx
                    )
                    timelineCursor += clip.effectiveDurationMs
                    clip
                }
                val categoryOverlays = StudioCategoryCatalog.buildStarterClipsForCategory(
                    category = category,
                    starterAudio = starters,
                    blueprint = blueprint
                )
                val ratio = blueprint?.aspectRatio ?: category.defaultAspectRatio
                val title = "${blueprint?.title ?: category.title} ${projectsSizeSuffix()}"
                val id = projectRepository.createProject(
                    title = title,
                    aspectRatio = ratio.label,
                    targetResolution = prefs.defaultResolution,
                    targetFps = prefs.defaultFps,
                    clips = visualClips + categoryOverlays,
                    ownerUid = currentUserId
                )
                onCreated(id)
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to create category project"
            } finally {
                _isImporting.value = false
            }
        }
    }

    private fun projectsSizeSuffix(): String = "#${localProjects.value.size + 1}"

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.duplicateProject(projectId)
            _statusBanner.value = "Project duplicated locally"
        }
    }

    fun deleteLocalProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteLocalProject(projectId)
        }
    }

    fun backupSingleProject(projectId: String) {
        if (currentUserId.isNullOrBlank()) {
            _statusBanner.value = "Sign in with Phone or Google to back up projects to the cloud."
            return
        }
        viewModelScope.launch {
            val res = projectRepository.backupProjectToCloud(projectId)
            _statusBanner.value = res.fold(
                onSuccess = { "Project timeline backed up to cloud (video files stay private on device)." },
                onFailure = { it.localizedMessage ?: "Cloud backup failed" }
            )
        }
    }

    fun backupAllProjects() {
        if (currentUserId.isNullOrBlank()) {
            _statusBanner.value = "Sign in to back up projects."
            return
        }
        viewModelScope.launch {
            val res = projectRepository.backupAllProjectsToCloud()
            _statusBanner.value = res.fold(
                onSuccess = { count -> "Backed up $count project timeline(s) to Firestore." },
                onFailure = { it.localizedMessage ?: "Cloud backup failed" }
            )
        }
    }

    fun restoreCloudBackup(backup: ProjectBackupDoc, onRestored: (String) -> Unit) {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            val res = projectRepository.restoreFromCloudBackup(backup, uid)
            res.onSuccess { restoredId ->
                _statusBanner.value = "Restored '${backup.title}' to local studio."
                onRestored(restoredId)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Restore failed"
            }
        }
    }

    fun updateProfileName(newName: String) {
        viewModelScope.launch {
            val lang = prefsRepository.preferencesFlow.first().languageCode
            val res = authRepository.updateDisplayName(newName, lang)
            _statusBanner.value = res.fold(
                onSuccess = { "Profile updated" },
                onFailure = { it.localizedMessage ?: "Failed to update profile" }
            )
        }
    }

    fun signOut(context: Context, onSignedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut(context)
            prefsRepository.setLocalGuestMode(false)
            onSignedOut()
        }
    }

    fun deleteAccount(context: Context, onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = authRepository.deleteAccount(context)
            res.onSuccess {
                prefsRepository.setLocalGuestMode(false)
                onDeleted()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Account deletion failed"
            }
        }
    }
}
