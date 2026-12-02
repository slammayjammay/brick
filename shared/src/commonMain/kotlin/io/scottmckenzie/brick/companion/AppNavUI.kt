package io.scottmckenzie.brick.companion

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.scottmckenzie.brick.companion.impl.RouteType
import io.scottmckenzie.brick.companion.impl.editor.ConfigEditorScreenUI
import io.scottmckenzie.brick.companion.impl.home.HomeScreenUI
import io.scottmckenzie.brick.companion.impl.keyboardconfig.KeyboardConfigScreenUI
import io.scottmckenzie.brick.companion.impl.localize.LocalizeScreenUI
import io.scottmckenzie.brick.companion.impl.tutorial.TutorialScreenUI
import io.scottmckenzie.brick.savedconfig.ConfigLoader
import io.scottmckenzie.brick.tutorial.TutorialSection

private const val TRANSITION_MS = 200


/** Every screen in the companion app, and the routes between them. */
@Composable
fun AppNavUI(
    platform: CompanionPlatform,
    modifier: Modifier = Modifier,
) {
    val configLoader = remember(platform.savedConfigs) { ConfigLoader(platform.savedConfigs) }
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = RouteType.Home,
        modifier = modifier,
        enterTransition = {
            slideInHorizontally(tween(TRANSITION_MS)) { it } + fadeIn(tween(TRANSITION_MS))
        },
        exitTransition = {
            slideOutHorizontally(tween(TRANSITION_MS)) { -it / 3 } + fadeOut(tween(TRANSITION_MS))
        },
        popEnterTransition = {
            slideInHorizontally(tween(TRANSITION_MS)) { -it / 3 } + fadeIn(tween(TRANSITION_MS))
        },
        popExitTransition = {
            slideOutHorizontally(tween(TRANSITION_MS)) { it } + fadeOut(tween(TRANSITION_MS))
        },
    ) {
        composable<RouteType.Home> {
            HomeScreenUI(
                onTutorialClick = { navController.navigate(RouteType.Tutorial(TutorialSection.Intro.id)) },
                onKeyboardConfigClick = { navController.navigate(RouteType.KeyboardConfig) },
                onTryOutClick = { navController.navigate(RouteType.Tutorial(TutorialSection.TryOut.id)) },
                onLocalizeClick = { navController.navigate(RouteType.Localize) },
                setup = platform.systemKeyboardSetup ?: {},
            )
        }
        composable<RouteType.Localize> {
            LocalizeScreenUI(
                savedTranslations = platform.savedTranslations,
                userFiles = platform.userFiles,
                onBack = { navController.navigateUp() },
            )
        }
        composable<RouteType.KeyboardConfig> {
            KeyboardConfigScreenUI(
                savedConfigs = platform.savedConfigs,
                userFiles = platform.userFiles,
                onBack = { navController.navigateUp() },
                onConfigEditorClick = { navController.navigate(RouteType.ConfigEditor) },
            )
        }
        composable<RouteType.ConfigEditor> {
            ConfigEditorScreenUI(
                savedConfigs = platform.savedConfigs,
                clipboard = platform.clipboard,
                hasSystemKeyboard = platform.systemKeyboardSetup != null,
                onBack = { navController.navigateUp() },
            )
        }
        composable<RouteType.Tutorial> { entry ->
            val sectionId = entry.toRoute<RouteType.Tutorial>().sectionId
            TutorialScreenUI(
                configLoader = configLoader,
                clipboard = platform.clipboard,
                startSection = checkNotNull(TutorialSection.fromId(sectionId)) { "no tutorial section $sectionId" },
                onBack = { navController.navigateUp() },
            )
        }
    }
}
