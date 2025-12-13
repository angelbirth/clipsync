package id.my.angelbirth.clipsync

import android.accessibilityservice.AccessibilityService
import android.content.ClipboardManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.getSystemService

class AccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val clipboard = getSystemService<ClipboardManager>()
        val clip = clipboard?.primaryClip
        val text = clip?.getItemAt(0)?.text?.toString()
        text?.let {
            Log.d("AccessibilityService", "clipboard changed: $it")
        }
    }

    override fun onInterrupt() = Unit
}