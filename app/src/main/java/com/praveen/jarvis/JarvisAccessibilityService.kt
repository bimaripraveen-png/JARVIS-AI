package com.praveen.jarvis

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.Toast

class JarvisAccessibilityService : AccessibilityService() {
    private var windowManager: WindowManager? = null
    private var bubble: Button? = null
    private val commandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val command = intent?.getStringExtra("command").orEmpty().lowercase()
            performCommand(command)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val filter = IntentFilter(ACTION_COMMAND)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(commandReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(commandReceiver, filter)
        showBubble()
    }

    private fun showBubble() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val button = Button(this).apply {
            text = "J"
            textSize = 18f
            contentDescription = "Open JARVIS voice assistant"
            setOnClickListener {
                val launch = packageManager.getLaunchIntentForPackage(packageName)
                launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                if (launch != null) startActivity(launch)
            }
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                   else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            dp(54), dp(54), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL; x = dp(12) }
        try { windowManager?.addView(button, params); bubble = button } catch (_: Exception) {}
    }

    private fun performCommand(command: String) {
        when {
            command.contains("scroll down") || command.contains("next reel") || command.contains("swipe up") ||
                command.contains("next video") || command.contains("scroll") -> {
                if (!performGlobalAction(GLOBAL_ACTION_SCROLL_FORWARD)) swipe(true)
            }
            command.contains("scroll up") || command.contains("previous reel") || command.contains("swipe down") ->
                if (!performGlobalAction(GLOBAL_ACTION_SCROLL_BACKWARD)) swipe(false)
            command == "back" || command.contains("go back") -> performGlobalAction(GLOBAL_ACTION_BACK)
            command == "home" || command.contains("go home") -> performGlobalAction(GLOBAL_ACTION_HOME)
            command.contains("open messages") || command.contains("open dm") || command.contains("open chat") ->
                clickMatching(listOf("messages", "message", "inbox", "chats"))
            command.contains("like") -> clickMatching(listOf("like"))
            command.startsWith("tap ") || command.startsWith("click ") ->
                clickMatching(listOf(command.substringAfter(' ').trim()))
            else -> Toast.makeText(this, "JARVIS: command not supported on this screen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun clickMatching(labels: List<String>) {
        val root = rootInActiveWindow ?: return
        val target = findNode(root, labels)
        if (target != null) {
            val clickable = generateSequence(target) { it.parent }.firstOrNull { it.isClickable } ?: target
            clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        } else Toast.makeText(this, "Button not found on this screen", Toast.LENGTH_SHORT).show()
    }

    private fun findNode(node: AccessibilityNodeInfo, labels: List<String>): AccessibilityNodeInfo? {
        val description = node.contentDescription?.toString()?.lowercase().orEmpty()
        val text = node.text?.toString()?.lowercase().orEmpty()
        if (labels.any { it.isNotBlank() && (description.contains(it) || text.contains(it)) }) return node
        for (i in 0 until node.childCount) {
            val found = node.getChild(i)?.let { findNode(it, labels) }
            if (found != null) return found
        }
        return null
    }

    private fun swipe(up: Boolean) {
        val path = android.graphics.Path().apply {
            val x = resources.displayMetrics.widthPixels * 0.5f
            val y1 = resources.displayMetrics.heightPixels * if (up) 0.78f else 0.30f
            val y2 = resources.displayMetrics.heightPixels * if (up) 0.25f else 0.78f
            moveTo(x, y1); lineTo(x, y2)
        }
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 350)).build()
        dispatchGesture(gesture, null, null)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onInterrupt() {}
    override fun onDestroy() {
        try { unregisterReceiver(commandReceiver) } catch (_: Exception) {}
        try { bubble?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        super.onDestroy()
    }

    companion object { const val ACTION_COMMAND = "com.praveen.jarvis.ACCESSIBILITY_COMMAND" }
}