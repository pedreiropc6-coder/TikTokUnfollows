package com.example.tiktokunfollow

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.random.Random

class TikTokUnfollowService : AccessibilityService() {

    companion object {
        const val ACTION_SHOW_OVERLAY = "com.example.tiktokunfollow.SHOW_OVERLAY"
    }

    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var floatingContainer: LinearLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var mainButton: TextView? = null
    private var closeButton: TextView? = null

    private var isRunning = false
    private var unfollowedCount = 0
    private var consecutiveEmptyScrolls = 0

    private val followingLabels = setOf("seguindo", "following")
    private val friendsLabels = setOf("amigos", "friends")

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            processCurrentScreen()
        }
    }

    private val showOverlayReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            setupFloatingOverlay()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        ContextCompat.registerReceiver(
            this,
            showOverlayReceiver,
            IntentFilter(ACTION_SHOW_OVERLAY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        setupFloatingOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // O loop controlado por handler gerencia o ritmo com atraso aleatório.
    }

    override fun onInterrupt() {
        stopAutomation()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(showOverlayReceiver)
        } catch (_: IllegalArgumentException) {
            // Receptor já removido.
        }
        stopAutomation()
        hideFloatingOverlay()
    }

    private fun setupFloatingOverlay() {
        if (floatingContainer != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val main = TextView(this).apply {
            text = "Iniciar (0)"
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#E91E63"))
            setPadding(24, 14, 24, 14)
        }
        val close = TextView(this).apply {
            text = "✕"
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#B00020"))
            setPadding(18, 14, 18, 14)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(main)
            addView(close)
        }
        mainButton = main
        closeButton = close

        // Toque: arrastar move o flutuante; toque curto liga/pausa ou fecha.
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = overlayParams?.x ?: 0
                    startY = overlayParams?.y ?: 0
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > 15f || abs(dy) > 15f)) {
                        dragging = true
                    }
                    if (dragging) {
                        overlayParams?.x = startX + dx.toInt()
                        overlayParams?.y = startY + dy.toInt()
                        overlayParams?.let { windowManager?.updateViewLayout(container, it) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging) {
                        val loc = IntArray(2)
                        closeButton?.getLocationOnScreen(loc)
                        val closeRect = Rect(
                            loc[0], loc[1],
                            loc[0] + (closeButton?.width ?: 0),
                            loc[1] + (closeButton?.height ?: 0)
                        )
                        if (closeRect.contains(event.rawX.toInt(), event.rawY.toInt())) {
                            hideFloatingOverlay()
                        } else if (isRunning) {
                            stopAutomation()
                        } else {
                            startAutomation()
                        }
                    }
                    dragging = false
                    true
                }
                else -> false
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 220
        }

        windowManager?.addView(container, params)
        floatingContainer = container
        overlayParams = params
    }

    private fun hideFloatingOverlay() {
        stopAutomation()
        floatingContainer?.let { container ->
            try {
                windowManager?.removeView(container)
            } catch (_: IllegalArgumentException) {
                // A sobreposição já pode ter sido removida pelo Android.
            }
        }
        floatingContainer = null
        overlayParams = null
        mainButton = null
        closeButton = null
    }

    private fun startAutomation() {
        isRunning = true
        unfollowedCount = 0
        consecutiveEmptyScrolls = 0
        updateButtonLabel()
        handler.postDelayed(loopRunnable, 600L)
    }

    private fun stopAutomation() {
        isRunning = false
        handler.removeCallbacks(loopRunnable)
        updateButtonLabel()
    }

    private fun updateButtonLabel() {
        val maxLimit = ServicePrefs.getMaxLimit(this)
        mainButton?.post {
            mainButton?.text = if (isRunning) {
                "Pausar ($unfollowedCount/$maxLimit)"
            } else {
                "Iniciar ($unfollowedCount)"
            }
            mainButton?.setBackgroundColor(
                Color.parseColor(if (isRunning) "#2E7D32" else "#E91E63")
            )
        }
    }

    private fun processCurrentScreen() {
        val maxLimit = ServicePrefs.getMaxLimit(this)
        if (unfollowedCount >= maxLimit) {
            stopAutomation()
            return
        }

        val root = rootInActiveWindow
        if (root == null) {
            scheduleNextStep()
            return
        }

        val targetNode = findNextFollowingButton(root)
        if (targetNode != null) {
            consecutiveEmptyScrolls = 0
            val clicked = performClickOnNodeOrParent(targetNode)
            if (clicked) {
                unfollowedCount++
                updateButtonLabel()
            }
            scheduleNextStep()
        } else {
            consecutiveEmptyScrolls++
            if (consecutiveEmptyScrolls >= 6) {
                stopAutomation()
                return
            }
            performScrollUp {
                scheduleNextStep()
            }
        }
    }

    /**
     * Procura um botão com texto exatamente igual a "Seguindo"/"Following"
     * na metade direita da lista e abaixo do cabeçalho de abas, ignorando "Amigos".
     */
    private fun findNextFollowingButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val displayMetrics = resources.displayMetrics
        val minTopPx = (displayMetrics.heightPixels * 0.22f).toInt()
        val maxBottomPx = (displayMetrics.heightPixels * 0.90f).toInt()
        val minLeftPx = (displayMetrics.widthPixels * 0.50f).toInt()

        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val text = node.text?.toString()?.trim()?.lowercase() ?: ""

            if (text.isNotEmpty() && text !in friendsLabels && text in followingLabels) {
                val rect = Rect()
                node.getBoundsInScreen(rect)
                if (rect.top >= minTopPx && rect.bottom <= maxBottomPx && rect.left >= minLeftPx) {
                    return node
                }
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return null
    }

    private fun performClickOnNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
        }
        return false
    }

    private fun performScrollUp(onComplete: () -> Unit) {
        val displayMetrics = resources.displayMetrics
        val x = displayMetrics.widthPixels * 0.5f
        val startY = displayMetrics.heightPixels * 0.75f
        val endY = displayMetrics.heightPixels * 0.28f

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 450L))
            .build()

        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                onComplete()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                onComplete()
            }
        }, null)

        if (!dispatched) {
            onComplete()
        }
    }

    private fun scheduleNextStep() {
        if (!isRunning) return
        val baseDelay = ServicePrefs.getDelayMs(this)
        val jitter = Random.nextLong(300L, 1200L)
        handler.postDelayed(loopRunnable, baseDelay + jitter)
    }
}
