package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.auth.AuthRepository
import com.example.auth.AuthViewModel
import com.example.auth.authStateFlow
import com.example.data.local.PreferencesRepository
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioPreferences
import com.example.data.remote.CloudStudioRepository
import com.example.data.repository.ProjectRepository
import com.example.ui.auth.WelcomeAuthScreen
import com.example.ui.components.AnimatedHKLogoMark
import com.example.ui.components.AnimatedHKWordmark
import com.example.ui.editor.EditorViewModel
import com.example.ui.editor.TimelineEditorScreen
import com.example.ui.home.HomeHubScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.HKMotionStudioTheme
import com.example.ui.theme.ObsidianBlack
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Locale

private const val ROUTE_WELCOME = "welcome"
private const val ROUTE_HOME = "home"
private const val ROUTE_EDITOR = "editor/{projectId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val appCtx = applicationContext
        val prefsRepository = PreferencesRepository(appCtx)
        val cloudRepository = CloudStudioRepository(appCtx)
        val projectRepository = ProjectRepository(
            dao = StudioDatabase.getInstance(appCtx).studioDao(),
            cloudRepo = cloudRepository
        )
        val authRepository = AuthRepository(cloudRepository)

        setContent {
            val prefsOrNull by prefsRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = null as StudioPreferences?
            )
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            val prefs = prefsOrNull
            if (prefs == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AnimatedHKLogoMark(size = 96.dp, ringWidth = 3.5.dp)
                        AnimatedHKWordmark(fontSize = 20.sp)
                    }
                }
            } else {
                ProvideLocalizedContext(languageCode = prefs.languageCode) {
                    HKMotionStudioTheme(languageCode = prefs.languageCode) {
                        val navController = rememberNavController()
                        val coroutineScope = rememberCoroutineScope()

                        val authViewModel: AuthViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer {
                                    AuthViewModel(authRepository, prefsRepository)
                                }
                            }
                        )

                        val initialRoute = remember {
                            if (currentUser != null || prefs.localGuestMode) ROUTE_HOME else ROUTE_WELCOME
                        }

                        NavHost(
                            navController = navController,
                            startDestination = initialRoute
                        ) {
                            composable(ROUTE_WELCOME) {
                                WelcomeAuthScreen(
                                    authViewModel = authViewModel,
                                    currentLanguage = prefs.languageCode,
                                    onLanguageSelected = { code ->
                                        coroutineScope.launch { prefsRepository.setLanguage(code) }
                                    },
                                    onAuthenticated = {
                                        navController.navigate(ROUTE_HOME) {
                                            popUpTo(ROUTE_WELCOME) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onSkipLocal = {
                                        navController.navigate(ROUTE_HOME) {
                                            popUpTo(ROUTE_WELCOME) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable(ROUTE_HOME) {
                                val scopeKey = currentUser?.uid ?: "guest"
                                key(scopeKey) {
                                    val homeViewModel: HomeViewModel = viewModel(
                                        key = "home_$scopeKey",
                                        factory = viewModelFactory {
                                            initializer {
                                                HomeViewModel(
                                                    appContext = appCtx,
                                                    projectRepository = projectRepository,
                                                    cloudRepository = cloudRepository,
                                                    authRepository = authRepository,
                                                    prefsRepository = prefsRepository,
                                                    currentUserId = currentUser?.uid
                                                )
                                            }
                                        }
                                    )
                                    HomeHubScreen(
                                        homeViewModel = homeViewModel,
                                        authViewModel = authViewModel,
                                        currentUser = currentUser,
                                        onOpenProject = { projectId ->
                                            navController.navigate("editor/$projectId") {
                                                launchSingleTop = true
                                            }
                                        },
                                        onRequestSignIn = {
                                            navController.navigate(ROUTE_WELCOME) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onSignedOut = {
                                            navController.navigate(ROUTE_WELCOME) {
                                                popUpTo(0) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }
                            }

                            composable(
                                route = ROUTE_EDITOR,
                                arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
                                val editorViewModel: EditorViewModel = viewModel(
                                    key = "editor_$projectId",
                                    factory = viewModelFactory {
                                        initializer {
                                            EditorViewModel(
                                                appContext = appCtx,
                                                projectId = projectId,
                                                projectRepository = projectRepository,
                                                prefsRepository = prefsRepository
                                            )
                                        }
                                    }
                                )
                                TimelineEditorScreen(
                                    editorViewModel = editorViewModel,
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProvideLocalizedContext(
    languageCode: String,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val currentConfig = LocalConfiguration.current

    val locale = remember(languageCode) {
        when (languageCode) {
            "hi" -> Locale("hi", "IN")
            "ur" -> Locale("ur", "IN")
            else -> Locale("en", "IN")
        }.also { Locale.setDefault(it) }
    }

    val localizedConfig = remember(currentConfig, locale) {
        Configuration(currentConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }

    val wrappedContext = remember(baseContext, localizedConfig) {
        val resourceContext = baseContext.createConfigurationContext(localizedConfig)
        LocalizedActivityContextWrapper(baseContext, resourceContext)
    }

    val layoutDirection = if (languageCode == "ur") LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalContext provides wrappedContext,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection,
        content = content
    )
}

private class LocalizedActivityContextWrapper(
    base: Context,
    private val resourceSource: Context
) : ContextWrapper(base) {
    override fun getResources(): Resources = resourceSource.resources
    override fun getAssets(): AssetManager = resourceSource.assets
}
