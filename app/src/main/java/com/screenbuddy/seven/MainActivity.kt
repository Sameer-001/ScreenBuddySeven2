package com.screenbuddy.seven

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var barberCard: LinearLayout
    private lateinit var killerCard: LinearLayout
    private lateinit var sizeValueLabel: TextView
    private lateinit var actionsContainer: LinearLayout
    private lateinit var careSubContainer: LinearLayout
    private lateinit var careToggleBtn: Button
    private lateinit var reminderListContainer: LinearLayout
    private lateinit var selectedTimeBtn: Button

    private var selectedMode: BuddyMode = BuddyMode.BARBER_SEVEN
    private var isCareExpanded: Boolean = false
    private var selectedCalendar: Calendar = Calendar.getInstance().apply {
        add(Calendar.MINUTE, 5)
    }

    private val reminderUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshReminderList()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getString("buddy_mode", BuddyMode.BARBER_SEVEN.id)
        selectedMode = BuddyMode.values().find { it.id == savedId } ?: BuddyMode.BARBER_SEVEN
        val savedScale = prefs.getFloat("avatar_scale", 1.0f).coerceIn(0.6f, 1.6f)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFF0B0F19.toInt())
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(32))
        }

        // Header
        root.addView(TextView(this).apply {
            text = "Scissor Seven • Screen Buddy"
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })

        root.addView(TextView(this).apply {
            text = "Tapping Seven on screen only makes him chat—all controls, size settings, actions, and reminders live right here."
            textSize = 13f
            setTextColor(0xFF9CA3AF.toInt())
            setPadding(0, dp(4), 0, dp(16))
        })

        // 1. Persona Cards
        val cardsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        barberCard = buildPersonaCard(
            mode = BuddyMode.BARBER_SEVEN,
            bioHighlights = "• Qi Scissors & Gai-Ba Egg\n• Da Bo J Salon Banter\n• Expressive Lip-Sync"
        )
        killerCard = buildPersonaCard(
            mode = BuddyMode.KILLER_SEVEN,
            bioHighlights = "• Thousand Demon Daggers\n• Xuanwu Rank #1 Aura\n• Crimson Gaze & Lip-Sync"
        )

        cardsRow.addView(
            barberCard,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { marginEnd = dp(6) }
        )
        cardsRow.addView(
            killerCard,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dp(6) }
        )
        root.addView(cardsRow)
        refreshCardSelection()

        // Summon & Dismiss Row
        val summonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        }

        val launchBtn = Button(this).apply {
            text = "Summon Seven"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(0xFF7C3AED.toInt())
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1.3f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener { launchBuddy() }
        }

        val stopBtn = Button(this).apply {
            text = "Dismiss"
            textSize = 14f
            setTextColor(0xFFFCA5A5.toInt())
            background = GradientDrawable().apply {
                setColor(0xFF1F1216.toInt())
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), 0xFF7F1D1D.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 0.7f).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                stopService(Intent(this@MainActivity, SevenOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Seven dismissed.", Toast.LENGTH_SHORT).show()
            }
        }
        summonRow.addView(launchBtn)
        summonRow.addView(stopBtn)
        root.addView(summonRow)

        // 2. Avatar Size Control Section
        val sizeBox = createSectionCard().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        }

        val sizeHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        sizeHeaderRow.addView(TextView(this).apply {
            text = "📐 Avatar Size"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        sizeValueLabel = TextView(this).apply {
            text = "${(savedScale * 100).toInt()}%"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFA78BFA.toInt())
        }
        sizeHeaderRow.addView(sizeValueLabel)
        sizeBox.addView(sizeHeaderRow)

        val sizeSeekBar = SeekBar(this).apply {
            max = 100 // maps 0..100 -> 60%..160%
            progress = ((savedScale - 0.6f) * 100f).toInt().coerceIn(0, 100)
            setPadding(0, dp(10), 0, dp(4))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val scale = 0.6f + (progress / 100f)
                    sizeValueLabel.text = "${(scale * 100).toInt()}%"
                    getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putFloat("avatar_scale", scale)
                        .apply()
                    if (Settings.canDrawOverlays(this@MainActivity)) {
                        val intent = Intent(this@MainActivity, SevenOverlayService::class.java).apply {
                            action = SevenOverlayService.ACTION_UPDATE_SIZE
                            putExtra(SevenOverlayService.EXTRA_SCALE, scale)
                        }
                        startService(intent)
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        sizeBox.addView(sizeSeekBar)
        root.addView(sizeBox)

        // 3. Buddy Actions & Enclosed Care Tab (Inside App — keeps floating avatar clean!)
        val actionsBox = createSectionCard().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        }
        actionsBox.addView(TextView(this).apply {
            text = "⚡ Buddy Actions & Controls"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(8))
        })

        // Quick row: Talk + Lock/Unlock Drag
        val quickControlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(6)
            }
        }
        val talkBtn = createStyledActionBtn("💬 Random Line", 0xFF1F2937.toInt()) {
            sendOverlayCommand(SevenOverlayService.ACTION_RANDOM_TALK)
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
            }
        }
        val pinBtn = createStyledActionBtn("📌 Lock / Unlock Move", 0xFF1F2937.toInt()) {
            sendOverlayCommand(SevenOverlayService.ACTION_TOGGLE_PIN)
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(4)
            }
        }
        quickControlRow.addView(talkBtn)
        quickControlRow.addView(pinBtn)
        actionsBox.addView(quickControlRow)

        actionsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        actionsBox.addView(actionsContainer)

        // Enclosed Collapsible Care & Wellness Tab
        careToggleBtn = createStyledActionBtn("💚 Care & Wellness Reminders ▾", 0xFF065F46.toInt()) {
            isCareExpanded = !isCareExpanded
            careToggleBtn.text = if (isCareExpanded) "💚 Care & Wellness Reminders ▴" else "💚 Care & Wellness Reminders ▾"
            careSubContainer.visibility = if (isCareExpanded) View.VISIBLE else View.GONE
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
        }
        actionsBox.addView(careToggleBtn)

        careSubContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        actionsBox.addView(careSubContainer)

        rebuildActionButtons()
        root.addView(actionsBox)

        // 4. Planned Reminders Section (Add multiple reminders -> Seven pops up on screen at scheduled time with Snooze & Complete!)
        val reminderBox = createSectionCard().apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        }
        reminderBox.addView(TextView(this).apply {
            text = "⏰ Planned Reminders"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        reminderBox.addView(TextView(this).apply {
            text = "When the time comes, Seven will appear on screen to notify you with Snooze & Complete options."
            textSize = 12f
            setTextColor(0xFF9CA3AF.toInt())
            setPadding(0, dp(2), 0, dp(10))
        })

        val reminderInput = EditText(this).apply {
            hint = "e.g., Drink water, Meeting, Take medicine..."
            setHintTextColor(0xFF6B7280.toInt())
            setTextColor(Color.WHITE)
            textSize = 13.5f
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(0xFF1F2937.toInt())
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), 0xFF374151.toInt())
            }
        }
        reminderBox.addView(reminderInput)

        val pickerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }

        selectedTimeBtn = Button(this).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(0xFF1E293B.toInt())
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), 0xFF3B82F6.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1.2f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener { openDateTimePicker() }
        }
        updateTimeButtonLabel()

        val addReminderBtn = Button(this).apply {
            text = "+ Add Reminder"
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(0xFF2563EB.toInt())
                cornerRadius = dp(10).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 0.8f).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                val title = reminderInput.text.toString().trim()
                if (title.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Please enter a reminder note first.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (selectedCalendar.timeInMillis <= System.currentTimeMillis()) {
                    Toast.makeText(this@MainActivity, "Please pick a future time.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Please allow overlay permission so Seven can pop up!", Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    return@setOnClickListener
                }
                ReminderManager.addReminder(this@MainActivity, title, selectedCalendar.timeInMillis)
                reminderInput.setText("")
                // Advance default picker by 10 mins for convenience when adding multiple reminders
                selectedCalendar = Calendar.getInstance().apply { add(Calendar.MINUTE, 10) }
                updateTimeButtonLabel()
                refreshReminderList()
                Toast.makeText(this@MainActivity, "Reminder scheduled with Seven!", Toast.LENGTH_SHORT).show()
            }
        }

        pickerRow.addView(selectedTimeBtn)
        pickerRow.addView(addReminderBtn)
        reminderBox.addView(pickerRow)

        reminderListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        }
        reminderBox.addView(reminderListContainer)
        refreshReminderList()

        root.addView(reminderBox)

        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refreshReminderList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(
                reminderUpdateReceiver,
                IntentFilter("com.screenbuddy.seven.REMINDERS_CHANGED"),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            registerReceiver(
                reminderUpdateReceiver,
                IntentFilter("com.screenbuddy.seven.REMINDERS_CHANGED")
            )
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(reminderUpdateReceiver)
        } catch (_: Exception) {
        }
    }

    private fun openDateTimePicker() {
        val now = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedCalendar.set(Calendar.YEAR, year)
                selectedCalendar.set(Calendar.MONTH, month)
                selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

                TimePickerDialog(
                    this,
                    { _, hourOfDay, minute ->
                        selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        selectedCalendar.set(Calendar.MINUTE, minute)
                        selectedCalendar.set(Calendar.SECOND, 0)
                        updateTimeButtonLabel()
                    },
                    selectedCalendar.get(Calendar.HOUR_OF_DAY),
                    selectedCalendar.get(Calendar.MINUTE),
                    false
                ).show()
            },
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH),
            now.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateTimeButtonLabel() {
        val fmt = SimpleDateFormat("hh:mm a • dd MMM", Locale.getDefault())
        selectedTimeBtn.text = "📅 ${fmt.format(selectedCalendar.time)}"
    }

    private fun refreshReminderList() {
        reminderListContainer.removeAllViews()
        val items = ReminderManager.getAllReminders(this)
        if (items.isEmpty()) {
            reminderListContainer.addView(TextView(this).apply {
                text = "No active reminders scheduled."
                textSize = 12f
                setTextColor(0xFF6B7280.toInt())
                setPadding(dp(4), dp(4), dp(4), dp(2))
            })
            return
        }

        for (rem in items) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = GradientDrawable().apply {
                    setColor(0xFF1F2937.toInt())
                    cornerRadius = dp(10).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(6)
                }
            }

            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            infoCol.addView(TextView(this).apply {
                text = rem.title
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
            infoCol.addView(TextView(this).apply {
                text = rem.formattedTime()
                textSize = 11f
                setTextColor(0xFFFBBF24.toInt())
            })
            row.addView(infoCol)

            val doneBtn = TextView(this).apply {
                text = "✅ Complete"
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(dp(10), dp(6), dp(10), dp(6))
                background = GradientDrawable().apply {
                    setColor(0xFF059669.toInt())
                    cornerRadius = dp(8).toFloat()
                }
                setOnClickListener {
                    ReminderManager.completeAndRemoveReminder(this@MainActivity, rem.id)
                    refreshReminderList()
                    Toast.makeText(this@MainActivity, "Reminder completed & removed!", Toast.LENGTH_SHORT).show()
                }
            }
            row.addView(doneBtn)
            reminderListContainer.addView(row)
        }
    }

    private fun rebuildActionButtons() {
        actionsContainer.removeAllViews()
        for (act in BuddyRepository.getActions(selectedMode)) {
            val btn = createStyledActionBtn(act.label, 0xFF1F2937.toInt()) {
                triggerActionOnOverlay(act.id)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(5)
                }
            }
            actionsContainer.addView(btn)
        }

        careSubContainer.removeAllViews()
        for (care in BuddyRepository.getCareActions(selectedMode)) {
            val btn = createStyledActionBtn(care.label, 0xFF134E4A.toInt()) {
                triggerActionOnOverlay(care.id)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(4)
                }
            }
            careSubContainer.addView(btn)
        }
    }

    private fun triggerActionOnOverlay(actionId: String) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Summon Seven first!", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, SevenOverlayService::class.java).apply {
            action = SevenOverlayService.ACTION_TRIGGER_ACTION
            putExtra(SevenOverlayService.EXTRA_ACTION_ID, actionId)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun sendOverlayCommand(actionStr: String) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Summon Seven first!", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, SevenOverlayService::class.java).apply {
            action = actionStr
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun createSectionCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                setColor(0xFF111827.toInt())
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), 0xFF1F2937.toInt())
            }
        }
    }

    private fun createStyledActionBtn(label: String, bgColor: Int, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 12.5f
            isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { onClick() }
        }
    }

    private fun buildPersonaCard(mode: BuddyMode, bioHighlights: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(10), dp(12), dp(10), dp(12))

            addView(ImageView(this@MainActivity).apply {
                setImageResource(mode.previewResId)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(dp(86), dp(108))
            })

            addView(TextView(this@MainActivity).apply {
                text = if (mode == BuddyMode.BARBER_SEVEN) "Barber Seven" else "Shadow Killer Seven"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(2))
            })

            addView(TextView(this@MainActivity).apply {
                text = mode.rankLabel
                textSize = 10.5f
                setTextColor(mode.accentColor)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(6))
            })

            addView(TextView(this@MainActivity).apply {
                text = bioHighlights
                textSize = 11f
                setTextColor(0xFFD1D5DB.toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            })

            setOnClickListener {
                selectedMode = mode
                saveSelection(mode)
                refreshCardSelection()
                rebuildActionButtons()
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(this@MainActivity, SevenOverlayService::class.java).apply {
                        action = SevenOverlayService.ACTION_SWITCH_BUDDY
                        putExtra(SevenOverlayService.EXTRA_BUDDY_ID, mode.id)
                    }
                    ContextCompat.startForegroundService(this@MainActivity, intent)
                }
            }
        }
    }

    private fun refreshCardSelection() {
        val barberSelected = selectedMode == BuddyMode.BARBER_SEVEN
        barberCard.background = GradientDrawable().apply {
            setColor(if (barberSelected) 0xFF172554.toInt() else 0xFF111827.toInt())
            cornerRadius = dp(16).toFloat()
            setStroke(dp(2), if (barberSelected) BuddyMode.BARBER_SEVEN.accentColor else 0xFF374151.toInt())
        }

        val killerSelected = selectedMode == BuddyMode.KILLER_SEVEN
        killerCard.background = GradientDrawable().apply {
            setColor(if (killerSelected) 0xFF2E1065.toInt() else 0xFF111827.toInt())
            cornerRadius = dp(16).toFloat()
            setStroke(dp(2), if (killerSelected) BuddyMode.KILLER_SEVEN.accentColor else 0xFF374151.toInt())
        }
    }

    private fun saveSelection(mode: BuddyMode) {
        getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("buddy_mode", mode.id)
            .apply()
    }

    private fun launchBuddy() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Please allow 'Display over other apps' for ScreenBuddy Seven",
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        val intent = Intent(this, SevenOverlayService::class.java).apply {
            action = SevenOverlayService.ACTION_SWITCH_BUDDY
            putExtra(SevenOverlayService.EXTRA_BUDDY_ID, selectedMode.id)
        }
        ContextCompat.startForegroundService(this, intent)
        Toast.makeText(this, "${selectedMode.title} summoned!", Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
