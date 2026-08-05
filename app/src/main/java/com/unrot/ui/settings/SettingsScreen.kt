package com.unrot.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.unrot.R

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenOemGuide: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = state.settings.defaultTopUpMinutes.toString(),
            onValueChange = { viewModel.setDefaultTopUp(it.toIntOrNull() ?: 5) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.default_top_up)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = state.settings.dailyResetHour.toString(),
            onValueChange = { viewModel.setResetHour(it.toIntOrNull() ?: 0) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.daily_reset_hour)) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(stringResource(R.string.privacy_note))
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onOpenOemGuide, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.oem_guide_title))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                viewModel.requestPermissionChange {
                    context.startActivity(viewModel.usageIntent())
                }
            },
            enabled = state.tamperCooldownSeconds == 0,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (state.tamperCooldownSeconds > 0) {
                    stringResource(R.string.tamper_cooldown, state.tamperCooldownSeconds)
                } else {
                    stringResource(R.string.confirm_disable)
                }
            )
        }
    }
}
