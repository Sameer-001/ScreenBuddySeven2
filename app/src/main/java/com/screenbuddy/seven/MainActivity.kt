package com.screenbuddy.seven

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var barberCard: LinearLayout
    private lateinit var killerCard: LinearLayout
    private var selectedMode: BuddyMode = BuddyMode.BARBER_SEVEN

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("seven_prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getString("buddy_mode", BuddyMode.BARBER_SEVEN.id)
        selectedMode = BuddyMode.values().find { it.id == savedId } ?: BuddyMode.BARBER_SEVEN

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
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }

        // Title
        root.addView(TextView(this).apply {
            text = "Scissor Seven • Screen Buddy"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })

        root.addView(TextView(this).apply {
            text = "Choose your active companion persona. You can also switch anytime directly from the floating buddy menu."
            textSize = 13.5f
            setTextColor(0xFF9CA3AF.toInt())
            setPadding(0, dp(6), 0, dp(18))
        })

        // Persona Cards Row
        val cardsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        barberCard = buildPersonaCard(
            mode = BuddyMode.BARBER_SEVEN,
            bioHighlights = "• Qi-Controlled Scissors\n• Gai-Ba Egg Morph\n• Solid as Gold: 7-Day Lock\n• Da Bo J Salon Banter"
        )
        killerCard = buildPersonaCard(
            mode = BuddyMode.KILLER_SEVEN,
            bioHighlights = "• Thousand Demon Daggers\n• Xuanwu Rank #1 Aura\n• Instinct Mode Speed\n• Ancient Dark Ice"
        )

        val leftParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
            marginEnd = dp(8)
        }
        val rightParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
            marginStart = dp(8)
        }
        cardsRow.addView(barberCard, leftParams)
        cardsRow.addView(killerCard, rightParams)
        root.addView(cardsRow)

        refreshCardSelection()

        // Launch Buddy Button
        val launchBtn = Button(this).apply {
            text = "Summon Seven on Screen"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(0xFF7C3AED.toInt())
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply {
                topMargin = dp(22)
            }
            setOnClickListener {
                launchBuddy()
            }
        }
        root.addView(launchBtn)

        // Quick Switch Running Buddy Button
        val switchBtn = Button(this).apply {
            text = "Switch Active Persona Now"
            textSize = 14f
            setTextColor(0xFFE5E7EB.toInt())
            background = GradientDrawable().apply {
                setColor(0xFF1F2937.toInt())
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), 0xFF4B5563.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply {
                topMargin = dp(10)
            }
            setOnClickListener {
                selectedMode = if (selectedMode == BuddyMode.BARBER_SEVEN) {
                    BuddyMode.KILLER_SEVEN
                } else {
                    BuddyMode.BARBER_SEVEN
                }
                saveSelection(selectedMode)
                refreshCardSelection()
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(this@MainActivity, SevenOverlayService::class.java).apply {
                        action = SevenOverlayService.ACTION_SWITCH_BUDDY
                        putExtra(SevenOverlayService.EXTRA_BUDDY_ID, selectedMode.id)
                    }
                    ContextCompat.startForegroundService(this@MainActivity, intent)
                }
            }
        }
        root.addView(switchBtn)

        // Stop Buddy Button
        val stopBtn = Button(this).apply {
            text = "Dismiss Buddy"
            textSize = 14f
            setTextColor(0xFFFCA5A5.toInt())
            background = GradientDrawable().apply {
                setColor(0xFF1F1216.toInt())
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), 0xFF7F1D1D.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
            ).apply {
                topMargin = dp(10)
            }
            setOnClickListener {
                stopService(Intent(this@MainActivity, SevenOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Seven dismissed.", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(stopBtn)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun buildPersonaCard(mode: BuddyMode, bioHighlights: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(14), dp(12), dp(14))

            addView(ImageView(this@MainActivity).apply {
                setImageResource(mode.avatarResId)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(dp(96), dp(120))
            })

            addView(TextView(this@MainActivity).apply {
                text = if (mode == BuddyMode.BARBER_SEVEN) "Barber Seven" else "Shadow Killer Seven"
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(2))
            })

            addView(TextView(this@MainActivity).apply {
                text = mode.rankLabel
                textSize = 11f
                setTextColor(mode.accentColor)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(8))
            })

            addView(TextView(this@MainActivity).apply {
                text = bioHighlights
                textSize = 11.5f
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
