package com.unrot.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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

    LaunchedEffect(Unit) {
        viewModel.checkPermissions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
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
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.no_scroll_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.no_scroll_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.no_scroll_instagram))
                    Switch(
                        checked = state.settings.noScrollInstagram,
                        onCheckedChange = { viewModel.toggleNoScrollInstagram(it) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.no_scroll_youtube))
                    Switch(
                        checked = state.settings.noScrollYoutube,
                        onCheckedChange = { viewModel.toggleNoScrollYoutube(it) }
                    )
                }

                if ((state.settings.noScrollInstagram || state.settings.noScrollYoutube) && !state.isAccessibilityEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.no_scroll_accessibility_required),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { context.startActivity(viewModel.accessibilityIntent()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.enable_accessibility))
                    }
                }
            }
        }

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
