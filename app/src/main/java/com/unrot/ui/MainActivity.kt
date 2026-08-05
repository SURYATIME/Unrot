package com.unrot.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.unrot.service.UsageMonitorService
import com.unrot.ui.analytics.AnalyticsScreen
import com.unrot.ui.analytics.AnalyticsViewModel
import com.unrot.ui.apps.AppsScreen
import com.unrot.ui.apps.AppsViewModel
import com.unrot.ui.home.HomeScreen
import com.unrot.ui.home.HomeViewModel
import com.unrot.ui.navigation.UnrotDestination
import com.unrot.ui.navigation.mainDestinations
import com.unrot.ui.oem.OemGuideScreen
import com.unrot.ui.onboarding.OnboardingScreen
import com.unrot.ui.onboarding.OnboardingViewModel
import com.unrot.ui.schedule.ScheduleScreen
import com.unrot.ui.schedule.ScheduleViewModel
import com.unrot.ui.settings.SettingsScreen
import com.unrot.ui.settings.SettingsViewModel
import com.unrot.ui.theme.UnrotTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UnrotTheme {
                UnrotApp()
            }
        }
    }
}

@Composable
fun UnrotApp() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val onboardingViewModel: OnboardingViewModel = hiltViewModel()
    val onboardingState by onboardingViewModel.state.collectAsState()

    LaunchedEffect(onboardingState.isComplete) {
        if (onboardingState.isComplete) {
            UsageMonitorService.start(context)
        }
    }
    val startDestination = if (onboardingState.isComplete) {
        UnrotDestination.Home.route
    } else {
        UnrotDestination.Onboarding.route
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = mainDestinations.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    mainDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                if (currentRoute != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo(UnrotDestination.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            composable(UnrotDestination.Onboarding.route) {
                OnboardingScreen(
                    viewModel = onboardingViewModel,
                    onComplete = {
                        navController.navigate(UnrotDestination.Home.route) {
                            popUpTo(UnrotDestination.Onboarding.route) { inclusive = true }
                        }
                    },
                    onOpenOemGuide = { navController.navigate(UnrotDestination.OemGuide.route) }
                )
            }
            composable(UnrotDestination.Home.route) {
                HomeScreen(
                    viewModel = hiltViewModel<HomeViewModel>(),
                    onNavigateToAnalytics = { navController.navigate(UnrotDestination.Analytics.route) }
                )
            }
            composable(UnrotDestination.Apps.route) {
                AppsScreen(viewModel = hiltViewModel<AppsViewModel>())
            }
            composable(UnrotDestination.Analytics.route) {
                AnalyticsScreen(viewModel = hiltViewModel<AnalyticsViewModel>())
            }
            composable(UnrotDestination.Schedule.route) {
                ScheduleScreen(viewModel = hiltViewModel<ScheduleViewModel>())
            }
            composable(UnrotDestination.Settings.route) {
                SettingsScreen(
                    viewModel = hiltViewModel<SettingsViewModel>(),
                    onOpenOemGuide = { navController.navigate(UnrotDestination.OemGuide.route) }
                )
            }
            composable(UnrotDestination.OemGuide.route) {
                OemGuideScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
