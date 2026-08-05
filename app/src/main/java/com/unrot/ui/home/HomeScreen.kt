
package com.unrot.ui.home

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.unrot.R
import com.unrot.util.DateKeys
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToAnalytics: () -> Unit
) {

    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()

    // 1. The PullToRefreshBox wraps the ENTIRE screen
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            coroutineScope.launch {
                isRefreshing = true
                viewModel.refresh()
                isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {

        // 2. A single LazyColumn handles both the headers and the list of cards
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp), // Padding applied here stops overlapping
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            // --- HEADER SECTION ---
            item {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    IconButton(onClick = onNavigateToAnalytics) {
                        Icon(Icons.Default.BarChart, contentDescription = "Analytics")
                    }
                }

                if (state.streakDays > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(R.string.streak_days, state.streakDays))
                }

                if (!state.permissionsOk) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.permissions_revoked),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (state.summaries.isEmpty()) {
                    Text(stringResource(R.string.no_apps_monitored))
                }
            }

            // --- APP CARDS SECTION ---
            if (state.summaries.isNotEmpty()) {
                items(state.summaries) { summary ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = summary.name, style = MaterialTheme.typography.titleMedium)

                            val remaining = (summary.budgetSeconds + summary.topUpSeconds - summary.secondsUsed)
                                .coerceAtLeast(0)

                            Text("Remaining: ${DateKeys.formatDuration(remaining)}")
                            Text("Used: ${DateKeys.formatMinutes(summary.secondsUsed)} / ${DateKeys.formatMinutes(summary.budgetSeconds)}")

                            if (summary.topUpCount > 0) {
                                Text(
                                    stringResource(
                                        R.string.top_up_summary,
                                        summary.name,
                                        summary.topUpCount,
                                        DateKeys.formatMinutes(summary.topUpSeconds)
                                    )
                                )
                            }

                            if (summary.hardMode) {
                                Text(stringResource(R.string.hard_mode))
                            }
                        }
                    }
                }
            }

            // Extra spacing at the bottom of the list
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
