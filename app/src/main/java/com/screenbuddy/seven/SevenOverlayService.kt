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
        const val ACTION_UPDATE_SIZE = "com.screenbuddy.seven.UPDATE_SIZE"
        const val ACTION_TRIGGER_ACTION = "com.screenbuddy.seven.TRIGGER_ACTION"
        const val ACTION_TRIGGER_REMINDER = "com.screenbuddy.seven.TRIGGER_REMINDER"
        const val ACTION_RANDOM_TALK = "com.screenbuddy.seven.RANDOM_TALK"
        const val ACTION_TOGGLE_PIN = "com.screenbuddy.seven.TOGGLE_PIN"

        const val EXTRA_BUDDY_ID = "extra_buddy_id"
        const val EXTRA_ACTION_ID = "extra_action_id"
        const val EXTRA_SCALE = "extra_scale"

        private const val CHANNEL_ID = "seven_buddy_channel"
        private const val NOTIF_ID = 707
    }

    private lateinit var windowManager: WindowManager
    private var rootContainer: LinearLayout? = null
    private lateinit var avatarView: LivingAvatarView
    private lateinit var speechBubble: TextView
    private lateinit var modeBadge: TextView
    private lateinit var reminderCard: LinearLayout
    private lateinit var reminderTitleText: TextView

    private var currentMode: BuddyMode = BuddyMode.BARBER_SEVEN
    private var currentScale: Float = 1.0f
    private var isPinned: Boolean = false
    private var activeReminderId: Int = -1

    private val handler = Handler(Looper.getMainLooper())
    private val idleRunnable = object : Runnable {
        override fun run() {
            if (activeReminderId == -1) {
                val line = BuddyRepository.getRandomLine(currentMode)
                showExpressiveLine(line, 4600L)
                playIdleBob()
            }
            handler.postDelayed(this, 16000L)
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
        loadPrefs()
        startForegroundSafely()
        createOverlayView()
        avatarView.startAnimationLoop()
        handler.postDelayed(idleRunnable, 4000L)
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
            ACTION_UPDATE_SIZE -> {
                val scale = intent.getFloatExtra(EXTRA_SCALE, loadSavedScale())
                applyAvatarScale(scale)
            }
            ACTION_TRIGGER_ACTION -> {
                val actionId = intent.getStringExtra(EXTRA_ACTION_ID)
                if (actionId != null) {
                    val act = BuddyRepository.findActionById(currentMode, actionId)
                    if (act != null) {
                        runBuddyAction(act)
                    }
                }
            }
            ACTION_RANDOM_TALK -> {
                showExpressiveLine(BuddyRepository.getRandomLine(currentMode), 4500L)
                playIdleBob()
            }
            ACTION_TOGGLE_PIN -> {
                isPinned = !isPinned
                getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("is_pinned", isPinned)
                    .apply()
                showExpressiveLine(
                    BuddyLine(
                        text = if (isPinned) "Position locked!" else "Free drag unlocked!",
                        emotion = FacialEmotion.SMUG_GRIN,
                        lookX = 0f,
                        lookY = -0.2f
                    ),
                    2400L
                )
            }
            ACTION_TRIGGER_REMINDER -> {
                val remId = intent.getIntExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, -1)
                val remTitle = intent.getStringExtra(ReminderAlarmReceiver.EXTRA_REMINDER_TITLE) ?: "Reminder!"
                if (remId != -1) {
                    presentReminderOnScreen(remId, remTitle)
                }
            }
        }
        return START_STICKY
    }

    private fun loadPrefs() {
        val prefs = getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getString("buddy_mode", BuddyMode.BARBER_SEVEN.id)
        currentMode = BuddyMode.values().find { it.id == savedId } ?: BuddyMode.BARBER_SEVEN
        currentScale = prefs.getFloat("avatar_scale", 1.0f).coerceIn(0.6f, 1.6f)
        isPinned = prefs.getBoolean("is_pinned", false)
    }

    private fun loadSavedScale(): Float {
        return getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
            .getFloat("avatar_scale", 1.0f)
            .coerceIn(0.6f, 1.6f)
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
            .setContentText("Tap buddy on screen to chat, or open app for controls & reminders.")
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
            y = dp(170)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        // Speech bubble
        speechBubble = TextView(this).apply {
            textSize = 12.5f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            maxWidth = dp(235)
            visibility = View.GONE
            elevation = dp(4).toFloat()
        }
        container.addView(speechBubble)

        // Living animated avatar view (clean — NO menu below it when tapped!)
        avatarView = LivingAvatarView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(106), dp(164)).apply {
                topMargin = dp(4)
            }
        }
        container.addView(avatarView)

        // Temporary Persona Name Badge (auto-hides after 3.5 seconds)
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

        // Reminder Alert Card (ONLY appears when a scheduled reminder triggers!)
        reminderCard = buildReminderAlertCard()
        container.addView(reminderCard)

        setupDragAndTap(avatarView, params, container)

        rootContainer = container
        windowManager.addView(container, params)
        applyBuddyMode(currentMode, announce = true)
    }

    private fun buildReminderAlertCard(): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            visibility = View.GONE
            elevation = dp(6).toFloat()
            background = GradientDrawable().apply {
                setColor(0xF5111827.toInt())
                cornerRadius = dp(12).toFloat()
                setStroke(dp(2), 0xFFF59E0B.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(dp(225), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
        }

        val badge = TextView(this).apply {
            text = "⏰ REMINDER"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFFBBF24.toInt())
        }
        card.addView(badge)

        reminderTitleText = TextView(this).apply {
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, dp(2), 0, dp(8))
        }
        card.addView(reminderTitleText)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val snoozeBtn = TextView(this).apply {
            text = "💤 Snooze 5m"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = GradientDrawable().apply {
                setColor(0xFF374151.toInt())
                cornerRadius = dp(8).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
            }
            setOnClickListener {
                if (activeReminderId != -1) {
                    ReminderManager.snoozeReminder(this@SevenOverlayService, activeReminderId, 5)
                    activeReminderId = -1
                    reminderCard.visibility = View.GONE
                    showExpressiveLine(
                        BuddyLine(
                            text = "Got it! I'll remind you again in 5 minutes.",
                            emotion = FacialEmotion.SMUG_GRIN,
                            lookX = 0.2f,
                            lookY = -0.1f
                        ),
                        3000L
                    )
                }
            }
        }

        val completeBtn = TextView(this).apply {
            text = "✅ Complete"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = GradientDrawable().apply {
                setColor(0xFF059669.toInt())
                cornerRadius = dp(8).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(4)
            }
            setOnClickListener {
                if (activeReminderId != -1) {
                    ReminderManager.completeAndRemoveReminder(this@SevenOverlayService, activeReminderId)
                    activeReminderId = -1
                    reminderCard.visibility = View.GONE
                    // Notify MainActivity if open so list updates immediately
                    sendBroadcast(Intent("com.screenbuddy.seven.REMINDERS_CHANGED"))
                    showExpressiveLine(
                        BuddyLine(
                            text = "Task completed and cleared! Nicely done!",
                            emotion = FacialEmotion.WARM_CARE,
                            lookX = 0f,
                            lookY = 0f
                        ),
                        3200L
                    )
                }
            }
        }

        btnRow.addView(snoozeBtn)
        btnRow.addView(completeBtn)
        card.addView(btnRow)
        return card
    }

    private fun presentReminderOnScreen(reminderId: Int, title: String) {
        activeReminderId = reminderId
        reminderTitleText.text = title
        reminderCard.visibility = View.VISIBLE

        val alertMsg = if (currentMode == BuddyMode.BARBER_SEVEN) {
            "Hey! Time for your reminder: $title"
        } else {
            "Attention. Scheduled objective due now: $title"
        }

        showExpressiveLine(
            BuddyLine(
                text = alertMsg,
                emotion = if (currentMode == BuddyMode.BARBER_SEVEN) FacialEmotion.BROKE_PANIC else FacialEmotion.BATTLE_FIERCE,
                lookX = 0f,
                lookY = 0.2f
            ),
            9000L
        )
        playSwitchAnimation()
    }

    private fun applyAvatarScale(scale: Float) {
        currentScale = scale.coerceIn(0.6f, 1.6f)
        val baseW = if (currentMode == BuddyMode.KILLER_SEVEN) 116 else 106
        val baseH = if (currentMode == BuddyMode.KILLER_SEVEN) 152 else 164
        avatarView.layoutParams = (avatarView.layoutParams as LinearLayout.LayoutParams).apply {
            width = dp((baseW * currentScale).toInt())
            height = dp((baseH * currentScale).toInt())
        }
        avatarView.requestLayout()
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
        applyAvatarScale(currentScale)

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
                        // Tapping the avatar simply makes Seven speak a random bio line & animate his face (no menu popup under avatar!)
                        showExpressiveLine(BuddyRepository.getRandomLine(currentMode), 4200L)
                        playIdleBob()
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
