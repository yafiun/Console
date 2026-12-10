package app.console.app.ui.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint

/**
 * Compose-based Settings Activity.
 * 
 * Hosts the settings navigation graph with:
 * - Main settings screen
 */
@AndroidEntryPoint
class ComposeSettingsActivity : ComponentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            ConsoleSettingsTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    SettingsNavigation(
                        onNavigateBack = { finish() }
                    )
                }
            }
        }
    }
}

/**
 * Settings navigation graph.
 */
@Composable
fun SettingsNavigation(
    onNavigateBack: () -> Unit
) {
    val navController = rememberNavController()

    val navigateToSubScreen: (SettingsDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(SettingsDestination.Main.route) { inclusive = false }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = SettingsDestination.Main.route,
        enterTransition = { forwardEnter() },
        exitTransition = { forwardExit() },
        popEnterTransition = { backEnter() },
        popExitTransition = { backExit() }
    ) {
        composable(SettingsDestination.Main.route) {
            SettingsScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToTerminalHealth = {
                    navigateToSubScreen(SettingsDestination.TerminalHealth)
                },
                onNavigateToAbout = {
                    navigateToSubScreen(SettingsDestination.About)
                },
                onNavigateToAdvancedSettings = {
                    navigateToSubScreen(SettingsDestination.Advanced)
                },
                onNavigateToLookAndFeel = {
                    navigateToSubScreen(SettingsDestination.LookAndFeel)
                }
            )
        }

        composable(SettingsDestination.LookAndFeel.route) {
            LookAndFeelScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(SettingsDestination.Advanced.route) {
            AdvancedSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(SettingsDestination.About.route) {
            AboutScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(SettingsDestination.TerminalHealth.route) {
            TerminalHealthScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

    }
}

private val SlideSpatialSpec = spring<IntOffset>(dampingRatio = 0.9f, stiffness = 300f)
private val SlideEffectsSpec = spring<Float>(dampingRatio = 1f, stiffness = 800f)

private fun AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.forwardEnter(): EnterTransition =
    fadeIn(animationSpec = SlideEffectsSpec) + slideInHorizontally(animationSpec = SlideSpatialSpec) { it }

private fun AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.forwardExit(): ExitTransition =
    fadeOut(animationSpec = SlideEffectsSpec) + slideOutHorizontally(animationSpec = SlideSpatialSpec) { -it }

private fun AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.backEnter(): EnterTransition =
    fadeIn(animationSpec = SlideEffectsSpec) + slideInHorizontally(animationSpec = SlideSpatialSpec) { -it }

private fun AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.backExit(): ExitTransition =
    fadeOut(animationSpec = SlideEffectsSpec) + slideOutHorizontally(animationSpec = SlideSpatialSpec) { it }

/**
 * Settings navigation destinations.
 */
sealed class SettingsDestination(val route: String) {
    data object Main : SettingsDestination("settings_main")
    data object TerminalHealth : SettingsDestination("settings_terminal_health")
    data object About : SettingsDestination("settings_about")
    data object Advanced : SettingsDestination("settings_advanced")
    data object LookAndFeel : SettingsDestination("settings_look_and_feel")
}

/**
 * Shell Material 3 Expressive theme for the settings UI.
 */
@Composable
fun ConsoleSettingsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    app.console.app.ui.compose.theme.ShellExpressiveTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        content = content
    )
}
