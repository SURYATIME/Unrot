package com.unrot.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.ui.graphics.vector.ImageVector

sealed class UnrotDestination(val route: String, val label: String, val icon: ImageVector) {
    data object Home : UnrotDestination("home", "Today", Icons.Default.Home)
    data object Apps : UnrotDestination("apps", "Apps", Icons.Default.Apps)
    data object Analytics : UnrotDestination("analytics", "Analytics", Icons.Default.BarChart)
    data object Schedule : UnrotDestination("schedule", "Schedule", Icons.Default.Schedule)
    data object Settings : UnrotDestination("settings", "Settings", Icons.Default.Settings)
    data object Onboarding : UnrotDestination("onboarding", "Onboarding", Icons.Default.Settings)
    data object OemGuide : UnrotDestination("oem_guide", "OEM Guide", Icons.Default.Settings)
}

val mainDestinations = listOf(
    UnrotDestination.Home,
    UnrotDestination.Apps,
    UnrotDestination.Schedule,
    UnrotDestination.Settings
)
