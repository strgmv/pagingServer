package com.example.pagingserver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import dagger.hilt.android.AndroidEntryPoint
import com.example.pagingserver.ui.articles.ArticlesPreviewScreen
import com.example.pagingserver.ui.generation.GenerationScreen
import com.example.pagingserver.ui.server.ServerScreen
import com.example.pagingserver.ui.theme.PagingServerTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    enum class Screen(val route: String, val label: String, val icon: String) {
        SERVER("server", "Сервер", "🌐"),
        GENERATION("generation", "Генерация", "⚡"),
        ARTICLES("articles", "Статьи", "📄")
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PagingServerTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentScreen = Screen.values().find {
                    navBackStackEntry?.destination?.route?.startsWith(it.route) == true
                } ?: Screen.SERVER

                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text(currentScreen.label) })
                    },
                    bottomBar = {
                        NavigationBar {
                            Screen.values().forEach { screen ->
                                NavigationBarItem(
                                    icon = { Text(screen.icon) },
                                    label = { Text(screen.label) },
                                    selected = currentScreen == screen,
                                    onClick = {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.SERVER.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(Screen.SERVER.route) { ServerScreen() }
                        composable(Screen.GENERATION.route) { GenerationScreen() }
                        composable(Screen.ARTICLES.route) { ArticlesPreviewScreen() }
                    }
                }
            }
        }
    }
}