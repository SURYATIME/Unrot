package com.unrot.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.unrot.ui.block.BlockOverlayContent
import com.unrot.ui.theme.UnrotTheme
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages the lifecycle and display of a system-level overlay window used to block user interaction.
 *
 * This class uses the [WindowManager] to inject a [ComposeView] over other applications,
 * displaying the [BlockOverlayContent] when a restricted app or activity is triggered.
 *
 * @property context The application context used to access system services and create views.
 */
@Singleton
class BlockOverlayManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null

    suspend fun show(
        targetName: String,
        secondsUsed: Int,
        hardMode: Boolean,
        scheduledBlock: Boolean,
        topUpSummary: String?,
        lifecycleOwner: LifecycleOwner,
        onBreathRequested: () -> Unit
    ) = withContext(Dispatchers.Main) {
        if (overlayView != null) return@withContext
        Log.i("BlockOverlay", "Showing overlay for $targetName")
        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            (lifecycleOwner as? SavedStateRegistryOwner)?.let {
                setViewTreeSavedStateRegistryOwner(it)
            }
            (lifecycleOwner as? ViewModelStoreOwner)?.let {
                setViewTreeViewModelStoreOwner(it)
            }
            setContent {
                UnrotTheme {
                    BlockOverlayContent(
                        targetName = targetName,
                        secondsUsed = secondsUsed,
                        hardMode = hardMode,
                        scheduledBlock = scheduledBlock,
                        topUpSummary = topUpSummary,
                        onTakeBreath = onBreathRequested
                    )
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
        windowManager?.addView(composeView, params)
        overlayView = composeView
    }

    suspend fun dismiss() = withContext(Dispatchers.Main) {
        overlayView?.let { view ->
            windowManager?.removeView(view)
        }
        overlayView = null
        windowManager = null
    }
}
