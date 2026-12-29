package com.aistudio.pocketstrike

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aistudio.pocketstrike.ui.navigation.AppRoutes
import com.aistudio.pocketstrike.ui.screens.AgentRunScreen
import com.aistudio.pocketstrike.ui.screens.GalleryScreen
import com.aistudio.pocketstrike.ui.screens.OnboardingScreen
import com.aistudio.pocketstrike.ui.screens.chat.HomeChatScreen
import com.aistudio.pocketstrike.ui.screens.settings.AboutExportScreen
import com.aistudio.pocketstrike.ui.screens.settings.AgentToolsScreen
import com.aistudio.pocketstrike.ui.screens.settings.CronTasksScreen
import com.aistudio.pocketstrike.ui.screens.settings.HermesEvolutionScreen
import com.aistudio.pocketstrike.ui.screens.settings.LocalModelsScreen
import com.aistudio.pocketstrike.ui.screens.settings.McpSettingsScreen
import com.aistudio.pocketstrike.ui.screens.settings.MemorySettingsScreen
import com.aistudio.pocketstrike.ui.screens.settings.ModelParamsScreen
import com.aistudio.pocketstrike.ui.screens.settings.ProviderEditScreen
import com.aistudio.pocketstrike.ui.screens.settings.ProvidersSettingsScreen
import com.aistudio.pocketstrike.ui.screens.settings.SettingsScreen
import com.aistudio.pocketstrike.ui.screens.settings.StorageSettingsScreen
import com.aistudio.pocketstrike.ui.screens.settings.TelegramSettingsScreen
import com.aistudio.pocketstrike.ui.theme.PocketStrikeTheme
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            PocketStrikeTheme(themeMode = themeMode) {
                PocketStrikeNavRoot(vm)
            }
        }
    }
}

@Composable
private fun PocketStrikeNavRoot(vm: MainViewModel) {
    val onboardingDone by vm.onboardingDone.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val done = onboardingDone
        if (done == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            val navController = rememberNavController()
            val start = if (done) AppRoutes.CHAT else AppRoutes.ONBOARDING

            NavHost(navController = navController, startDestination = start) {
                composable(AppRoutes.ONBOARDING) {
                    OnboardingScreen(
                        onFinish = {
                            vm.completeOnboarding()
                            navController.navigate(AppRoutes.CHAT) {
                                popUpTo(AppRoutes.ONBOARDING) { inclusive = true }
                            }
                        },
                    )
                }
                composable(AppRoutes.CHAT) {
                    HomeChatScreen(
                        vm = vm,
                        onOpenGallery = { navController.navigate(AppRoutes.GALLERY) },
                        onOpenAgentRun = { navController.navigate(AppRoutes.agentRun(it)) },
                        onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                        onOpenProviders = { navController.navigate(AppRoutes.SETTINGS_PROVIDERS) },
                        onOpenMcp = { navController.navigate(AppRoutes.SETTINGS_MCP) },
                        onOpenLocalModels = { navController.navigate(AppRoutes.SETTINGS_LOCAL_MODELS) },
                        onOpenTasks = { navController.navigate(AppRoutes.SETTINGS_TASKS) },
                    )
                }
                composable(AppRoutes.GALLERY) {
                    GalleryScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(
                    route = AppRoutes.AGENT_RUN,
                    arguments = listOf(navArgument("runId") { type = NavType.StringType }),
                ) { entry ->
                    val runId = entry.arguments?.getString("runId").orEmpty()
                    AgentRunScreen(runId = runId, vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS) {
                    SettingsScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }
                composable(AppRoutes.SETTINGS_PROVIDERS) {
                    ProvidersSettingsScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onAddProvider = { navController.navigate(AppRoutes.providerEdit(null)) },
                        onEditProvider = { navController.navigate(AppRoutes.providerEdit(it)) },
                    )
                }
                composable(
                    route = AppRoutes.SETTINGS_PROVIDER_EDIT,
                    arguments = listOf(
                        navArgument("id") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val id = entry.arguments?.getString("id")
                    ProviderEditScreen(providerId = id, vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_LOCAL_MODELS) {
                    LocalModelsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_MODELS) {
                    ModelParamsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_MCP) {
                    McpSettingsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_TOOLS) {
                    AgentToolsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_STORAGE) {
                    StorageSettingsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_MEMORY) {
                    MemorySettingsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_HERMES) {
                    HermesEvolutionScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_TASKS) {
                    CronTasksScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_TELEGRAM) {
                    TelegramSettingsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
                composable(AppRoutes.SETTINGS_ABOUT) {
                    AboutExportScreen(vm = vm, onBack = { navController.popBackStack() })
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
        )
    }
}
