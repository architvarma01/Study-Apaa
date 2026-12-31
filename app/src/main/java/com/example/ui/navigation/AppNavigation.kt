package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.BackupViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.PlansViewModel
import com.example.ui.viewmodel.StudyLogViewModelFactory
import com.example.ui.viewmodel.TodayViewModel

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    Today("today", "Today", Icons.Filled.Today, Icons.Outlined.Today, "nav_today"),
    Plans("plans", "Plans", Icons.Filled.PlaylistAddCheck, Icons.Outlined.Checklist, "nav_plans"),
    History("history", "History", Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    Backup("backup", "Backup", Icons.Filled.CloudDone, Icons.Outlined.Save, "nav_backup"),
}

@Composable
fun StudyLogScaffold(factory: StudyLogViewModelFactory) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Today.route

    val todayViewModel: TodayViewModel = viewModel(factory = factory)
    val plansViewModel: PlansViewModel = viewModel(factory = factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = factory)
    val backupViewModel: BackupViewModel = viewModel(factory = factory)

    val navigateTo: (AppDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val jumpToTodayWithDate: (String) -> Unit = { isoDate ->
        todayViewModel.selectDate(isoDate)
        navigateTo(AppDestination.Today)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    AppDestination.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = EmeraldBright,
                                selectedTextColor = EmeraldBright,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag(dest.testTag),
                        )
                    }
                }
                VerticalDivider(color = ObsidianBorder, thickness = 1.dp)
                Scaffold(
                    containerColor = ObsidianBackground,
                    snackbarHost = { ObsidianSnackbarHost(snackbarHostState) },
                    modifier = Modifier.weight(1f),
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                        ) {
                            StudyLogNavHost(
                                navController = navController,
                                todayViewModel = todayViewModel,
                                plansViewModel = plansViewModel,
                                historyViewModel = historyViewModel,
                                backupViewModel = backupViewModel,
                                snackbarHostState = snackbarHostState,
                                onJumpToDate = jumpToTodayWithDate,
                            )
                        }
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { ObsidianSnackbarHost(snackbarHostState) },
                bottomBar = {
                    Surface(
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EmeraldBright,
                                        selectedTextColor = EmeraldBright,
                                        indicatorColor = EmeraldContainer,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    StudyLogNavHost(
                        navController = navController,
                        todayViewModel = todayViewModel,
                        plansViewModel = plansViewModel,
                        historyViewModel = historyViewModel,
                        backupViewModel = backupViewModel,
                        snackbarHostState = snackbarHostState,
                        onJumpToDate = jumpToTodayWithDate,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyLogNavHost(
    navController: androidx.navigation.NavHostController,
    todayViewModel: TodayViewModel,
    plansViewModel: PlansViewModel,
    historyViewModel: HistoryViewModel,
    backupViewModel: BackupViewModel,
    snackbarHostState: SnackbarHostState,
    onJumpToDate: (String) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.Today.route,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { it / 16 }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(160)) +
                slideOutHorizontally(animationSpec = tween(160)) { -it / 18 }
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { -it / 16 }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(160)) +
                slideOutHorizontally(animationSpec = tween(160)) { it / 18 }
        },
    ) {
        composable(AppDestination.Today.route) {
            TodayScreen(viewModel = todayViewModel, snackbarHostState = snackbarHostState)
        }
        composable(AppDestination.Plans.route) {
            PlansScreen(viewModel = plansViewModel, snackbarHostState = snackbarHostState)
        }
        composable(AppDestination.History.route) {
            HistoryScreen(
                viewModel = historyViewModel,
                snackbarHostState = snackbarHostState,
                onJumpToDate = onJumpToDate,
            )
        }
        composable(AppDestination.Backup.route) {
            BackupScreen(viewModel = backupViewModel, snackbarHostState = snackbarHostState)
        }
    }
}

@Composable
private fun ObsidianSnackbarHost(hostState: SnackbarHostState) {
    SnackbarHost(hostState = hostState) { data ->
        Surface(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            shape = MaterialTheme.shapes.medium,
            color = ObsidianSurfaceElevated,
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
            shadowElevation = 4.dp,
        ) {
            Snackbar(
                snackbarData = data,
                containerColor = ObsidianSurfaceElevated,
                contentColor = TextPrimary,
                actionColor = EmeraldBright,
                shape = MaterialTheme.shapes.medium,
            )
        }
    }
}
