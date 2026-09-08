package com.unrot.service

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.unrot.R
import com.unrot.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * An AccessibilityService that detects scroll events specifically on Instagram Reels and YouTube Shorts
 * and enforces anti-doomscroll behavior by executing a back action.
 */
@AndroidEntryPoint
class NoScrollAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var noScrollInstagram: Boolean = false
    private var noScrollYoutube: Boolean = false

    private var lastActionTimeInstagram: Long = 0
    private var lastActionTimeYoutube: Long = 0

    companion object {
        private const val TAG = "NoScrollService"
        private const val INSTAGRAM_PACKAGE = "com.instagram.android"
        private const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val DEBOUNCE_INTERVAL_MS = 1500L

        private val INSTAGRAM_REELS_KEYWORDS = listOf("clips", "reel", "clips_viewer", "clips_video")
        private val INSTAGRAM_REELS_TEXTS = listOf("reels", "reel", "original audio", "remix")

        private val YOUTUBE_SHORTS_KEYWORDS = listOf("shorts", "reel_player", "shorts_player", "reel_watch")
        private val YOUTUBE_SHORTS_TEXTS = listOf("shorts", "shorts player", "like this short", "dislike this short")
    }

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                noScrollInstagram = settings.noScrollInstagram
                noScrollYoutube = settings.noScrollYoutube
                Log.d(TAG, "Settings updated: IG=$noScrollInstagram, YT=$noScrollYoutube")
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return
        val now = System.currentTimeMillis()

        when (packageName) {
            INSTAGRAM_PACKAGE -> {
                if (noScrollInstagram && isScrollEvent(event)) {
                    if (isInstagramReelsActive(event)) {
                        if (now - lastActionTimeInstagram > DEBOUNCE_INTERVAL_MS) {
                            lastActionTimeInstagram = now
                            Log.i(TAG, "Blocking Instagram Reels scroll action")
                            performGlobalAction(GLOBAL_ACTION_BACK)
                            Toast.makeText(this, getString(R.string.no_scroll_title), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            YOUTUBE_PACKAGE -> {
                if (noScrollYoutube && isScrollEvent(event)) {
                    if (isYouTubeShortsActive(event)) {
                        if (now - lastActionTimeYoutube > DEBOUNCE_INTERVAL_MS) {
                            lastActionTimeYoutube = now
                            Log.i(TAG, "Blocking YouTube Shorts scroll action")
                            performGlobalAction(GLOBAL_ACTION_BACK)
                            Toast.makeText(this, getString(R.string.no_scroll_title), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun isScrollEvent(event: AccessibilityEvent): Boolean {
        return event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED ||
                (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
                        event.scrollDeltaY != 0)
    }

    private fun isInstagramReelsActive(event: AccessibilityEvent): Boolean {
        val className = event.className?.toString()?.lowercase() ?: ""
        if (INSTAGRAM_REELS_KEYWORDS.any { className.contains(it) }) return true

        val source = event.source
        if (source != null && containsKeywordOrResourceId(source, INSTAGRAM_REELS_KEYWORDS, INSTAGRAM_REELS_TEXTS)) {
            source.recycle()
            return true
        }

        val root = rootInActiveWindow ?: return false
        val active = containsKeywordOrResourceId(root, INSTAGRAM_REELS_KEYWORDS, INSTAGRAM_REELS_TEXTS)
        root.recycle()
        return active
    }

    private fun isYouTubeShortsActive(event: AccessibilityEvent): Boolean {
        val className = event.className?.toString()?.lowercase() ?: ""
        if (YOUTUBE_SHORTS_KEYWORDS.any { className.contains(it) }) return true

        val source = event.source
        if (source != null && containsKeywordOrResourceId(source, YOUTUBE_SHORTS_KEYWORDS, YOUTUBE_SHORTS_TEXTS)) {
            source.recycle()
            return true
        }

        val root = rootInActiveWindow ?: return false
        val active = containsKeywordOrResourceId(root, YOUTUBE_SHORTS_KEYWORDS, YOUTUBE_SHORTS_TEXTS)
        root.recycle()
        return active
    }

    private fun containsKeywordOrResourceId(
        node: AccessibilityNodeInfo,
        resourceKeywords: List<String>,
        textKeywords: List<String>,
        depth: Int = 0
    ): Boolean {
        if (depth > 10) return false

        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        if (resourceKeywords.any { viewId.contains(it) }) {
            return true
        }

        val text = node.text?.toString()?.lowercase() ?: ""
        val contentDesc = node.contentDescription?.toString()?.lowercase() ?: ""
        if (textKeywords.any { text.contains(it) || contentDesc.contains(it) }) {
            return true
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = containsKeywordOrResourceId(child, resourceKeywords, textKeywords, depth + 1)
            child.recycle()
            if (found) return true
        }
        return false
    }

    override fun onInterrupt() {
        Log.d(TAG, "NoScrollAccessibilityService interrupted")
    }
}
