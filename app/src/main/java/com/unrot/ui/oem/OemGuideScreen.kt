package com.unrot.ui.oem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.unrot.R

@Composable
fun OemGuideScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(stringResource(R.string.oem_guide_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        OemSection(
            title = "Google Pixel (stock Android)",
            steps = listOf(
                "Settings → Apps → Unrot → Battery → Unrestricted",
                "Settings → Apps → Unrot → Allow display over other apps",
                "Settings → Apps → Special app access → Usage access → Unrot → Allow"
            )
        )
        OemSection(
            title = "Samsung One UI",
            steps = listOf(
                "Settings → Apps → Unrot → Battery → Unrestricted",
                "Settings → Device care → Battery → Background usage limits → Never sleeping apps → Add Unrot",
                "Settings → Apps → Unrot → Appear on top → Allow"
            )
        )
        OemSection(
            title = "Xiaomi / HyperOS",
            steps = listOf(
                "Settings → Apps → Manage apps → Unrot → Autostart → Enable",
                "Settings → Apps → Unrot → Battery saver → No restrictions",
                "Security app → Permissions → Display pop-up windows → Unrot → Allow"
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun OemSection(title: String, steps: List<String>) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Spacer(modifier = Modifier.height(8.dp))
    steps.forEachIndexed { index, step ->
        Text("${index + 1}. $step")
        Spacer(modifier = Modifier.height(4.dp))
    }
    Spacer(modifier = Modifier.height(16.dp))
}
