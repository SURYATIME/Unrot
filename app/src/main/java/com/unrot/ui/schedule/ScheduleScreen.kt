package com.unrot.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.unrot.R

@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.schedule_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = viewModel::showDialog) {
            Text(stringResource(R.string.add_schedule))
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            items(state.schedules) { schedule ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(schedule.name, style = MaterialTheme.typography.titleMedium)
                        Text("${schedule.startMinutes / 60}:00 - ${schedule.endMinutes / 60}:00")
                        if (!schedule.allowBypass) Text(stringResource(R.string.scheduled_block_active))
                    }
                    TextButton(onClick = { viewModel.deleteSchedule(schedule.id) }) {
                        Text("Delete")
                    }
                }
            }
        }
    }

    if (state.showDialog) {
        AlertDialog(
            onDismissRequest = viewModel::hideDialog,
            title = { Text(stringResource(R.string.add_schedule)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = viewModel::setName,
                        label = { Text("Name") }
                    )
                    OutlinedTextField(
                        value = state.startHour.toString(),
                        onValueChange = { viewModel.setStartHour(it.toIntOrNull() ?: 9) },
                        label = { Text("Start hour") }
                    )
                    OutlinedTextField(
                        value = state.endHour.toString(),
                        onValueChange = { viewModel.setEndHour(it.toIntOrNull() ?: 17) },
                        label = { Text("End hour") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = state.allowBypass, onCheckedChange = viewModel::setAllowBypass)
                        Text(stringResource(R.string.allow_bypass_during_schedule))
                    }
                }
            },
            confirmButton = {
                Button(onClick = viewModel::saveSchedule) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideDialog) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
