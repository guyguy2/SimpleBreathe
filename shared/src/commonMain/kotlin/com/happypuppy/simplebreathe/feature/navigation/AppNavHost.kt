package com.happypuppy.simplebreathe.feature.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.happypuppy.simplebreathe.feature.editor.CustomExerciseEditorScreen
import com.happypuppy.simplebreathe.feature.editor.CustomExerciseEditorViewModel
import com.happypuppy.simplebreathe.feature.home.CustomExercisesScreen
import com.happypuppy.simplebreathe.feature.home.DefaultExercisesScreen
import com.happypuppy.simplebreathe.feature.home.ExercisesViewModel
import com.happypuppy.simplebreathe.feature.info.ExerciseInfoScreen
import com.happypuppy.simplebreathe.feature.progress.EditProgressScreen
import com.happypuppy.simplebreathe.feature.progress.ProgressScreen
import com.happypuppy.simplebreathe.feature.progress.ProgressViewModel
import com.happypuppy.simplebreathe.feature.session.BreathingSessionScreen
import com.happypuppy.simplebreathe.feature.session.BreathingSessionViewModel
import com.happypuppy.simplebreathe.feature.settings.AboutScreen
import com.happypuppy.simplebreathe.feature.settings.SettingsScreen
import com.happypuppy.simplebreathe.feature.settings.SettingsViewModel
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.cd_edit_progress
import com.happypuppy.simplebreathe.resources.cd_settings
import com.happypuppy.simplebreathe.resources.nav_custom
import com.happypuppy.simplebreathe.resources.nav_default
import com.happypuppy.simplebreathe.resources.nav_progress
import com.happypuppy.simplebreathe.resources.title_custom_exercises
import com.happypuppy.simplebreathe.resources.title_default_exercises
import com.happypuppy.simplebreathe.resources.title_progress
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Serializable data object DefaultExercisesRoute
@Serializable data object CustomExercisesRoute
@Serializable data object ProgressRoute
@Serializable data class SessionRoute(val exerciseId: Long, val cyclesOverride: Int = -1)
@Serializable data class ExerciseInfoRoute(val exerciseId: Long)
@Serializable data class CustomEditorRoute(val exerciseId: Long = 0L)
@Serializable data object EditProgressRoute
@Serializable data object SettingsRoute
@Serializable data object AboutRoute

private data class RootTab(
    val route: Any,
    val labelRes: StringResource,
    val titleRes: StringResource,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleBreatheNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val rootTabs = listOf(
        RootTab(
            route = DefaultExercisesRoute,
            labelRes = Res.string.nav_default,
            titleRes = Res.string.title_default_exercises,
            icon = Icons.Outlined.Air,
        ),
        RootTab(
            route = CustomExercisesRoute,
            labelRes = Res.string.nav_custom,
            titleRes = Res.string.title_custom_exercises,
            icon = Icons.Outlined.Tune,
        ),
        RootTab(
            route = ProgressRoute,
            labelRes = Res.string.nav_progress,
            titleRes = Res.string.title_progress,
            icon = Icons.Outlined.BarChart,
        ),
    )

    val activeRootTab = rootTabs.firstOrNull { tab ->
        currentDest?.hasRoute(tab.route::class) == true
    }

    Scaffold(
        topBar = {
            if (activeRootTab != null) {
                val fontScale = LocalDensity.current.fontScale
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(activeRootTab.titleRes),
                            style = if (fontScale >= 1.5f) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.titleLarge
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        if (activeRootTab.route == ProgressRoute) {
                            IconButton(onClick = { navController.navigate(EditProgressRoute) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(Res.string.cd_edit_progress),
                                )
                            }
                        }
                        IconButton(onClick = { navController.navigate(SettingsRoute) }) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(Res.string.cd_settings),
                            )
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (activeRootTab != null) {
                NavigationBar {
                    rootTabs.forEach { tab ->
                        val selected = currentDest?.hasRoute(tab.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DefaultExercisesRoute,
            modifier = if (activeRootTab != null) Modifier.padding(innerPadding) else Modifier,
        ) {
            composable<DefaultExercisesRoute> {
                val vm: ExercisesViewModel = koinViewModel()
                DefaultExercisesScreen(
                    viewModel = vm,
                    onStartExercise = { id, cycles ->
                        navController.navigate(SessionRoute(exerciseId = id, cyclesOverride = cycles))
                    },
                    onOpenInfo = { id ->
                        navController.navigate(ExerciseInfoRoute(exerciseId = id))
                    },
                )
            }

            composable<CustomExercisesRoute> {
                val vm: ExercisesViewModel = koinViewModel()
                CustomExercisesScreen(
                    viewModel = vm,
                    onStartExercise = { id, cycles ->
                        navController.navigate(SessionRoute(exerciseId = id, cyclesOverride = cycles))
                    },
                    onCreatePattern = {
                        navController.navigate(CustomEditorRoute(exerciseId = 0L))
                    },
                    onEditPattern = { id ->
                        navController.navigate(CustomEditorRoute(exerciseId = id))
                    },
                    onOpenInfo = { id ->
                        navController.navigate(ExerciseInfoRoute(exerciseId = id))
                    },
                )
            }

            composable<ProgressRoute> {
                val vm: ProgressViewModel = koinViewModel()
                ProgressScreen(viewModel = vm)
            }

            composable<SessionRoute> { entry ->
                val route = entry.toRoute<SessionRoute>()
                val vm: BreathingSessionViewModel = koinViewModel()
                BreathingSessionScreen(
                    exerciseId = route.exerciseId,
                    cyclesOverride = route.cyclesOverride,
                    viewModel = vm,
                    onExit = { navController.popBackStack() },
                )
            }

            composable<ExerciseInfoRoute> { entry ->
                val route = entry.toRoute<ExerciseInfoRoute>()
                val vm: ExercisesViewModel = koinViewModel()
                ExerciseInfoScreen(
                    exerciseId = route.exerciseId,
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onStartSession = { id ->
                        navController.navigate(SessionRoute(exerciseId = id))
                    },
                )
            }

            composable<CustomEditorRoute> { entry ->
                val route = entry.toRoute<CustomEditorRoute>()
                val vm: CustomExerciseEditorViewModel = koinViewModel()
                CustomExerciseEditorScreen(
                    exerciseId = route.exerciseId,
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                )
            }

            composable<EditProgressRoute> {
                val vm: ProgressViewModel = koinViewModel()
                EditProgressScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                )
            }

            composable<SettingsRoute> {
                val vm: SettingsViewModel = koinViewModel()
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenAbout = { navController.navigate(AboutRoute) },
                )
            }

            composable<AboutRoute> {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
