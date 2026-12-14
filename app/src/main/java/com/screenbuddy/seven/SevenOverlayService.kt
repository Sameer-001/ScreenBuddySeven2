package com.screenbuddy.seven

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class SevenOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.screenbuddy.seven.START"
        const val ACTION_STOP = "com.screenbuddy.seven.STOP"
        const val ACTION_SWITCH_BUDDY = "com.screenbuddy.seven.SWITCH_BUDDY"
        const val EXTRA_BUDDY_ID = "extra_buddy_id"
        private const val CHANNEL_ID = "seven_buddy_channel"
        private const val NOTIF_ID = 707
    }

    private lateinit var windowManager: WindowManager
    private var rootContainer: LinearLayout? = null
    private lateinit var avatarView: LivingAvatarView
    private lateinit var speechBubble: TextView
    private lateinit var actionPanel: LinearLayout
    private lateinit var modeBadge: TextView

    private var currentMode: BuddyMode = BuddyMode.BARBER_SEVEN
    private var isPinned: Boolean = false
    private var isMenuOpen: Boolean = false
    private var isCareExpanded: Boolean = false

    private val handler = Handler(Looper.getMainLooper())
    private val idleRunnable = object : Runnable {
        override fun run() {
            if (!isMenuOpen) {
                val line = BuddyRepository.getRandomLine(currentMode)
                showExpressiveLine(line, 4600L)
                playIdleBob()
            }
            handler.postDelayed(this, 14000L)
        }
    }

    private val hideBadgeRunnable = Runnable {
        modeBadge.animate()
            .alpha(0f)
            .setDuration(400L)
            .withEndAction {
                modeBadge.visibility = View.GONE
                modeBadge.alpha = 1f
            }
            .start()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        loadSavedMode()
        startForegroundSafely()
        createOverlayView()
        avatarView.startAnimationLoop()
        handler.postDelayed(idleRunnable, 3500L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SWITCH_BUDDY -> {
                val targetId = intent.getStringExtra(EXTRA_BUDDY_ID)
                val nextMode = if (targetId != null) {
                    BuddyMode.values().find { it.id == targetId } ?: toggleMode()
                } else {
                    toggleMode()
                }
                applyBuddyMode(nextMode, announce = true)
            }
        }
        return START_STICKY
    }

    private fun loadSavedMode() {
        val prefs = getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getString("buddy_mode", BuddyMode.BARBER_SEVEN.id)
        currentMode = BuddyMode.values().find { it.id == savedId } ?: BuddyMode.BARBER_SEVEN
    }

    private fun saveMode(mode: BuddyMode) {
        getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("buddy_mode", mode.id)
            .apply()
    }

    private fun toggleMode(): BuddyMode {
        return if (currentMode == BuddyMode.BARBER_SEVEN) {
            BuddyMode.KILLER_SEVEN
        } else {
            BuddyMode.BARBER_SEVEN
        }
    }

    private fun startForegroundSafely() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Seven Screen Buddy",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val switchIntent = PendingIntent.getService(
            this, 1,
            Intent(this, SevenOverlayService::class.java).apply { action = ACTION_SWITCH_BUDDY },
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ScreenBuddy: ${currentMode.title}")
            .setContentText("Tap buddy on screen for actions or switch persona.")
            .setContentIntent(openIntent)
            .addAction(0, "Switch Buddy", switchIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun createOverlayView() {
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(180)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        speechBubble = TextView(this).apply {
            textSize = 12.5f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            maxWidth = dp(235)
            visibility = View.GONE
            elevation = dp(4).toFloat()
        }
        container.addView(speechBubble)

        avatarView = LivingAvatarView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(108), dp(164)).apply {
                topMargin = dp(4)
            }
        }
        container.addView(avatarView)

        // Temporary Persona Badge (sticks for 3.5 seconds when summoned/switched)
        modeBadge = TextView(this).apply {
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(2), dp(8), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(2)
            }
        }
        container.addView(modeBadge)

        actionPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            visibility = View.GONE
            elevation = dp(6).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(242), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
        }
        container.addView(actionPanel)

        setupDragAndTap(avatarView, params, container)

        rootContainer = container
        windowManager.addView(container, params)
        applyBuddyMode(currentMode, announce = true)
    }

    private fun showTemporaryBadge() {
        handler.removeCallbacks(hideBadgeRunnable)
        modeBadge.animate().cancel()
        modeBadge.alpha = 1f
        modeBadge.visibility = View.VISIBLE
        handler.postDelayed(hideBadgeRunnable, 3500L)
    }

    private fun applyBuddyMode(mode: BuddyMode, announce: Boolean) {
        currentMode = mode
        saveMode(mode)

        avatarView.setBuddyMode(mode)
        avatarView.layoutParams = (avatarView.layoutParams as LinearLayout.LayoutParams).apply {
            width = if (mode == BuddyMode.KILLER_SEVEN) dp(116) else dp(106)
            height = if (mode == BuddyMode.KILLER_SEVEN) dp(152) else dp(164)
        }

        speechBubble.background = GradientDrawable().apply {
            setColor(mode.bubbleBgColor)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(2), mode.accentColor)
        }
        speechBubble.setTextColor(mode.bubbleTextColor)

        modeBadge.text = if (mode == BuddyMode.BARBER_SEVEN) "✂️ Barber Seven" else "🗡️ Shadow Killer Seven"
        modeBadge.background = GradientDrawable().apply {
            setColor(mode.accentColor)
            cornerRadius = dp(10).toFloat()
        }
        modeBadge.setTextColor(Color.WHITE)
        showTemporaryBadge()

        rebuildActionPanel()
        playSwitchAnimation()

        if (announce) {
            val introLine = if (mode == BuddyMode.BARBER_SEVEN) {
                BuddyLine(
                    text = "Wu Liuqi reporting! Da Bo J Hair Salon is open for business!",
                    emotion = FacialEmotion.SMUG_GRIN,
                    lookX = 0.25f,
                    lookY = -0.15f
                )
            } else {
                BuddyLine(
                    text = "Shadow Killer Seven awakened. Thousand Demon Daggers ready.",
                    emotion = FacialEmotion.COLD_ASSASSIN,
                    lookX = 0f,
                    lookY = 0f
                )
            }
            showExpressiveLine(introLine, 4200L)
        }
    }

    private fun rebuildActionPanel() {
        actionPanel.removeAllViews()
        actionPanel.background = GradientDrawable().apply {
            setColor(0xF2111827.toInt())
            cornerRadius = dp(14).toFloat()
            setStroke(dp(2), currentMode.accentColor)
        }

        val header = TextView(this).apply {
            text = currentMode.title
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        actionPanel.addView(header)

        val sub = TextView(this).apply {
            text = currentMode.subtitle
            textSize = 10.5f
            setTextColor(0xFF9CA3AF.toInt())
            setPadding(0, 0, 0, dp(6))
        }
        actionPanel.addView(sub)

        // 1. Switch Buddy Button
        val switchBtn = createPanelButton(
            label = if (currentMode == BuddyMode.BARBER_SEVEN) {
                "🔄 Switch to Shadow Killer Seven"
            } else {
                "🔄 Switch to Barber Seven"
            },
            bgColor = currentMode.accentColor
        ) {
            applyBuddyMode(toggleMode(), announce = true)
        }
        actionPanel.addView(switchBtn)

        // 2. Signature Bio Actions
        for (action in BuddyRepository.getActions(currentMode)) {
            val btn = createPanelButton(action.label, 0xFF1F2937.toInt()) {
                isMenuOpen = false
                actionPanel.visibility = View.GONE
                runBuddyAction(action)
            }
            actionPanel.addView(btn)
        }

        // 3. Enclosed Collapsible Care & Wellness Tab (prevents menu clutter)
        val careToggleBtn = createPanelButton(
            label = if (isCareExpanded) "💚 Care & Reminders ▴" else "💚 Care & Reminders ▾",
            bgColor = 0xFF065F46.toInt()
        ) {
            isCareExpanded = !isCareExpanded
            rebuildActionPanel()
        }
        actionPanel.addView(careToggleBtn)

        if (isCareExpanded) {
            val careContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(6), dp(4), dp(6), dp(6))
                background = GradientDrawable().apply {
                    setColor(0xFF0B2922.toInt())
                    cornerRadius = dp(8).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(3)
                }
            }

            for (careAction in BuddyRepository.getCareActions(currentMode)) {
                val subBtn = createPanelButton(careAction.label, 0xFF134E4A.toInt()) {
                    isMenuOpen = false
                    isCareExpanded = false
                    actionPanel.visibility = View.GONE
                    runBuddyAction(careAction)
                }
                careContainer.addView(subBtn)
            }
            actionPanel.addView(careContainer)
        }

        // 4. Utility Row (Pin, Talk, Hide)
        val utilityRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
        }

        val pinBtn = createSmallRowButton(if (isPinned) "📌 Pinned" else "📍 Free Move") {
            isPinned = !isPinned
            rebuildActionPanel()
            showExpressiveLine(
                BuddyLine(
                    text = if (isPinned) "Pinned in place!" else "Free drag unlocked!",
                    emotion = FacialEmotion.SMUG_GRIN,
                    lookX = 0f,
                    lookY = -0.2f
                ),
                2200L
            )
        }

        val talkBtn = createSmallRowButton("💬 Talk") {
            isMenuOpen = false
            actionPanel.visibility = View.GONE
            showExpressiveLine(BuddyRepository.getRandomLine(currentMode), 4500L)
        }

        val closeBtn = createSmallRowButton("✖ Hide") {
            stopSelf()
        }

        utilityRow.addView(pinBtn)
        utilityRow.addView(talkBtn)
        utilityRow.addView(closeBtn)
        actionPanel.addView(utilityRow)
    }

    private fun createPanelButton(label: String, bgColor: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(8).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createSmallRowButton(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 10.5f
            gravity = Gravity.CENTER
            setTextColor(0xFFE5E7EB.toInt())
            setPadding(dp(4), dp(6), dp(4), dp(6))
            background = GradientDrawable().apply {
                setColor(0xFF374151.toInt())
                cornerRadius = dp(8).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(3)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun setupDragAndTap(
        target: View,
        params: WindowManager.LayoutParams,
        container: View
    ) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        target.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) {
                        moved = true
                    }
                    if (!isPinned && moved) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(container, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isMenuOpen = !isMenuOpen
                        actionPanel.visibility = if (isMenuOpen) View.VISIBLE else View.GONE
                        if (isMenuOpen) {
                            avatarView.setExpression(
                                newEmotion = if (currentMode == BuddyMode.BARBER_SEVEN) FacialEmotion.SMUG_GRIN else FacialEmotion.COLD_ASSASSIN,
                                lookX = 0f,
                                lookY = 0.35f,
                                speaking = false
                            )
                            rebuildActionPanel()
                        } else {
                            isCareExpanded = false
                            avatarView.setSpeaking(false)
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun showExpressiveLine(line: BuddyLine, durationMs: Long) {
        speechBubble.text = line.text
        speechBubble.visibility = View.VISIBLE

        avatarView.setExpression(
            newEmotion = line.emotion,
            lookX = line.lookX,
            lookY = line.lookY,
            speaking = true
        )

        handler.removeCallbacks(stopMouthRunnable)
        handler.removeCallbacks(hideSpeechRunnable)

        val speakDuration = (durationMs * 0.65f).toLong().coerceAtLeast(1400L)
        handler.postDelayed(stopMouthRunnable, speakDuration)
        handler.postDelayed(hideSpeechRunnable, durationMs)
    }

    private val stopMouthRunnable = Runnable {
        avatarView.setExpression(
            newEmotion = FacialEmotion.NEUTRAL,
            lookX = 0f,
            lookY = 0f,
            speaking = false
        )
    }

    private val hideSpeechRunnable = Runnable {
        speechBubble.visibility = View.GONE
        avatarView.setSpeaking(false)
    }

    private fun playIdleBob() {
        ObjectAnimator.ofFloat(avatarView, View.TRANSLATION_Y, 0f, -12f, 0f).apply {
            duration = 620
            start()
        }
    }

    private fun playSwitchAnimation() {
        val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.5f, 1.08f, 1.0f)
        val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.5f, 1.08f, 1.0f)
        ObjectAnimator.ofPropertyValuesHolder(avatarView, scaleX, scaleY).apply {
            duration = 380
            interpolator = OvershootInterpolator()
            start()
        }
    }

    private fun runBuddyAction(action: BuddyAction) {
        showExpressiveLine(action.line, 4600L)
        when (action.animationType) {
            "SPIN_DASH" -> {
                ObjectAnimator.ofFloat(avatarView, View.ROTATION, 0f, 360f).apply {
                    duration = 550
                    start()
                }
            }
            "SLASH_BURST", "FLASH_STEP" -> {
                ObjectAnimator.ofFloat(avatarView, View.TRANSLATION_X, 0f, 45f, -35f, 0f).apply {
                    duration = 420
                    start()
                }
            }
            "BOUNCE_MORPH", "HOP_CHOP" -> {
                val sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.3f, 0.85f, 1f)
                val sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 0.75f, 1.25f, 1f)
                ObjectAnimator.ofPropertyValuesHolder(avatarView, sx, sy).apply {
                    duration = 550
                    start()
                }
            }
            "SHAKE_GUARD", "AURA_PULSE" -> {
                ObjectAnimator.ofFloat(avatarView, View.ALPHA, 1f, 0.35f, 1f, 0.45f, 1f).apply {
                    duration = 650
                    start()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        avatarView.stopAnimationLoop()
        handler.removeCallbacksAndMessages(null)
        rootContainer?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
    }
}
