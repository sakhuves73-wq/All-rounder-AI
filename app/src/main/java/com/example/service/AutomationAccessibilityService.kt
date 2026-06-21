package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.view.accessibility.AccessibilityEvent
import android.graphics.Path
import android.util.Log

class AutomationAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("AutomationService", "Omni Automation Service Connected!")
        isServiceActive = true
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Handle events if scripting needs to trace layout clicks/scrolls
    }

    override fun onInterrupt() {
        Log.w("AutomationService", "Omni Automation Service Interrupted!")
        isServiceActive = false
        instance = null
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceActive = false
        instance = null
    }

    // High fidelity utility to trigger click on XY coordinate dynamically
    fun performClickAt(x: Float, y: Float, callback: ((Boolean) -> Unit)? = null) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                super.onCompleted(gestureDescription)
                callback?.invoke(true)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                super.onCancelled(gestureDescription)
                callback?.invoke(false)
            }
        }, null)
    }

    // High fidelity utility to trigger scroll gesture dynamically
    fun performScroll(direction: String, callback: ((Boolean) -> Unit)? = null) {
        val path = Path()
        // Coordinates representing scroll on center of screen
        val screenWidth = 720f
        val screenHeight = 1280f
        val startX = screenWidth / 2
        var startY = screenHeight * 0.7f
        var endY = screenHeight * 0.3f
        
        if (direction == "UP") {
            startY = screenHeight * 0.3f
            endY = screenHeight * 0.7f
        }
        
        path.moveTo(startX, startY)
        path.lineTo(startX, endY)
        
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 400))
            .build()
            
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                super.onCompleted(gestureDescription)
                callback?.invoke(true)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                super.onCancelled(gestureDescription)
                callback?.invoke(false)
            }
        }, null)
    }

    companion object {
        var isServiceActive: Boolean = false
            private set
        
        private var instance: AutomationAccessibilityService? = null
        
        fun getService(): AutomationAccessibilityService? = instance
    }
}
