package com.cleanswipe.app.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cleanswipe.app.di.AppContainer
import com.cleanswipe.app.ui.deck.SwipeDeckScreen
import com.cleanswipe.app.ui.deck.SwipeDeckViewModel
import com.cleanswipe.app.ui.home.HomeScreen
import com.cleanswipe.app.ui.home.HomeViewModel
import com.cleanswipe.app.ui.permission.MediaAccessLevel
import com.cleanswipe.app.ui.review.TrashReviewScreen
import com.cleanswipe.app.ui.settings.SettingsScreen
import com.cleanswipe.app.ui.settings.SettingsViewModel

private object Routes {
    const val HOME = "home"
    const val DECK = "deck/{bucketKey}/{bucketTitle}"
    const val REVIEW = "review/{bucketKey}/{bucketTitle}"
    const val SETTINGS = "settings"

    fun deck(bucketKey: String, bucketTitle: String): String =
        "deck/${Uri.encode(bucketKey)}/${Uri.encode(bucketTitle)}"

    fun review(bucketKey: String, bucketTitle: String): String =
        "review/${Uri.encode(bucketKey)}/${Uri.encode(bucketTitle)}"
}

@Composable
fun CleanSwipeNavHost(
    container: AppContainer,
    accessLevel: MediaAccessLevel,
    onRequestFullAccess: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(
                    photoRepository = container.photoRepository,
                    preferencesStore = container.preferencesStore
                )
            )
            HomeScreen(
                viewModel = homeViewModel,
                accessLevel = accessLevel,
                onRequestFullAccess = onRequestFullAccess,
                onBucketClick = { bucket ->
                    navController.navigate(Routes.deck(bucket.key, bucket.title))
                },
                onSettingsClick = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(
            route = Routes.DECK,
            arguments = listOf(
                navArgument("bucketKey") { type = NavType.StringType },
                navArgument("bucketTitle") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val bucketKey = Uri.decode(backStackEntry.arguments?.getString("bucketKey").orEmpty())
            val bucketTitle = Uri.decode(backStackEntry.arguments?.getString("bucketTitle").orEmpty())

            val deckViewModel: SwipeDeckViewModel = viewModel(
                viewModelStoreOwner = backStackEntry,
                factory = SwipeDeckViewModel.factory(
                    bucketKey = bucketKey,
                    bucketTitle = bucketTitle,
                    photoRepository = container.photoRepository,
                    preferencesStore = container.preferencesStore
                )
            )

            SwipeDeckScreen(
                viewModel = deckViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenTrashReview = {
                    navController.navigate(Routes.review(bucketKey, bucketTitle))
                }
            )
        }

        composable(
            route = Routes.REVIEW,
            arguments = listOf(
                navArgument("bucketKey") { type = NavType.StringType },
                navArgument("bucketTitle") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val bucketKey = Uri.decode(backStackEntry.arguments?.getString("bucketKey").orEmpty())
            val bucketTitle = Uri.decode(backStackEntry.arguments?.getString("bucketTitle").orEmpty())

            // Share the exact SwipeDeckViewModel instance from the preceding deck entry
            val parentEntry = remember(backStackEntry) {
                navController.previousBackStackEntry ?: backStackEntry
            }
            val deckViewModel: SwipeDeckViewModel = viewModel(
                viewModelStoreOwner = parentEntry,
                factory = SwipeDeckViewModel.factory(
                    bucketKey = bucketKey,
                    bucketTitle = bucketTitle,
                    photoRepository = container.photoRepository,
                    preferencesStore = container.preferencesStore
                )
            )

            TrashReviewScreen(
                viewModel = deckViewModel,
                onNavigateBack = { navController.popBackStack() },
                onFinishToHome = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                }
            )
        }

        composable(Routes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    preferencesStore = container.preferencesStore,
                    photoRepository = container.photoRepository
                )
            )
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
