package com.screenbuddy.seven

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

class LivingAvatarView(context: Context) : View(context) {

    private val barberBaseBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.avatar_barber_face_base)
    private val killerBaseBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.avatar_killer_seven)

    private var mode: BuddyMode = BuddyMode.BARBER_SEVEN
    private var emotion: FacialEmotion = FacialEmotion.NEUTRAL

    // Eye gaze & blink state
    private var targetLookX: Float = 0f
    private var targetLookY: Float = 0f
    private var currentLookX: Float = 0f
    private var currentLookY: Float = 0f
    private var blinkProgress: Float = 0f // 0f = open, 1f = closed

    // Mouth talking animation state
    private var isSpeaking: Boolean = false
    private var mouthOpenAmount: Float = 0f // 0f..1f
    private var animTick: Float = 0f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val uiHandler = Handler(Looper.getMainLooper())
    private var isRunning = false

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            animTick += 0.14f

            // Smooth eye gaze interpolation
            currentLookX += (targetLookX - currentLookX) * 0.18f
            currentLookY += (targetLookY - currentLookY) * 0.18f

            // Natural lip-sync syllable oscillation when speaking
            if (isSpeaking) {
                val wave = (sin(animTick * 2.6f) * 0.5f + 0.5f) * 0.75f +
                    (cos(animTick * 4.1f) * 0.25f + 0.25f) * 0.25f
                mouthOpenAmount = wave.coerceIn(0.12f, 1.0f)
            } else {
                mouthOpenAmount += (0f - mouthOpenAmount) * 0.25f
            }

            invalidate()
            uiHandler.postDelayed(this, 33L) // ~30 FPS smooth facial animation
        }
    }

    private val blinkRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            triggerBlink()
            val nextBlinkMs = (2400L..4800L).random()
            uiHandler.postDelayed(this, nextBlinkMs)
        }
    }

    private val wanderGazeRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            if (!isSpeaking) {
                targetLookX = listOf(-0.45f, -0.2f, 0f, 0.25f, 0.45f).random()
                targetLookY = listOf(-0.2f, 0f, 0.15f).random()
            }
            uiHandler.postDelayed(this, 2600L)
        }
    }

    fun startAnimationLoop() {
        if (isRunning) return
        isRunning = true
        uiHandler.post(frameRunnable)
        uiHandler.postDelayed(blinkRunnable, 1500L)
        uiHandler.postDelayed(wanderGazeRunnable, 2000L)
    }

    fun stopAnimationLoop() {
        isRunning = false
        uiHandler.removeCallbacksAndMessages(null)
    }

    fun setBuddyMode(newMode: BuddyMode) {
        mode = newMode
        invalidate()
    }

    fun setExpression(
        newEmotion: FacialEmotion,
        lookX: Float = 0f,
        lookY: Float = 0f,
        speaking: Boolean = false
    ) {
        emotion = newEmotion
        targetLookX = lookX.coerceIn(-1f, 1f)
        targetLookY = lookY.coerceIn(-1f, 1f)
        isSpeaking = speaking
        invalidate()
    }

    fun setSpeaking(speaking: Boolean) {
        isSpeaking = speaking
        if (!speaking) {
            emotion = FacialEmotion.NEUTRAL
            targetLookX = 0f
            targetLookY = 0f
        }
    }

    private fun triggerBlink() {
        // Quick 140ms realistic eyelid blink
        blinkProgress = 1f
        invalidate()
        uiHandler.postDelayed({
            blinkProgress = 0.45f
            invalidate()
        }, 70L)
        uiHandler.postDelayed({
            blinkProgress = 0f
            invalidate()
        }, 130L)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        // Subtle organic breathing motion (1.5px vertical drift)
        val breathOffsetY = sin(animTick * 0.45f) * (height * 0.008f)

        canvas.save()
        canvas.translate(0f, breathOffsetY)

        if (mode == BuddyMode.BARBER_SEVEN) {
            drawLivingBarberSeven(canvas)
        } else {
            drawLivingKillerSeven(canvas)
        }

        canvas.restore()
    }

    private fun drawLivingBarberSeven(canvas: Canvas) {
        val dst = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(barberBaseBitmap, null, dst, paint)

        // Normalized coordinates calibrated directly to avatar_barber_face_base.png (211 x 403)
        val w = width.toFloat()
        val h = height.toFloat()

        // Eye centers (left & right on screen)
        val leftEyeCx = w * 0.355f
        val rightEyeCx = w * 0.635f
        val eyeCy = h * 0.436f
        val eyeRx = w * 0.092f
        val eyeRy = when (emotion) {
            FacialEmotion.BROKE_PANIC -> h * 0.025f
            FacialEmotion.BATTLE_FIERCE, FacialEmotion.COLD_ASSASSIN -> h * 0.015f
            FacialEmotion.LOVE_STRUCK -> h * 0.021f
            else -> h * 0.018f
        }

        // 1. Signature Dark Eye Bags (under-eye shadows from Wu Liuqi's character design)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(215, 42, 13, 18)
        val leftBagRect = RectF(
            leftEyeCx - eyeRx * 0.98f,
            eyeCy - eyeRy * 0.25f,
            leftEyeCx + eyeRx * 0.95f,
            eyeCy + eyeRy * 1.62f
        )
        val rightBagRect = RectF(
            rightEyeCx - eyeRx * 0.95f,
            eyeCy - eyeRy * 0.25f,
            rightEyeCx + eyeRx * 0.98f,
            eyeCy + eyeRy * 1.62f
        )
        canvas.drawOval(leftBagRect, paint)
        canvas.drawOval(rightBagRect, paint)

        // 2. Solid Opaque 3D-Shaded Sclera (Whites of the eyes — completely filled, never transparent!)
        drawSingleRealisticEye(
            canvas = canvas,
            cx = leftEyeCx,
            cy = eyeCy,
            rx = eyeRx,
            ry = eyeRy,
            isLeftEye = true
        )
        drawSingleRealisticEye(
            canvas = canvas,
            cx = rightEyeCx,
            cy = eyeCy,
            rx = eyeRx,
            ry = eyeRy,
            isLeftEye = false
        )

        // 3. Blush cheeks when thinking of Thirteen (LOVE_STRUCK)
        if (emotion == FacialEmotion.LOVE_STRUCK) {
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(115, 244, 114, 132)
            canvas.drawOval(
                RectF(leftEyeCx - eyeRx * 0.8f, eyeCy + h * 0.036f, leftEyeCx + eyeRx * 0.6f, eyeCy + h * 0.056f),
                paint
            )
            canvas.drawOval(
                RectF(rightEyeCx - eyeRx * 0.6f, eyeCy + h * 0.036f, rightEyeCx + eyeRx * 0.8f, eyeCy + h * 0.056f),
                paint
            )
        }

        // 4. Expressive Animated Eyebrows
        drawBarberEyebrows(canvas, w, h, leftEyeCx, rightEyeCx, eyeCy)

        // 5. Animated Mouth (Lip-sync + Emotion Expressions)
        drawBarberMouth(canvas, w, h)
    }

    private fun drawSingleRealisticEye(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        isLeftEye: Boolean
    ) {
        val eyeRect = RectF(cx - rx, cy - ry, cx + rx, cy + ry)

        // Sclera gradient (bright ivory center, soft realistic shadow under upper eyelid)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            cx, cy - ry,
            cx, cy + ry,
            intArrayOf(0xFFD5DCE6.toInt(), 0xFFFFFFFF.toInt(), 0xFFF3F4F6.toInt()),
            floatArrayOf(0f, 0.38f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(eyeRect, paint)
        paint.shader = null

        // Clip pupil & iris cleanly inside the sclera oval
        canvas.save()
        val clipPath = Path().apply { addOval(eyeRect, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        // Pupil position shifted by gaze vector
        val maxOffsetX = rx * 0.36f
        val maxOffsetY = ry * 0.28f
        val irisCx = cx + currentLookX * maxOffsetX
        val irisCy = cy + currentLookY * maxOffsetY
        val irisR = (ry * 0.88f).coerceAtLeast(rx * 0.38f)

        // Hazel-brown iris (Seven's canon eye color) with radial depth
        paint.shader = RadialGradient(
            irisCx, irisCy,
            irisR,
            intArrayOf(0xFF2B120C.toInt(), 0xFF5C2C1D.toInt(), 0xFF3A1810.toInt()),
            floatArrayOf(0f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(irisCx, irisCy, irisR, paint)
        paint.shader = null

        // Dark pupil core
        paint.color = 0xFF140705.toInt()
        canvas.drawCircle(irisCx, irisCy, irisR * 0.48f, paint)

        // Primary crisp white specular catchlight (brings eyes to life!)
        paint.color = Color.WHITE
        canvas.drawCircle(irisCx - irisR * 0.32f, irisCy - irisR * 0.30f, irisR * 0.24f, paint)
        // Secondary tiny rim reflection
        paint.color = Color.argb(200, 255, 255, 255)
        canvas.drawCircle(irisCx + irisR * 0.28f, irisCy + irisR * 0.26f, irisR * 0.11f, paint)

        // Upper eyelid skin cover (half-lidded deadpan baseline + full blink animation)
        val baseLidRatio = when (emotion) {
            FacialEmotion.BROKE_PANIC -> 0.05f
            FacialEmotion.HUNGRY_DROOL -> 0.12f
            FacialEmotion.BATTLE_FIERCE -> 0.34f
            FacialEmotion.LOVE_STRUCK -> 0.22f
            else -> 0.28f // Classic Seven half-lidded look
        }
        val effectiveLid = (baseLidRatio + blinkProgress * (1f - baseLidRatio)).coerceIn(0f, 1f)
        if (effectiveLid > 0.01f) {
            val lidBottom = (cy - ry) + (ry * 2f) * effectiveLid
            paint.color = if (isLeftEye) 0xFFFCC7A4.toInt() else 0xFFDBAC8E.toInt()
            canvas.drawRect(cx - rx - 2f, cy - ry - 2f, cx + rx + 2f, lidBottom, paint)

            // Crisp dark upper lash/eyelid line
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (ry * 0.24f).coerceAtLeast(2.2f)
            paint.color = 0xFF230A0E.toInt()
            canvas.drawLine(cx - rx, lidBottom, cx + rx, lidBottom, paint)
            paint.style = Paint.Style.FILL
        }

        canvas.restore()
    }

    private fun drawBarberEyebrows(
        canvas: Canvas,
        w: Float,
        h: Float,
        leftEyeCx: Float,
        rightEyeCx: Float,
        eyeCy: Float
    ) {
        paint.style = Paint.Style.FILL
        paint.color = 0xFF351014.toInt()

        // Emotion-driven vertical shift & tilt
        val (yShift, innerLift, outerLift) = when (emotion) {
            FacialEmotion.BROKE_PANIC -> Triple(-h * 0.018f, -h * 0.014f, h * 0.008f) // Worried high brows
            FacialEmotion.BATTLE_FIERCE -> Triple(h * 0.008f, h * 0.015f, -h * 0.012f) // Steep angry V-brows
            FacialEmotion.SMUG_GRIN -> Triple(-h * 0.008f, -h * 0.004f, -h * 0.012f) // Cocky arch
            FacialEmotion.LOVE_STRUCK -> Triple(-h * 0.010f, -h * 0.012f, h * 0.005f) // Soft puppy brows
            FacialEmotion.HUNGRY_DROOL -> Triple(-h * 0.012f, -h * 0.008f, -h * 0.008f)
            else -> Triple(0f, 0f, 0f)
        }

        val browBaseY = eyeCy - h * 0.056f + yShift
        val browThick = h * 0.022f

        // Left thick angular brow (matching Seven's signature wedge shape)
        val leftBrow = Path().apply {
            moveTo(leftEyeCx - w * 0.115f, browBaseY - browThick * 0.55f + outerLift)
            lineTo(leftEyeCx + w * 0.105f, browBaseY + browThick * 0.25f + innerLift)
            lineTo(leftEyeCx + w * 0.095f, browBaseY + browThick * 0.95f + innerLift)
            lineTo(leftEyeCx - w * 0.125f, browBaseY + browThick * 0.25f + outerLift)
            close()
        }
        canvas.drawPath(leftBrow, paint)

        // Right thick angular brow
        val rightBrow = Path().apply {
            moveTo(rightEyeCx + w * 0.115f, browBaseY - browThick * 0.55f + outerLift)
            lineTo(rightEyeCx - w * 0.105f, browBaseY + browThick * 0.25f + innerLift)
            lineTo(rightEyeCx - w * 0.095f, browBaseY + browThick * 0.95f + innerLift)
            lineTo(rightEyeCx + w * 0.125f, browBaseY + browThick * 0.25f + outerLift)
            close()
        }
        canvas.drawPath(rightBrow, paint)
    }

    private fun drawBarberMouth(canvas: Canvas, w: Float, h: Float) {
        val mouthCx = w * 0.498f
        val mouthCy = h * 0.585f
        val mouthW = w * 0.12f

        if (isSpeaking && mouthOpenAmount > 0.15f) {
            // Animated open talking mouth (dark interior + tongue hint + crisp outline)
            val openH = h * (0.012f + mouthOpenAmount * 0.024f)
            val openW = mouthW * (0.75f + mouthOpenAmount * 0.35f)
            val mouthRect = RectF(mouthCx - openW * 0.5f, mouthCy - openH * 0.35f, mouthCx + openW * 0.5f, mouthCy + openH)

            paint.style = Paint.Style.FILL
            paint.color = 0xFF4A151B.toInt()
            canvas.drawRoundRect(mouthRect, openH * 0.5f, openH * 0.5f, paint)

            // Tongue / lower lip highlight
            paint.color = 0xFFE06D78.toInt()
            val tongueRect = RectF(
                mouthCx - openW * 0.32f,
                mouthCy + openH * 0.35f,
                mouthCx + openW * 0.32f,
                mouthCy + openH * 0.92f
            )
            canvas.drawOval(tongueRect, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.2f
            paint.color = 0xFF2B0D10.toInt()
            canvas.drawRoundRect(mouthRect, openH * 0.5f, openH * 0.5f, paint)
            paint.style = Paint.Style.FILL
            return
        }

        // Static / resting emotional mouth shapes
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = (w * 0.015f).coerceAtLeast(2.5f)
        paint.color = 0xFF7A4B3A.toInt()

        val path = Path()
        when (emotion) {
            FacialEmotion.SMUG_GRIN -> {
                // Cocky asymmetric smirk
                path.moveTo(mouthCx - mouthW * 0.45f, mouthCy + h * 0.004f)
                path.quadTo(mouthCx + mouthW * 0.1f, mouthCy + h * 0.012f, mouthCx + mouthW * 0.55f, mouthCy - h * 0.012f)
            }
            FacialEmotion.LOVE_STRUCK, FacialEmotion.HUNGRY_DROOL -> {
                // Happy curved smile
                path.moveTo(mouthCx - mouthW * 0.45f, mouthCy - h * 0.004f)
                path.quadTo(mouthCx, mouthCy + h * 0.016f, mouthCx + mouthW * 0.45f, mouthCy - h * 0.004f)
            }
            FacialEmotion.BROKE_PANIC -> {
                // Wavy stressed mouth
                path.moveTo(mouthCx - mouthW * 0.45f, mouthCy + h * 0.004f)
                path.cubicTo(
                    mouthCx - mouthW * 0.15f, mouthCy - h * 0.010f,
                    mouthCx + mouthW * 0.15f, mouthCy + h * 0.014f,
                    mouthCx + mouthW * 0.45f, mouthCy - h * 0.002f
                )
            }
            else -> {
                // Classic Wu Liuqi deadpan slight frown
                path.moveTo(mouthCx - mouthW * 0.42f, mouthCy + h * 0.005f)
                path.quadTo(mouthCx, mouthCy - h * 0.005f, mouthCx + mouthW * 0.42f, mouthCy + h * 0.005f)
            }
        }
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawLivingKillerSeven(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        // Subtle purple Xuanwu Qi aura behind Shadow Killer Seven when active/speaking
        if (isSpeaking || emotion == FacialEmotion.BATTLE_FIERCE) {
            val pulse = 0.65f + 0.35f * sin(animTick * 1.5f)
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(
                w * 0.5f, h * 0.45f,
                w * 0.52f,
                intArrayOf(
                    Color.argb((95 * pulse).toInt(), 139, 92, 246),
                    Color.argb(0, 139, 92, 246)
                ),
                floatArrayOf(0.2f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(w * 0.5f, h * 0.45f, w * 0.52f, paint)
            paint.shader = null
        }

        val dst = RectF(0f, 0f, w, h)
        canvas.drawBitmap(killerBaseBitmap, null, dst, paint)

        // Calibrated to avatar_killer_seven.png (117 x 270):
        // Eyes sit around y = 0.118*h, left eye x = 0.525*w, right eye x = 0.618*w
        val leftEyeCx = w * 0.525f + currentLookX * (w * 0.012f)
        val rightEyeCx = w * 0.618f + currentLookX * (w * 0.012f)
        val eyeCy = h * 0.118f + currentLookY * (h * 0.004f)

        // Glowing crimson/amber Instinct Mode eye glints over Shadow Killer Seven's eyes!
        if (blinkProgress < 0.5f) {
            val glowAlpha = if (isSpeaking || emotion == FacialEmotion.BATTLE_FIERCE) 235 else 175
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(glowAlpha, 239, 68, 68)
            val r = (w * 0.016f).coerceAtLeast(1.8f)
            canvas.drawCircle(leftEyeCx, eyeCy, r, paint)
            canvas.drawCircle(rightEyeCx, eyeCy, r, paint)

            // Crisp bright glint core
            paint.color = Color.argb(230, 254, 240, 138)
            canvas.drawCircle(leftEyeCx, eyeCy, r * 0.45f, paint)
            canvas.drawCircle(rightEyeCx, eyeCy, r * 0.45f, paint)
        } else {
            // Blinking dark eyelid line
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = 0xFF1E1018.toInt()
            canvas.drawLine(leftEyeCx - w * 0.025f, eyeCy, leftEyeCx + w * 0.025f, eyeCy, paint)
            canvas.drawLine(rightEyeCx - w * 0.025f, eyeCy, rightEyeCx + w * 0.025f, eyeCy, paint)
            paint.style = Paint.Style.FILL
        }

        // Subtle animated mouth movement when Shadow Killer Seven speaks
        if (isSpeaking && mouthOpenAmount > 0.25f) {
            val mCx = w * 0.572f
            val mCy = h * 0.146f
            paint.color = 0xFF3B0D14.toInt()
            canvas.drawOval(
                RectF(
                    mCx - w * 0.022f,
                    mCy - h * 0.003f,
                    mCx + w * 0.022f,
                    mCy + h * (0.003f + mouthOpenAmount * 0.005f)
                ),
                paint
            )
        }
    }
}
