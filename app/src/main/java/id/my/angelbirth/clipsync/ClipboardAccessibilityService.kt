package id.my.angelbirth.clipsync

import android.accessibilityservice.AccessibilityService
import android.content.ClipboardManager
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import id.my.angelbirth.clipsync.data.local.ClipSyncDatabase
import id.my.angelbirth.clipsync.data.local.ClipboardItem
import id.my.angelbirth.clipsync.data.remote.NetworkClient
import kotlinx.coroutines.*
import java.io.BufferedReader
import java.io.InputStreamReader

class ClipboardAccessibilityService : AccessibilityService() {

    private lateinit var clipboardManager: ClipboardManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var database: ClipSyncDatabase
    private var lastClipboardText: String? = null
    private var logcatJob: Job? = null

    private val clipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        serviceScope.launch {
            delay(100)
            withContext(Dispatchers.Main) {
                tryReadClipboard()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("ClipboardService", "Accessibility Service Connected")
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.addPrimaryClipChangedListener(clipChangedListener)
        database = ClipSyncDatabase.getDatabase(this)
        
        startLogcatMonitor()
    }

    private fun startLogcatMonitor() {
        logcatJob?.cancel()
        logcatJob = serviceScope.launch {
            try {
                // Monitor logcat for clipboard change messages
                // Note: User must run 'adb shell pm grant id.my.angelbirth.clipsync android.permission.READ_LOGS'
                val process = Runtime.getRuntime().exec("logcat -s ClipboardService")
                val reader = BufferedReader(InputStreamReader(process.inputStream))
                var line: String?
                while (isActive) {
                    line = reader.readLine()
                    if (line != null && line.contains("onPrimaryClipChanged")) {
                        Log.d("ClipboardService", "Logcat detected change")
                        withContext(Dispatchers.Main) {
                            tryReadClipboard()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("ClipboardService", "Logcat monitor error: ${e.message}")
            }
        }
    }

    private fun tryReadClipboard() {
        // Workaround: Show a tiny transparent overlay to make the app "active"
        if (!Settings.canDrawOverlays(this)) {
            Log.w("ClipboardService", "Cannot read clipboard: Overlay permission missing")
            // Fallback: try reading anyway, might work if app is in foreground
            readClipboardInternal()
            return
        }

        val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            1, 1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSPARENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        val dummyView = View(this)
        try {
            windowManager.addView(dummyView, params)
            readClipboardInternal()
        } catch (e: WindowManager.BadTokenException) {
            Log.e("ClipboardService", "BadTokenException adding overlay: ${e.message}")
        } catch (e: Exception) {
            Log.e("ClipboardService", "Error adding overlay: ${e.message}")
        } finally {
            try {
                windowManager.removeView(dummyView)
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun readClipboardInternal() {
        try {
            val clipData = clipboardManager.primaryClip
            if (clipData != null && clipData.itemCount > 0) {
                val text = clipData.getItemAt(0).text?.toString()
                if (text != null && text != lastClipboardText) {
                    lastClipboardText = text
                    Log.d("ClipboardService", "Clipboard captured: $text")
                    processClipboardText(text)
                }
            }
        } catch (e: Exception) {
            Log.e("ClipboardService", "Read error: ${e.message}")
        }
    }

    private fun processClipboardText(text: String) {
        val item = ClipboardItem(text = text)
        serviceScope.launch {
            try {
                database.clipboardDao().insert(item)
                NetworkClient.apiService.syncClipboardItem(item)
            } catch (e: Exception) {
                Log.e("ClipboardService", "Process error", e)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Also check on interaction events as a fallback
        when (event?.eventType) {
            AccessibilityEvent.TYPE_VIEW_CLICKED,
            AccessibilityEvent.TYPE_VIEW_FOCUSED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                tryReadClipboard()
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        if (::clipboardManager.isInitialized) {
            clipboardManager.removePrimaryClipChangedListener(clipChangedListener)
        }
    }
}
