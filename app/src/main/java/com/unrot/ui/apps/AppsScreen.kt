package com.unrot.ui.apps

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.IconButton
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
fun AppsScreen(viewModel: AppsViewModel) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.apps_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::showBucketDialog) {
                Text(stringResource(R.string.create_bucket))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::setSearchQuery,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.search_apps)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("Monitored", style = MaterialTheme.typography.titleMedium)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(state.monitored) { target ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(target.displayName)
                        Text("${target.dailyBudgetMinutes} min/day")
                    }
                    TextButton(onClick = { viewModel.deleteTarget(target.id) }) {
                        Text("Remove")
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text("Add app", style = MaterialTheme.typography.titleMedium)
            }
            items(viewModel.filteredApps()) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.showAddDialog(app.packageName) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(app.label)
                    Text(stringResource(R.string.add_app))
                }
            }
        }
    }

    if (state.showAddDialog) {
        AlertDialog(
            onDismissRequest = viewModel::hideAddDialog,
            title = { Text(stringResource(R.string.add_app)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = state.budgetMinutes,
                        onValueChange = viewModel::setBudgetMinutes,
                        label = { Text(stringResource(R.string.daily_budget)) }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = state.hardMode, onCheckedChange = viewModel::setHardMode)
                        Text(stringResource(R.string.hard_mode))
                    }
                }
            },
            confirmButton = {
                Button(onClick = viewModel::confirmAddApp) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideAddDialog) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (state.showBucketDialog) {
        AlertDialog(
            onDismissRequest = viewModel::hideBucketDialog,
            title = { Text(stringResource(R.string.create_bucket)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = state.bucketName,
                        onValueChange = viewModel::setBucketName,
                        label = { Text(stringResource(R.string.bucket_name)) }
                    )
                    OutlinedTextField(
                        value = state.budgetMinutes,
                        onValueChange = viewModel::setBudgetMinutes,
                        label = { Text(stringResource(R.string.daily_budget)) }
                    )
                    state.installedApps.take(8).forEach { app ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = app.packageName in state.bucketPackages,
                                onCheckedChange = { viewModel.toggleBucketPackage(app.packageName) }
                            )
                            Text(app.label)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = viewModel::confirmBucket) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideBucketDialog) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
