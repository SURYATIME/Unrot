package com.unrot.ui.block

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.unrot.R
import com.unrot.data.repository.UsageRepository
import com.unrot.domain.TimerEngine
import com.unrot.domain.model.BlockTrigger
import com.unrot.service.UsageMonitorService
import com.unrot.ui.block.BlockPhase.GATE
import com.unrot.ui.theme.UnrotTheme
import com.unrot.util.DateKeys
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BlockActivity : ComponentActivity() {

    @Inject lateinit var usageRepository: UsageRepository
    @Inject lateinit var timerEngine: TimerEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("BlockActivity", "onCreate: target=${intent.getStringExtra("target_name")} extras=${intent.extras?.keySet()}")
        val targetId = intent.getLongExtra(EXTRA_TARGET_ID, -1)
        if (targetId == -1L) {
            Log.e("BlockActivity", "No targetId provided, finishing")
            finish()
            return
        }
        val targetName = intent.getStringExtra(EXTRA_TARGET_NAME).orEmpty()
        val secondsUsed = intent.getIntExtra(EXTRA_SECONDS_USED, 0)
        val trigger = intent.getStringExtra(EXTRA_TRIGGER).orEmpty()
        val hardMode = intent.getBooleanExtra(EXTRA_HARD_MODE, false)
        val breathingSeconds = intent.getIntExtra(EXTRA_BREATHING_SECONDS, 5)
        val topUpMinutes = intent.getIntExtra(EXTRA_TOP_UP_MINUTES, 5)
        val topUpCount = intent.getIntExtra(EXTRA_TOP_UP_COUNT, 0)
        val topUpSeconds = intent.getIntExtra(EXTRA_TOP_UP_SECONDS, 0)

        val scheduledBlock = trigger == BlockTrigger.SCHEDULE.name
        val effectiveHardMode = hardMode || scheduledBlock

        setContent {
            UnrotTheme {
                BackHandler { /* Block back navigation during block/breathing */ }
                var phase by remember { mutableStateOf(GATE) }

                when (phase) {
                    GATE -> BlockOverlayContent(
                        targetName = targetName,
                        secondsUsed = secondsUsed,
                        hardMode = effectiveHardMode,
                        scheduledBlock = scheduledBlock,
                        topUpSummary = if (topUpCount > 0) {
                            getString(
                                R.string.top_up_summary,
                                targetName,
                                topUpCount,
                                DateKeys.formatMinutes(topUpSeconds)
                            )
                        } else null,
                        onTakeBreath = {
                            if (!effectiveHardMode) phase = BlockPhase.BREATHING
                        }
                    )

                    BlockPhase.BREATHING -> BreathingExercise(
                        totalSeconds = breathingSeconds,
                        onComplete = {
                            phase = BlockPhase.CONFIRMATION
                        },
                        onAbandon = {
                            lifecycleScope.launch {
                                usageRepository.recordBreathing(
                                    targetId, breathingSeconds, completed = false, topUpMinutes = 0
                                )
                            }
                        }
                    )

                    BlockPhase.CONFIRMATION -> ConfirmationScreen(
                        targetName = targetName,
                        onProceed = {
                            lifecycleScope.launch {
                                usageRepository.recordBreathing(
                                    targetId, breathingSeconds, completed = true, topUpMinutes = topUpMinutes
                                )
                                timerEngine.applyTopUp(targetId, topUpMinutes)
                                UsageMonitorService.refresh(this@BlockActivity)
                                finish()
                            }
                        },
                        onCancel = {
                            lifecycleScope.launch {
                                // Record as completed breathing but chose not to proceed? 
                                // Or just record breathing and finish.
                                usageRepository.recordBreathing(
                                    targetId, breathingSeconds, completed = true, topUpMinutes = 0
                                )
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d("BlockActivity", "onStart")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("BlockActivity", "onDestroy")
    }

    companion object {
        private const val EXTRA_TARGET_ID = "target_id"
        private const val EXTRA_TARGET_NAME = "target_name"
        private const val EXTRA_PACKAGE = "package_name"
        private const val EXTRA_SECONDS_USED = "seconds_used"
        private const val EXTRA_TRIGGER = "trigger"
        private const val EXTRA_HARD_MODE = "hard_mode"
        private const val EXTRA_BREATHING_SECONDS = "breathing_seconds"
        private const val EXTRA_TOP_UP_MINUTES = "top_up_minutes"
        private const val EXTRA_TOP_UP_COUNT = "top_up_count"
        private const val EXTRA_TOP_UP_SECONDS = "top_up_seconds"

        fun createIntent(
            context: Context,
            targetId: Long,
            targetName: String,
            packageName: String,
            secondsUsed: Int,
            trigger: String,
            hardMode: Boolean,
            breathingSeconds: Int,
            topUpMinutes: Int,
            topUpCount: Int,
            topUpSeconds: Int
        ): Intent = Intent(context, BlockActivity::class.java).apply {
            putExtra(EXTRA_TARGET_ID, targetId)
            putExtra(EXTRA_TARGET_NAME, targetName)
            putExtra(EXTRA_PACKAGE, packageName)
            putExtra(EXTRA_SECONDS_USED, secondsUsed)
            putExtra(EXTRA_TRIGGER, trigger)
            putExtra(EXTRA_HARD_MODE, hardMode)
            putExtra(EXTRA_BREATHING_SECONDS, breathingSeconds)
            putExtra(EXTRA_TOP_UP_MINUTES, topUpMinutes)
            putExtra(EXTRA_TOP_UP_COUNT, topUpCount)
            putExtra(EXTRA_TOP_UP_SECONDS, topUpSeconds)
        }
    }
}

private enum class BlockPhase {
    GATE,
    BREATHING,
    CONFIRMATION
}

@Composable
fun ConfirmationScreen(
    targetName: String,
    onProceed: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.proceed_to_app, targetName),
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onProceed,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.yes_proceed))
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.no_im_done), color = Color.White)
        }
    }
}

@Composable
fun BlockOverlayContent(
    targetName: String,
    secondsUsed: Int,
    hardMode: Boolean,
    scheduledBlock: Boolean,
    topUpSummary: String?,
    onTakeBreath: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = targetName,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.time_used_today, DateKeys.formatMinutes(secondsUsed)),
            color = Color.White.copy(alpha = 0.8f)
        )
        topUpSummary?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        }
        Spacer(modifier = Modifier.height(32.dp))
        when {
            scheduledBlock && hardMode -> Text(
                text = stringResource(R.string.scheduled_block_active),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            hardMode -> Text(
                text = stringResource(R.string.hard_mode_no_bypass),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            else -> Button(
                onClick = onTakeBreath,
                modifier = Modifier.semantics {
                    contentDescription = "Take a breath to continue"
                }
            ) {
                Text(stringResource(R.string.take_a_breath))
            }
        }
    }
}

@Composable
fun BreathingExercise(
    totalSeconds: Int,
    onComplete: () -> Unit,
    onAbandon: () -> Unit
) {
    var holding by remember { mutableStateOf(false) }
    var elapsed by remember { mutableIntStateOf(0) }

    LaunchedEffect(holding) {
        if (!holding) {
            if (elapsed in 1 until totalSeconds) {
                elapsed = 0
                onAbandon()
            }
            return@LaunchedEffect
        }
        elapsed = 0
        while (holding && elapsed < totalSeconds) {
            delay(1000)
            elapsed++
        }
        if (holding && elapsed >= totalSeconds) {
            onComplete()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "breath_loop")
    val ringProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(300.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            holding = true
                            try {
                                awaitRelease()
                            } finally {
                                holding = false
                            }
                        }
                    )
                }
        ) {
            // Background Track
            CircularProgressIndicator(
                progress = { 1f },
                modifier = Modifier.size(250.dp),
                color = Color(0xFF1E293B),
                strokeWidth = 12.dp,
            )

            // Animated Glowing Ring
            CircularProgressIndicator(
                progress = { ringProgress },
                modifier = Modifier.size(250.dp),
                color = Color(0xFF4DD0E1),
                strokeWidth = 12.dp,
                strokeCap = StrokeCap.Round
            )

            // Center Text
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (ringProgress > 0.5f) "Inhale" else "Exhale",
                    fontSize = 32.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (holding) "$elapsed / $totalSeconds s" else "Hold to breathe",
                    color = Color.LightGray,
                    fontSize = 16.sp
                )
            }
        }
    }
}
