package com.example.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.AuthViewModel
import com.example.data.local.AspectRatioPreset
import com.example.data.local.ClipVisualEffects
import com.example.data.local.ExportResolution
import com.example.data.local.ProjectEntity
import com.example.data.local.StudioPreferences
import com.example.editor.engine.BuiltInAudioTrack
import com.example.editor.engine.CategoryStudioBlueprint
import com.example.editor.engine.FilterCategory
import com.example.editor.engine.StudioCategoryCatalog
import com.example.editor.engine.StudioEffectsEngine
import com.example.editor.engine.StudioFilterCatalog
import com.example.editor.engine.VideoEditCategory
import com.example.ui.auth.LegalInfoDialog
import com.example.ui.auth.PhoneOtpPanel
import com.example.ui.components.AnimatedHKLogoMark
import com.example.ui.components.AnimatedHKWordmark
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StudioBlueBright
import com.example.ui.theme.StudioBlueContainer
import com.example.ui.theme.StudioFontCatalog
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldBright
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.StudioRoyalBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TrackAudioEmerald
import com.example.ui.theme.TrackTextGold
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider

@Composable
fun HomeHubScreen(
    homeViewModel: HomeViewModel,
    authViewModel: AuthViewModel,
    currentUser: FirebaseUser?,
    onOpenProject: (String) -> Unit,
    onRequestSignIn: () -> Unit,
    onSignedOut: () -> Unit
) {
    val prefs by homeViewModel.preferences.collectAsStateWithLifecycle()
    val projects by homeViewModel.localProjects.collectAsStateWithLifecycle()
    val starterAudio by homeViewModel.starterAudio.collectAsStateWithLifecycle()
    val isImporting by homeViewModel.isImporting.collectAsStateWithLifecycle()
    val statusBanner by homeViewModel.statusBanner.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showTemplateAspectDialog by remember { mutableStateOf<String?>(null) }
    var showRoadmapModule by remember { mutableStateOf<String?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showFounderDialog by remember { mutableStateOf(false) }
    var selectedCategoryForLaunch by remember { mutableStateOf<Pair<VideoEditCategory, CategoryStudioBlueprint?>?>(null) }
    var pendingCategoryPickerPair by remember { mutableStateOf<Pair<VideoEditCategory, CategoryStudioBlueprint?>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            homeViewModel.clearBanner()
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            homeViewModel.createProjectFromUris(
                uris = uris,
                title = "Studio Cut ${projects.size + 1}",
                aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
                onCreated = onOpenProject
            )
        }
    }

    val categoryMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        val pending = pendingCategoryPickerPair
        pendingCategoryPickerPair = null
        if (uris.isNotEmpty() && pending != null) {
            homeViewModel.createCategoryProjectFromUris(
                uris = uris,
                category = pending.first,
                blueprint = pending.second,
                onCreated = onOpenProject
            )
        }
    }

    val navItems = listOf(
        Triple(0, stringResource(R.string.nav_studio), Icons.Filled.Home),
        Triple(1, stringResource(R.string.nav_library), Icons.Filled.LibraryMusic),
        Triple(2, stringResource(R.string.nav_learn), Icons.Filled.School),
        Triple(3, stringResource(R.string.nav_account), Icons.Filled.Person)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        val useRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = ObsidianElevated,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    Spacer(Modifier.height(12.dp))
                    navItems.forEach { (idx, label, icon) ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = StudioGoldBright,
                                selectedTextColor = StudioGoldBright,
                                indicatorColor = StudioBlueContainer
                            )
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianBlack,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ObsidianElevated,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            navItems.forEach { (idx, label, icon) ->
                                NavigationBarItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StudioGoldBright,
                                        selectedTextColor = StudioGoldBright,
                                        indicatorColor = StudioBlueContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_$idx")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        0 -> StudioHomeTab(
                            prefs = prefs,
                            projects = projects,
                            currentUser = currentUser,
                            isImporting = isImporting,
                            onNewProject = {
                                mediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            onOpenProject = onOpenProject,
                            onDuplicateProject = homeViewModel::duplicateProject,
                            onDeleteProject = homeViewModel::deleteLocalProject,
                            onBackupProject = homeViewModel::backupSingleProject,
                            onOpenLibrary = { selectedTab = 1 },
                            onOpenTutorials = { selectedTab = 2 },
                            onOpenSettings = { showSettingsDialog = true },
                            onOpenFounderInfo = { showFounderDialog = true },
                            onPickTemplate = { title -> showTemplateAspectDialog = title },
                            onSelectCategory = { cat -> selectedCategoryForLaunch = cat to null },
                            onOpenRoadmap = { moduleName -> showRoadmapModule = moduleName },
                            onLanguageSwitch = homeViewModel::setLanguage,
                            onRequestSignIn = onRequestSignIn
                        )
                        1 -> LibraryHubTab(
                            starterAudio = starterAudio,
                            homeViewModel = homeViewModel,
                            currentUser = currentUser,
                            onLaunchBlueprint = { cat, bp -> selectedCategoryForLaunch = cat to bp },
                            onCreateFromTemplate = { title, ratio ->
                                homeViewModel.createEmptyTemplateProject(title, ratio, onOpenProject)
                            },
                            onOpenRoadmap = { moduleName -> showRoadmapModule = moduleName }
                        )
                        2 -> TutorialsTab()
                        3 -> AccountAndSettingsTab(
                            homeViewModel = homeViewModel,
                            authViewModel = authViewModel,
                            currentUser = currentUser,
                            prefs = prefs,
                            onOpenProject = onOpenProject,
                            onRequestSignIn = onRequestSignIn,
                            onSignedOut = onSignedOut
                        )
                    }
                }
            }
        }
    }

    if (showTemplateAspectDialog != null) {
        TemplateCreatorDialog(
            initialTitle = showTemplateAspectDialog!!,
            onDismiss = { showTemplateAspectDialog = null },
            onCreate = { title, ratio ->
                showTemplateAspectDialog = null
                homeViewModel.createEmptyTemplateProject(title, ratio, onOpenProject)
            }
        )
    }

    if (selectedCategoryForLaunch != null) {
        val (cat, bp) = selectedCategoryForLaunch!!
        CategoryStudioLaunchDialog(
            initialCategory = cat,
            initialBlueprint = bp,
            onPickMediaForCategory = { chosenCat, chosenBp ->
                pendingCategoryPickerPair = chosenCat to chosenBp
                selectedCategoryForLaunch = null
                categoryMediaPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onLaunchBlankBlueprint = { chosenCat, chosenBp ->
                selectedCategoryForLaunch = null
                homeViewModel.createCategoryBlueprintProject(chosenCat, chosenBp, onOpenProject)
            },
            onDismiss = { selectedCategoryForLaunch = null }
        )
    }

    if (showRoadmapModule != null) {
        RoadmapInfoDialog(
            moduleName = showRoadmapModule!!,
            onDismiss = { showRoadmapModule = null }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            prefs = prefs,
            homeViewModel = homeViewModel,
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showFounderDialog) {
        FounderStudioInfoDialog(onDismiss = { showFounderDialog = false })
    }
}

@Composable
private fun StudioHomeTab(
    prefs: StudioPreferences,
    projects: List<ProjectEntity>,
    currentUser: FirebaseUser?,
    isImporting: Boolean,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onBackupProject: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTutorials: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFounderInfo: () -> Unit,
    onPickTemplate: (String) -> Unit,
    onSelectCategory: (VideoEditCategory) -> Unit,
    onOpenRoadmap: (String) -> Unit,
    onLanguageSwitch: (String) -> Unit,
    onRequestSignIn: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Animated Branded Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AnimatedHKLogoMark(size = 44.dp, ringWidth = 2.dp)
                    Column {
                        AnimatedHKWordmark(fontSize = 15.sp, compact = true)
                        Text(
                            text = stringResource(R.string.studio_tagline),
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            listOf("en" to "EN", "hi" to "हिं", "ur" to "اردو").forEach { (code, label) ->
                                val active = prefs.languageCode == code
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) StudioRoyalBlue else Color.Transparent)
                                        .clickable { onLanguageSwitch(code) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_label), tint = PureWhite)
                    }
                }
            }
        }

        // Made in India • Mohd Hasnain Studio Origin Pill
        item {
            Surface(
                shape = RoundedCornerShape(50),
                color = StudioBlueContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenFounderInfo)
                    .testTag("founder_india_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.founder_portrait_preview),
                            contentDescription = stringResource(R.string.founder_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(26.dp).clip(CircleShape).border(1.dp, StudioGoldBright, CircleShape)
                        )
                        Text(
                            text = stringResource(R.string.made_in_india_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioGoldBright,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.founder_card_title), tint = StudioGoldBright, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Local Offline Banner if not signed in
        if (currentUser == null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.guest_mode_banner),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onRequestSignIn,
                            border = BorderStroke(1.dp, StudioGold),
                            modifier = Modifier.testTag("home_signin_cta")
                        ) {
                            Text(stringResource(R.string.sign_in_cta), color = StudioGoldBright)
                        }
                    }
                }
            }
        }

        // Hero + New Project Action Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable(enabled = !isImporting, onClick = onNewProject)
                    .testTag("new_project_hero_card")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.hk_royal_hero_1797219291797),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ObsidianBlack.copy(alpha = 0.92f), ObsidianBlack.copy(alpha = 0.42f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StudioGoldContainer.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, StudioGold)
                        ) {
                            Text(
                                text = "Media3 • 4K • ${stringResource(R.string.no_watermark_badge)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioGoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.new_project),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = stringResource(R.string.new_project_sub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = StudioRoyalBlue,
                                border = BorderStroke(1.5.dp, StudioGold),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isImporting) {
                                        CircularProgressIndicator(Modifier.size(24.dp), color = PureWhite, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.new_project), tint = PureWhite, modifier = Modifier.size(28.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8 Pro Video Editing Category Studios (Islamic, Movie, Vlog, Tech, Education, Animation, Entertainment, News)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = stringResource(R.string.category_studios_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Text(
                        text = stringResource(R.string.category_studios_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioGoldBright
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(VideoEditCategory.entries, key = { it.id }) { cat ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, cat.accentColor.copy(alpha = 0.68f)),
                            modifier = Modifier
                                .width(156.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectCategory(cat) }
                                .testTag("home_category_card_${cat.id}")
                        ) {
                            Box(
                                modifier = Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(cat.accentColor.copy(alpha = 0.22f), ObsidianElevated)
                                    )
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = categoryIconFor(cat),
                                            contentDescription = cat.title,
                                            tint = cat.accentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = ObsidianBlack.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = cat.defaultAspectRatio.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StudioGoldBright,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = cat.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cat.hindiLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cat.accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cat.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Studio Tools Quick Row
        item {
            val quickTools = listOf(
                QuickToolItem(stringResource(R.string.editor_ai_studio), Icons.Filled.AutoAwesome, StudioGoldBright, null, onNewProject),
                QuickToolItem(stringResource(R.string.editor_overlay), Icons.Filled.Layers, TrackTextGold, null, onNewProject),
                QuickToolItem(stringResource(R.string.transitions_label), Icons.Filled.SwapHoriz, StudioBlueBright, null, onNewProject),
                QuickToolItem(stringResource(R.string.editor_filters), Icons.Filled.AutoFixHigh, StudioGoldBright, null, onOpenLibrary),
                QuickToolItem(stringResource(R.string.editor_face_beauty), Icons.Filled.FaceRetouchingNatural, StudioGold, null, onNewProject),
                QuickToolItem(stringResource(R.string.editor_bg_blur), Icons.Filled.BlurOn, StudioBlueBright, null, onNewProject),
                QuickToolItem(stringResource(R.string.templates_label), Icons.Filled.Layers, StudioBlueBright, null) {
                    onPickTemplate("Reel Starter")
                },
                QuickToolItem(stringResource(R.string.audio_library_label), Icons.Filled.AudioFile, TrackAudioEmerald, null, onOpenLibrary),
                QuickToolItem(stringResource(R.string.text_fonts_label), Icons.Filled.TextFields, TrackTextGold, null, onOpenLibrary),
                QuickToolItem(stringResource(R.string.tutorials_label), Icons.Filled.School, Color(0xFF38BDF8), null, onOpenTutorials)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quickTools) { tool ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .width(114.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = tool.onClick)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(tool.icon, contentDescription = tool.title, tint = tool.tint, modifier = Modifier.size(24.dp))
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tool.roadmapBadge ?: stringResource(R.string.local_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tool.roadmapBadge != null) TrackTextGold else TrackAudioEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recent Projects Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recent_projects),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${projects.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioGoldBright
                )
            }
        }

        if (projects.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_timeline_1797193891563),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                        Text(stringResource(R.string.no_projects_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.no_projects_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(projects, key = { it.id }) { project ->
                ProjectCard(
                    project = project,
                    onClick = { onOpenProject(project.id) },
                    onDuplicate = { onDuplicateProject(project.id) },
                    onDelete = { onDeleteProject(project.id) },
                    onBackup = { onBackupProject(project.id) }
                )
            }
        }
    }
}

private data class QuickToolItem(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val roadmapBadge: String?,
    val onClick: () -> Unit
)

@Composable
private fun ProjectCard(
    project: ProjectEntity,
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onBackup: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("project_card_${project.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(ObsidianSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                if (!project.thumbnailUri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(project.thumbnailUri),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = StudioBlueBright)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatMsShort(project.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGoldBright
                    )
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${project.aspectRatio} • ${project.targetResolution}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (project.isBackedUp) Icons.Filled.CloudDone else Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = if (project.isBackedUp) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (project.isBackedUp) stringResource(R.string.synced_badge) else stringResource(R.string.local_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (project.isBackedUp) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row {
                IconButton(onClick = onBackup) {
                    Icon(Icons.Filled.Backup, contentDescription = stringResource(R.string.cloud_backup_now), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.editor_duplicate), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.editor_delete), tint = ErrorRose)
                }
            }
        }
    }
}

@Composable
private fun LibraryHubTab(
    starterAudio: List<BuiltInAudioTrack>,
    homeViewModel: HomeViewModel,
    currentUser: FirebaseUser?,
    onLaunchBlueprint: (VideoEditCategory, CategoryStudioBlueprint) -> Unit,
    onCreateFromTemplate: (String, AspectRatioPreset) -> Unit,
    onOpenRoadmap: (String) -> Unit
) {
    val context = LocalContext.current
    val catalogState by homeViewModel.cloudCatalog.collectAsStateWithLifecycle()
    var playingTrackId by remember { mutableStateOf<String?>(null) }
    var filterQuery by remember { mutableStateOf("") }
    var filterCat by remember { mutableStateOf(FilterCategory.ALL) }
    var selectedStudioCat by remember { mutableStateOf<VideoEditCategory?>(null) }
    val matchedPresets = remember(filterQuery, filterCat) {
        StudioFilterCatalog.search(filterQuery, filterCat)
    }
    val matchedBlueprints = remember(selectedStudioCat) {
        StudioCategoryCatalog.blueprintsFor(selectedStudioCat)
    }

    val previewPlayer = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) playingTrackId = null
            }
        }
        previewPlayer.addListener(listener)
        onDispose {
            previewPlayer.removeListener(listener)
            previewPlayer.release()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(stringResource(R.string.nav_library), style = MaterialTheme.typography.headlineMedium, color = PureWhite)
        }

        // 8 Category Studio Blueprints (16 Templates — Founder portrait serves only as LUT preview cover)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.category_studios_title), style = MaterialTheme.typography.titleMedium, color = StudioGoldBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStudioCat == null,
                            onClick = { selectedStudioCat = null },
                            label = { Text("All 8 Categories") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                    items(VideoEditCategory.entries, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedStudioCat == cat,
                            onClick = { selectedStudioCat = cat },
                            label = { Text(cat.title) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioRoyalBlue, selectedLabelColor = PureWhite)
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(matchedBlueprints, key = { it.id }) { bp ->
                        val cat = bp.category
                        val previewFx = remember(cat.id) { cat.buildVisualEffects() }
                        val previewColorFilter = remember(cat.id) {
                            ColorFilter.colorMatrix(StudioEffectsEngine.buildComposeColorMatrix(previewFx))
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, cat.accentColor.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .width(208.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onLaunchBlueprint(cat, bp) }
                                .testTag("library_blueprint_${bp.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.founder_portrait_preview),
                                    contentDescription = bp.title,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = previewColorFilter,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.5.dp, cat.accentColor, RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${cat.title} • ${bp.aspectRatio.label}", style = MaterialTheme.typography.labelSmall, color = cat.accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bp.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bp.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Searchable Filters, Face Retouch & Background Blur Directory (Live portrait effect previews)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.editor_filters), style = MaterialTheme.typography.titleMedium, color = StudioBlueBright)
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_filters_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = StudioGoldBright) },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianElevated,
                        unfocusedContainerColor = ObsidianElevated,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("library_filter_search")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FilterCategory.entries) { cat ->
                        FilterChip(
                            selected = filterCat == cat,
                            onClick = { filterCat = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioRoyalBlue,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matchedPresets, key = { it.id }) { preset ->
                        val previewFx = remember(preset.id) {
                            StudioFilterCatalog.applyPresetToEffects(ClipVisualEffects(), preset)
                        }
                        val previewColorFilter = remember(preset.id) {
                            ColorFilter.colorMatrix(StudioEffectsEngine.buildComposeColorMatrix(previewFx))
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.width(172.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.founder_portrait_preview),
                                    contentDescription = preset.name,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = previewColorFilter,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, preset.badgeColor, RoundedCornerShape(8.dp))
                                        .then(
                                            if (previewFx.blurMode != "none" && previewFx.blurIntensity > 0.05f) {
                                                Modifier.blur((previewFx.blurIntensity * 5f).dp)
                                            } else Modifier
                                        )
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(preset.category.label, style = MaterialTheme.typography.labelSmall, color = StudioGoldBright)
                                    Text(preset.name, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pro Sound Effects (Comedy, Cartoon, Transitions) & Offline Music Library
        item {
            var sfxSearch by remember { mutableStateOf("") }
            var sfxCat by remember { mutableStateOf("All") }
            val sfxCats = listOf(
                "All", "Islamic", "Movie", "Vlog", "Technical", "Education", "News",
                "Transitions", "Funny", "Cartoon", "Beats"
            )
            val matchedSfx = remember(starterAudio, sfxSearch, sfxCat) {
                val q = sfxSearch.trim().lowercase()
                starterAudio.filter { track ->
                    (sfxCat == "All" || track.category == sfxCat) &&
                        (q.isBlank() || track.title.lowercase().contains(q) || track.subtitle.lowercase().contains(q))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sfx_library_title), style = MaterialTheme.typography.titleMedium, color = TrackAudioEmerald)
                OutlinedTextField(
                    value = sfxSearch,
                    onValueChange = { sfxSearch = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_sfx_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TrackAudioEmerald) },
                    trailingIcon = {
                        if (sfxSearch.isNotEmpty()) {
                            IconButton(onClick = { sfxSearch = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TrackAudioEmerald,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianElevated,
                        unfocusedContainerColor = ObsidianElevated,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sfxCats) { cat ->
                        FilterChip(
                            selected = sfxCat == cat,
                            onClick = { sfxCat = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioRoyalBlue,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    matchedSfx.forEach { track ->
                        val isPlaying = playingTrackId == track.id
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, if (isPlaying) TrackAudioEmerald else ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            previewPlayer.pause()
                                            playingTrackId = null
                                        } else {
                                            previewPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(track.uriString)))
                                            previewPlayer.prepare()
                                            previewPlayer.play()
                                            playingTrackId = track.id
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = track.title,
                                        tint = TrackAudioEmerald
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold)
                                    Text(track.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(shape = RoundedCornerShape(50), color = ObsidianSurface) {
                                    Text(track.category, style = MaterialTheme.typography.labelSmall, color = StudioGoldBright, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hindi, Urdu (Jameel-Style Nastaleeq / Calligraphy) & English/Hinglish Bundled Fonts Showcase
        item {
            Text(stringResource(R.string.text_fonts_label), style = MaterialTheme.typography.titleMedium, color = TrackTextGold)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(StudioFontCatalog.fonts, key = { it.key }) { opt ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.width(216.dp)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${opt.category} • ${opt.styleTag}", style = MaterialTheme.typography.labelSmall, color = StudioGoldBright)
                            Text(opt.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(opt.sampleText, fontFamily = opt.fontFamily, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Cloud Catalog when authenticated
        if (currentUser != null) {
            item {
                Text("Cloud Asset Catalog", style = MaterialTheme.typography.titleMedium, color = StudioGoldBright)
            }
            item {
                when (val s = catalogState) {
                    is CloudUiState.Loading -> CircularProgressIndicator(color = StudioGoldBright)
                    is CloudUiState.Ready -> {
                        if (s.data.isEmpty()) {
                            Text(
                                "Connected to Firestore catalog. All Phase 1 starter audio and multilingual fonts are already bundled offline on your device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                s.data.forEach { item ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = ObsidianSurface,
                                        border = BorderStroke(1.dp, ObsidianBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(12.dp)) {
                                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                                            Text("${item.category.uppercase()} • ${item.subtitle}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is CloudUiState.Error -> Text(s.message, color = ErrorRose, style = MaterialTheme.typography.bodyMedium)
                    CloudUiState.Idle -> Unit
                }
            }
        }

        // Upcoming Roadmap Phases (2–5) transparently listed
        item {
            Text("Studio Development Roadmap (Phases 2–5)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RoadmapRow("Phase 2: Keyframes, Chroma Key, Masks & Transitions") {
                    onOpenRoadmap("Phase 2: Keyframes & Bezier Curves, Green/Blue Chroma Key, Masks & Blend Modes, and Transition Engine")
                }
                RoadmapRow("Phase 3: Advanced Audio EQ, Beat Detection, Speed Curves & Optical Flow") {
                    onOpenRoadmap("Phase 3: Equalizer, Reverb, Echo, Noise Reduction, Audio Ducking, Beat Markers, Voiceover Recorder, Speed Ramps, and Optical-Flow Slow Motion")
                }
                RoadmapRow("Phase 4: Optional Cloud AI Tools & Indian-Region CDN Assets") {
                    onOpenRoadmap("Phase 4: Auto Captions (HI/UR/EN), AI Background Removal, Subject Tracking, Text-to-Speech, and asia-south1 Downloadable Packs")
                }
                RoadmapRow("Phase 5: Performance Profiling, Security Audit & Play Store Release") {
                    onOpenRoadmap("Phase 5: Low-end device codec matrix QA, full security audit, and Play Store release AAB checklist")
                }
            }
        }
    }
}

@Composable
private fun RoadmapRow(label: String, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.Info, contentDescription = null, tint = TrackTextGold, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun TutorialsTab() {
    val guides = listOf(
        "1. Fast Trim & Split (CapCut Style)" to
            "Tap any video clip on the timeline to highlight it. Move the gold center playhead where you want a cut and tap Split, or tap Trim to adjust start/end in-points non-destructively.",
        "2. Searchable Filters, Face Beauty & Background Blur" to
            "Tap Filters to search presets (Face Beauty, BG Blur, Cinema LUT, Retro Glitch). Use Retouch for skin smooth, face brighten & eye clarity, or BG Blur for DSLR Portrait Bokeh and Reels Backdrop blur.",
        "3. Audio Import & Video Audio Extraction" to
            "Select a video clip and tap Extract Audio to separate its audio into a dedicated Audio Track using Media3 Transformer. You can also import MP3/WAV/M4A files or use bundled offline beats.",
        "4. Hindi, Urdu & English Titles" to
            "Tap Text on the bottom bar, type in English, हिन्दी, or اردو, pick a bundled script font, and customize colors. Canvas BitmapOverlay renders your titles crisply into the exported MP4.",
        "5. Watermark-Free 4K Media3 Export & Firebase Auth" to
            "Tap Export at the top right, choose 720p/1080p/4K, 24/30/60 FPS, and H.264 or H.265. Google Sign-In works via Credential Manager, and Phone OTP verifies +91 numbers once enabled in Firebase Console."
    )
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(stringResource(R.string.tutorials_label), style = MaterialTheme.typography.headlineMedium, color = PureWhite)
        }
        items(guides) { (title, body) ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ObsidianElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = StudioGoldBright)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AccountAndSettingsTab(
    homeViewModel: HomeViewModel,
    authViewModel: AuthViewModel,
    currentUser: FirebaseUser?,
    prefs: StudioPreferences,
    onOpenProject: (String) -> Unit,
    onRequestSignIn: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val profileState by homeViewModel.cloudProfile.collectAsStateWithLifecycle()
    val backupsState by homeViewModel.cloudBackups.collectAsStateWithLifecycle()
    val authUi by authViewModel.uiState.collectAsStateWithLifecycle()

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showLinkPhonePanel by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(stringResource(R.string.account_management), style = MaterialTheme.typography.headlineMedium)
        }

        if (currentUser == null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Local Offline Studio Session", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        Text(
                            stringResource(R.string.local_mode_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRequestSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_signin_button")
                        ) {
                            Text(stringResource(R.string.sign_in_cta), color = PureWhite)
                        }
                    }
                }
            }
        } else {
            // Signed-In Profile Card
            item {
                val doc = (profileState as? CloudUiState.Ready)?.data
                val displayName = doc?.displayName?.takeIf { it.isNotBlank() }
                    ?: currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: "HK Creator"
                val providers = currentUser.providerData.map { it.providerId }
                val hasGoogle = "google.com" in providers
                val hasPhone = PhoneAuthProvider.PROVIDER_ID in providers || !currentUser.phoneNumber.isNullOrBlank()

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(StudioBlueContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (currentUser.photoUrl != null) {
                                        AsyncImage(
                                            model = currentUser.photoUrl,
                                            contentDescription = displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = displayName.take(1).uppercase(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = StudioGoldBright
                                        )
                                    }
                                }
                                Column {
                                    Text(displayName, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = currentUser.email ?: currentUser.phoneNumber ?: "UID: ${currentUser.uid.take(10)}…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { showEditNameDialog = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_profile), tint = StudioGoldBright)
                            }
                        }

                        // Linked Accounts & Duplicate Prevention
                        Text(stringResource(R.string.linked_accounts), style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                        AnimatedVisibility(visible = authUi.errorMessage != null) {
                            Text(authUi.errorMessage.orEmpty(), color = ErrorRose, style = MaterialTheme.typography.bodyMedium)
                        }
                        AnimatedVisibility(visible = authUi.statusMessage != null) {
                            Text(authUi.statusMessage.orEmpty(), color = SuccessEmerald, style = MaterialTheme.typography.bodyMedium)
                        }

                        if (!hasGoogle) {
                            OutlinedButton(
                                onClick = { authViewModel.onGoogleSignIn(context, linkToExisting = true) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.link_google_account))
                            }
                        } else {
                            Text("✓ ${stringResource(R.string.google_linked)} (${currentUser.email.orEmpty()})", style = MaterialTheme.typography.bodyMedium, color = SuccessEmerald)
                        }

                        if (hasPhone && !currentUser.phoneNumber.isNullOrBlank()) {
                            Text("✓ ${stringResource(R.string.phone_linked, currentUser.phoneNumber!!)}", style = MaterialTheme.typography.bodyMedium, color = SuccessEmerald)
                        }

                        OutlinedButton(
                            onClick = { showLinkPhonePanel = !showLinkPhonePanel },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.link_update_phone))
                        }

                        AnimatedVisibility(visible = showLinkPhonePanel) {
                            PhoneOtpPanel(
                                authViewModel = authViewModel,
                                linkOrUpdateExisting = true,
                                onVerified = { showLinkPhonePanel = false }
                            )
                        }

                        // Account Recovery Info
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(stringResource(R.string.account_recovery_title), style = MaterialTheme.typography.labelLarge)
                                Text(stringResource(R.string.account_recovery_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // Cloud Backups
                        Button(
                            onClick = homeViewModel::backupAllProjects,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, tint = PureWhite)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.cloud_backup_now), color = PureWhite)
                        }

                        val backups = (backupsState as? CloudUiState.Ready)?.data.orEmpty()
                        if (backups.isNotEmpty()) {
                            Text(stringResource(R.string.restore_cloud_backups), style = MaterialTheme.typography.labelLarge)
                            backups.forEach { backup ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = ObsidianSurface,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(backup.title, style = MaterialTheme.typography.titleMedium)
                                            Text("${backup.aspectRatio} • ${formatMsShort(backup.durationMs)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { homeViewModel.restoreCloudBackup(backup, onOpenProject) }) {
                                            Icon(Icons.Filled.CloudDownload, contentDescription = stringResource(R.string.restore_cloud_backups), tint = StudioBlueBright)
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { homeViewModel.signOut(context, onSignedOut) },
                                modifier = Modifier.weight(1f).testTag("logout_button")
                            ) {
                                Text(stringResource(R.string.logout))
                            }
                            OutlinedButton(
                                onClick = { showDeleteAccountDialog = true },
                                border = BorderStroke(1.dp, ErrorRose),
                                modifier = Modifier.weight(1f).testTag("delete_account_button")
                            ) {
                                Text(stringResource(R.string.delete_account), color = ErrorRose)
                            }
                        }
                    }
                }
            }
        }

        // Founder & Made in India Brand Card ("Mohd Hasnain" & "India")
        item {
            FounderOriginCard()
        }

        // Studio Settings Card
        item {
            SettingsCard(prefs = prefs, homeViewModel = homeViewModel)
        }

        // Cost & Privacy Transparency Card
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ObsidianElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.cost_transparency_title), style = MaterialTheme.typography.titleMedium, color = StudioGoldBright)
                    Text(stringResource(R.string.cost_transparency_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = { showLegalDialog = "privacy" }) {
                            Text(stringResource(R.string.privacy_policy), color = StudioBlueBright)
                        }
                        TextButton(onClick = { showLegalDialog = "terms" }) {
                            Text(stringResource(R.string.terms_of_service), color = StudioBlueBright)
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog && currentUser != null) {
        var nameInput by remember { mutableStateOf(currentUser.displayName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = ObsidianElevated,
            title = { Text(stringResource(R.string.edit_profile)) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(stringResource(R.string.display_name)) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        homeViewModel.updateProfileName(nameInput)
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue)
                ) {
                    Text(stringResource(R.string.save_changes), color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = ObsidianElevated,
            title = { Text(stringResource(R.string.delete_account)) },
            text = { Text(stringResource(R.string.delete_account_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        homeViewModel.deleteAccount(context, onSignedOut)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRose)
                ) {
                    Text(stringResource(R.string.confirm), color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showLegalDialog != null) {
        LegalInfoDialog(type = showLegalDialog!!, onDismiss = { showLegalDialog = null })
    }
}

@Composable
private fun SettingsCard(prefs: StudioPreferences, homeViewModel: HomeViewModel) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_label), style = MaterialTheme.typography.titleLarge)

            Text(stringResource(R.string.app_language), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "en" to stringResource(R.string.lang_english),
                    "hi" to stringResource(R.string.lang_hindi),
                    "ur" to stringResource(R.string.lang_urdu)
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = prefs.languageCode == code,
                        onClick = { homeViewModel.setLanguage(code) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioRoyalBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            Text(stringResource(R.string.default_export_res), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportResolution.entries.forEach { res ->
                    FilterChip(
                        selected = prefs.defaultResolution == res.label,
                        onClick = { homeViewModel.setDefaultResolution(res.label) },
                        label = { Text(res.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioRoyalBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            Text(stringResource(R.string.default_export_fps), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(24, 30, 60).forEach { fps ->
                    FilterChip(
                        selected = prefs.defaultFps == fps,
                        onClick = { homeViewModel.setDefaultFps(fps) },
                        label = { Text("$fps FPS") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioRoyalBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.snap_to_playhead), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = prefs.snapToPlayhead, onCheckedChange = homeViewModel::setSnapToPlayhead)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.autosave_enabled), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = prefs.autosaveEnabled, onCheckedChange = homeViewModel::setAutosaveEnabled)
            }
        }
    }
}

@Composable
private fun FounderOriginCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = StudioBlueContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, StudioGold),
        modifier = Modifier.fillMaxWidth().testTag("founder_origin_card")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.founder_portrait_preview),
                contentDescription = stringResource(R.string.founder_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .border(2.dp, StudioGoldBright, CircleShape)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.founder_card_title), style = MaterialTheme.typography.labelMedium, color = StudioGoldBright)
                Text("${stringResource(R.string.founder_label)}: ${stringResource(R.string.founder_name)}", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                Text("${stringResource(R.string.origin_country_label)}: ${stringResource(R.string.origin_country_value)}", style = MaterialTheme.typography.bodyMedium, color = StudioGoldBright)
            }
        }
    }
}

@Composable
private fun FounderStudioInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(stringResource(R.string.founder_card_title), color = StudioGoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.founder_portrait_preview),
                    contentDescription = stringResource(R.string.founder_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .border(2.dp, StudioGoldBright, CircleShape)
                )
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${stringResource(R.string.founder_label)}: ${stringResource(R.string.founder_name)}", style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold)
                        Text("${stringResource(R.string.origin_country_label)}: ${stringResource(R.string.origin_country_value)}", style = MaterialTheme.typography.titleSmall, color = StudioGoldBright, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.studio_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue)) {
                Text(stringResource(R.string.close), color = PureWhite)
            }
        }
    )
}

@Composable
private fun SettingsDialog(prefs: StudioPreferences, homeViewModel: HomeViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(stringResource(R.string.settings_label)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FounderOriginCard()
                SettingsCard(prefs = prefs, homeViewModel = homeViewModel)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), color = StudioGoldBright)
            }
        }
    )
}

@Composable
private fun TemplateCreatorDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onCreate: (String, AspectRatioPreset) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var selectedRatio by remember { mutableStateOf(AspectRatioPreset.PORTRAIT_9_16) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(stringResource(R.string.new_project)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedRatio == preset,
                            onClick = { selectedRatio = preset },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioRoyalBlue,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, selectedRatio) },
                colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue)
            ) {
                Text(stringResource(R.string.confirm), color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun CategoryStudioLaunchDialog(
    initialCategory: VideoEditCategory,
    initialBlueprint: CategoryStudioBlueprint?,
    onPickMediaForCategory: (VideoEditCategory, CategoryStudioBlueprint?) -> Unit,
    onLaunchBlankBlueprint: (VideoEditCategory, CategoryStudioBlueprint?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedBlueprint by remember(initialCategory, initialBlueprint) {
        mutableStateOf(initialBlueprint ?: StudioCategoryCatalog.blueprintsFor(initialCategory).firstOrNull())
    }
    val blueprints = remember(initialCategory) { StudioCategoryCatalog.blueprintsFor(initialCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(categoryIconFor(initialCategory), contentDescription = null, tint = initialCategory.accentColor)
                Column {
                    Text("${initialCategory.title} Studio", color = PureWhite)
                    Text(initialCategory.hindiLabel, style = MaterialTheme.typography.labelMedium, color = initialCategory.accentColor)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(initialCategory.tagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text("Choose Studio Blueprint:", style = MaterialTheme.typography.labelLarge, color = StudioGoldBright)
                blueprints.forEach { bp ->
                    val isSelected = selectedBlueprint?.id == bp.id
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) StudioBlueContainer else ObsidianSurface,
                        border = BorderStroke(1.dp, if (isSelected) initialCategory.accentColor else ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { selectedBlueprint = bp }
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${bp.title} (${bp.aspectRatio.label})", style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text(bp.subtitle, style = MaterialTheme.typography.bodySmall, color = StudioGoldBright)
                        }
                    }
                }

                Button(
                    onClick = { onPickMediaForCategory(initialCategory, selectedBlueprint) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("category_pick_media_button")
                ) {
                    Text("Pick Photos / Videos (Auto-Style)", color = PureWhite)
                }

                OutlinedButton(
                    onClick = { onLaunchBlankBlueprint(initialCategory, selectedBlueprint) },
                    border = BorderStroke(1.dp, StudioGold),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("category_launch_blueprint_button")
                ) {
                    Text("Open Pre-Built Timeline Template", color = StudioGoldBright)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = StudioGoldBright) }
        }
    )
}

private fun categoryIconFor(category: VideoEditCategory): ImageVector = when (category) {
    VideoEditCategory.ISLAMIC -> Icons.Filled.AutoAwesome
    VideoEditCategory.MOVIE -> Icons.Filled.MovieCreation
    VideoEditCategory.VLOG -> Icons.Filled.Videocam
    VideoEditCategory.TECHNICAL -> Icons.Filled.Memory
    VideoEditCategory.EDUCATION -> Icons.Filled.School
    VideoEditCategory.FILM_ANIMATION -> Icons.Filled.Animation
    VideoEditCategory.ENTERTAINMENT -> Icons.Filled.TheaterComedy
    VideoEditCategory.NEWS -> Icons.Filled.Newspaper
}

@Composable
private fun RoadmapInfoDialog(moduleName: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text("HK Motion Studio Capabilities", color = TrackTextGold) },
        text = {
            Text(
                "$moduleName\n\nAll 8 Pro Category Studios (Islamic, Movie, Vlog, Technical, Education, Film & Animation, Entertainment, News), timeline trim/split, Chroma Key, Keyframes, Face Beauty, Background Blur, 14 Hindi/Urdu/English fonts, 18 Stickers, 31 SFX/Music WAV tracks, AI Director, and 4K Media3 MP4 export work cleanly offline with zero watermarks.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = StudioGoldBright) }
        }
    )
}

fun formatMsShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
