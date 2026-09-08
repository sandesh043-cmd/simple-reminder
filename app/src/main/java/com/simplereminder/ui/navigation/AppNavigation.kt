package com.simplereminder.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import com.simplereminder.ui.screens.addedit.AddEditReminderScreen
import com.simplereminder.ui.screens.allreminders.AllRemindersScreen
import com.simplereminder.ui.screens.archived.ArchivedScreen
import com.simplereminder.ui.screens.auth.AuthScreen
import com.simplereminder.ui.screens.calendar.CalendarScreen
import com.simplereminder.ui.screens.reminderlist.ReminderListScreen
import com.simplereminder.ui.screens.settings.SettingsScreen
import com.simplereminder.ui.theme.AccentBlue
import com.simplereminder.ui.theme.CardBackground
import com.simplereminder.ui.theme.PrimaryBackground
import com.simplereminder.ui.theme.TextSecondary

private data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

private val bottomNavItems = listOf(
    BottomNavItem("Home", Icons.Default.Home, Screen.Home.route),
    BottomNavItem("All", Icons.Default.List, Screen.AllReminders.route),
    BottomNavItem("Calendar", Icons.Default.DateRange, Screen.Calendar.route),
    BottomNavItem("Archived", Icons.Default.Archive, Screen.Archived.route)
)

@Composable
fun AppNavigation(navController: NavHostController) {
    val isSignedIn = FirebaseAuth.getInstance().currentUser != null
    val startDestination = if (isSignedIn) Screen.Home.route else Screen.Auth.route

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.hierarchy?.any {
        it.route == Screen.Home.route ||
            it.route == Screen.AllReminders.route ||
            it.route == Screen.Calendar.route ||
            it.route == Screen.Archived.route
    } == true

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = CardBackground) {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == item.route
                        } == true
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            selected = selected,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentBlue,
                                selectedTextColor = AccentBlue,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = PrimaryBackground
                            ),
                            onClick = {
                                navController.navigate(item.route) {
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
        },
        containerColor = PrimaryBackground
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Auth.route) {
                AuthScreen(
                    onSignInSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                ReminderListScreen(
                    onAddReminder = {
                        navController.navigate(Screen.AddEditReminder.createRoute())
                    },
                    onEditReminder = { id ->
                        navController.navigate(Screen.AddEditReminder.createRoute(id))
                    },
                    onOpenSettings = {
                        navController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(Screen.AllReminders.route) {
                AllRemindersScreen(
                    onAddReminder = {
                        navController.navigate(Screen.AddEditReminder.createRoute())
                    },
                    onEditReminder = { id ->
                        navController.navigate(Screen.AddEditReminder.createRoute(id))
                    },
                    onOpenSettings = {
                        navController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(Screen.Calendar.route) {
                CalendarScreen(
                    onOpenSettings = {
                        navController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(Screen.Archived.route) {
                ArchivedScreen(
                    onOpenSettings = {
                        navController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(
                route = Screen.AddEditReminder.route,
                arguments = listOf(
                    navArgument("reminderId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                AddEditReminderScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSignOut = {
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
