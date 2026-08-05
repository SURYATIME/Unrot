package com.unrot.ui.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottomAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShadow
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.common.shader.verticalGradient
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.common.Dimensions
import com.patrykandpatrick.vico.core.common.shader.DynamicShader
import com.patrykandpatrick.vico.core.common.shape.Shape
import com.unrot.R
import com.unrot.domain.model.AnalyticsSummary

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel) {
    val state by viewModel.state.collectAsState()
    val summary = state.summary

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.analytics_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = state.days == 7, onClick = { viewModel.load(7) }, label = { Text("7 days") })
            FilterChip(selected = state.days == 30, onClick = { viewModel.load(30) }, label = { Text("30 days") })
        }
        summary?.let {
            Spacer(modifier = Modifier.height(12.dp))
            Text(stringResource(R.string.streak_days, it.streakDays))
            Text(stringResource(R.string.blocks_today, it.blocksToday))
            Text(stringResource(R.string.breathing_completed, it.breathingCompleted))
            Text(stringResource(R.string.breathing_abandoned, it.breathingAbandoned))
            Spacer(modifier = Modifier.height(24.dp))
            UsageChart(it)
        }
    }
}

@Composable
private fun UsageChart(summary: AnalyticsSummary) {
    val minutes = remember(summary) { summary.days.map { it.secondsUsed / 60f } }
    if (minutes.isEmpty()) return

    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(minutes) {
        modelProducer.runTransaction {
            lineSeries { series(minutes) }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val marker = rememberDefaultCartesianMarker(
        label = rememberTextComponent(
            color = MaterialTheme.colorScheme.onSurface,
            background = rememberShapeComponent(
                shape = Shape.rounded(allPercent = 20),
                color = MaterialTheme.colorScheme.surfaceBright,
                shadow = rememberShadow(radius = 4.dp, dy = 2.dp)
            ),
            padding = Dimensions.Empty // Simplest for now
        )
    )

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(
                lineProvider = LineCartesianLayer.LineProvider.series(
                    rememberLine(
                        fill = LineCartesianLayer.LineFill.single(fill(primaryColor)),
                        areaFill = LineCartesianLayer.AreaFill.single(
                            fill(DynamicShader.verticalGradient(arrayOf(primaryColor.copy(alpha = 0.4f), Color.Transparent)))
                        ),
                        pointConnector = LineCartesianLayer.PointConnector.cubic()
                    )
                )
            ),
            startAxis = rememberStartAxis(
                label = rememberAxisLabelComponent(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textSize = 10.sp
                ),
                line = null,
                tick = null,
                guideline = rememberLineComponent(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                    thickness = 1.dp
                )
            ),
            bottomAxis = rememberBottomAxis(
                label = rememberAxisLabelComponent(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textSize = 10.sp
                ),
                line = null,
                tick = null,
                valueFormatter = { x, _, _ ->
                    summary.days.getOrNull(x.toInt())?.let { day ->
                        day.dateKey.substringAfterLast("-")
                    } ?: ""
                }
            ),
            marker = marker
        ),
        modelProducer = modelProducer,
        modifier = Modifier.fillMaxWidth().height(240.dp)
    )
}
