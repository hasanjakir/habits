// app/src/main/java/com/habitflow/app/ui/navigation/Navigation.kt
package com.habitflow.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.habitflow.app.ui.screen.*

// ── All screens ───────────────────────────────────────────────────────────────
sealed class Screen(val route: String) {
    object Home      : Screen("home")
    object Weekly    : Screen("weekly")
    object Analytics : Screen("analytics")
    object Templates : Screen("templates")
    object Settings  : Screen("settings")
    object Badges    : Screen("badges")
    object Report    : Screen("report")          // ← new
}

@Composable
fun HabitFlowNavGraph(navController: NavHostController) {
    NavHost(
        navController    = navController,
        startDestination = Screen.Home.route,
        enterTransition  = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 5 } },
        exitTransition   = { fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 5 } },
        popEnterTransition  = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 5 } },
        popExitTransition   = { fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { it / 5 } },
    ) {
        composable(Screen.Home.route)      { HomeScreen(navController) }
        composable(Screen.Weekly.route)    { WeeklyScreen(navController) }
        composable(Screen.Analytics.route) { AnalyticsScreen(navController) }
        composable(Screen.Templates.route) { TemplateEditorScreen(navController) }
        composable(Screen.Settings.route)  { SettingsScreen(navController) }
        composable(Screen.Badges.route)    { BadgesScreen(navController) }
        composable(Screen.Report.route)    { ReportScreen(navController) }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// app/src/main/java/com/habitflow/app/MainActivity.kt
// ─────────────────────────────────────────────────────────────────────────────
package com.habitflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.habitflow.app.ui.navigation.*
import com.habitflow.app.ui.theme.HabitFlowTheme
import com.habitflow.app.ui.viewmodel.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsVm: SettingsViewModel = hiltViewModel()
            val darkMode by settingsVm.darkModeEnabled.collectAsStateWithLifecycle()

            HabitFlowTheme(darkTheme = darkMode) {
                HabitFlowApp()
            }
        }
    }
}

// ── Bottom nav items (exclude Report — it's accessed via TopBar icon) ─────────
data class NavItem(val screen: Screen, val label: String, val icon: ImageVector)

val bottomNavItems = listOf(
    NavItem(Screen.Home,      "Today",     Icons.Default.Today),
    NavItem(Screen.Weekly,    "Week",      Icons.Default.CalendarViewWeek),
    NavItem(Screen.Analytics, "Analytics", Icons.Default.BarChart),
    NavItem(Screen.Templates, "Templates", Icons.Default.LibraryBooks),
    NavItem(Screen.Settings,  "Settings",  Icons.Default.Settings),
)

// Screens that show the bottom nav bar
private val screensWithBottomNav = setOf(
    Screen.Home.route,
    Screen.Weekly.route,
    Screen.Analytics.route,
    Screen.Templates.route,
    Screen.Settings.route,
)

@Composable
fun HabitFlowApp() {
    val navController = rememberNavController()
    val backstackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backstackEntry?.destination?.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Hide bottom nav on Report and Badges screens
            if (currentRoute in screensWithBottomNav) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.screen.route,
                            onClick  = {
                                navController.navigate(item.screen.route) {
                                    popUpTo(Screen.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState    = true
                                }
                            },
                            icon  = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            HabitFlowNavGraph(navController)
        }
    }
}
