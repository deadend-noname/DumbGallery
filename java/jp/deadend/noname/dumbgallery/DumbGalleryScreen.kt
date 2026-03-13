package jp.deadend.noname.dumbgallery

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun DumbGalleryScreen() {
    val navController = rememberNavController()
    val viewModel: ImageBrowserViewModel = viewModel(factory = ImageBrowserViewModel.Factory)

    NavHost(navController = navController, startDestination = "browser") {
        composable("browser") {
            ImageBrowserScreen(
                viewModel = viewModel,
                onImageClick = { index ->
                    navController.navigate("detail/$index")
                }
            )
        }

        composable(
            route = "detail/{index}",
            arguments = listOf(navArgument("index") { type = NavType.IntType })
        ) { backStackEntry ->
            val index = backStackEntry.arguments?.getInt("index") ?: 0

            ImageDetailScreen(
                viewModel = viewModel,
                initialIndex = index,
                onBack = { navController.popBackStack() }
            )
        }
    }
}