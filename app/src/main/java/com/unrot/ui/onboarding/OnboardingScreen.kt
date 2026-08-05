package com.unrot.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.unrot.R

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onComplete: () -> Unit,
    onOpenOemGuide: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val (title, desc) = when (state.step) {
        0 -> stringResource(R.string.permission_usage_title) to stringResource(R.string.permission_usage_desc)
        1 -> stringResource(R.string.permission_overlay_title) to stringResource(R.string.permission_overlay_desc)
        2 -> stringResource(R.string.permission_notifications_title) to stringResource(R.string.permission_notifications_desc)
        else -> stringResource(R.string.permission_battery_title) to stringResource(R.string.permission_battery_desc)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = desc, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(24.dp))

        when (state.step) {
            0 -> PermissionRow("Usage access", state.hasUsageAccess) {
                context.startActivity(viewModel.usageIntent())
            }
            1 -> PermissionRow("Overlay", state.hasOverlay) {
                context.startActivity(viewModel.overlayIntent())
            }
            2 -> PermissionRow("Notifications", state.hasNotifications) {
                viewModel.notificationPermission()?.let { permission ->
                    notificationLauncher.launch(permission)
                }
            }
            else -> PermissionRow("Battery", state.hasBatteryExemption) {
                context.startActivity(viewModel.batteryIntent())
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(onClick = onOpenOemGuide, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.oem_guide_title))
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (state.step > 0) {
                OutlinedButton(onClick = viewModel::previousStep) {
                    Text("Back")
                }
            }
            val canContinue = when (state.step) {
                0 -> state.hasUsageAccess
                1 -> state.hasOverlay
                else -> true
            }
            Button(
                onClick = {
                    if (state.step < 3) viewModel.nextStep() else {
                        viewModel.completeOnboarding()
                        onComplete()
                    }
                },
                enabled = canContinue
            ) {
                Text(
                    if (state.step < 3) stringResource(R.string.continue_label)
                    else stringResource(R.string.continue_label)
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onGrant: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = if (granted) "$label ✓" else label)
        if (!granted) {
            Button(onClick = onGrant) {
                Text(stringResource(R.string.grant_permission))
            }
        }
    }
}
