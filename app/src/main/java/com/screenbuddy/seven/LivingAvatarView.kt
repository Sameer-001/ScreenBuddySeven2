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
        BitmapFactory.decodeResource(resources, R.drawable.avatar_killer_live_base)

    private var mode: BuddyMode = BuddyMode.BARBER_SEVEN
    private var emotion: FacialEmotion = FacialEmotion.NEUTRAL

    private var targetLookX: Float = 0f
    private var targetLookY: Float = 0f
    private var currentLookX: Float = 0f
    private var currentLookY: Float = 0f
    private var blinkProgress: Float = 0f

    private var isSpeaking: Boolean = false
    private var mouthOpenAmount: Float = 0f
    private var animTick: Float = 0f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val uiHandler = Handler(Looper.getMainLooper())
    private var isRunning = false

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            animTick += 0.14f

            currentLookX += (targetLookX - currentLookX) * 0.18f
            currentLookY += (targetLookY - currentLookY) * 0.18f

            if (isSpeaking) {
                val wave = (sin(animTick * 2.6f) * 0.5f + 0.5f) * 0.75f +
                    (cos(animTick * 4.1f) * 0.25f + 0.25f) * 0.25f
                mouthOpenAmount = wave.coerceIn(0.12f, 1.0f)
            } else {
                mouthOpenAmount += (0f - mouthOpenAmount) * 0.25f
            }

            invalidate()
            uiHandler.postDelayed(this, 33L)
        }
    }

    private val blinkRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            triggerBlink()
            uiHandler.postDelayed(this, (2400L..4800L).random())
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
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawBitmap(barberBaseBitmap, null, RectF(0f, 0f, w, h), paint)

        val leftEyeCx = w * 0.355f
        val rightEyeCx = w * 0.635f
        val eyeCy = h * 0.436f
        val eyeRx = w * 0.092f
        val eyeRy = when (emotion) {
            FacialEmotion.BROKE_PANIC -> h * 0.025f
            FacialEmotion.BATTLE_FIERCE, FacialEmotion.COLD_ASSASSIN -> h * 0.015f
            FacialEmotion.LOVE_STRUCK, FacialEmotion.WARM_CARE -> h * 0.021f
            else -> h * 0.018f
        }

        // Under-eye shadows
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(215, 42, 13, 18)
        canvas.drawOval(
            RectF(leftEyeCx - eyeRx * 0.98f, eyeCy - eyeRy * 0.25f, leftEyeCx + eyeRx * 0.95f, eyeCy + eyeRy * 1.62f),
            paint
        )
        canvas.drawOval(
            RectF(rightEyeCx - eyeRx * 0.95f, eyeCy - eyeRy * 0.25f, rightEyeCx + eyeRx * 0.98f, eyeCy + eyeRy * 1.62f),
            paint
        )

        drawSingleRealisticEye(canvas, leftEyeCx, eyeCy, eyeRx, eyeRy, isLeftEye = true, isCrimson = false)
        drawSingleRealisticEye(canvas, rightEyeCx, eyeCy, eyeRx, eyeRy, isLeftEye = false, isCrimson = false)

        if (emotion == FacialEmotion.LOVE_STRUCK || emotion == FacialEmotion.WARM_CARE) {
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(95, 244, 114, 132)
            canvas.drawOval(
                RectF(leftEyeCx - eyeRx * 0.8f, eyeCy + h * 0.036f, leftEyeCx + eyeRx * 0.6f, eyeCy + h * 0.056f),
                paint
            )
            canvas.drawOval(
                RectF(rightEyeCx - eyeRx * 0.6f, eyeCy + h * 0.036f, rightEyeCx + eyeRx * 0.8f, eyeCy + h * 0.056f),
                paint
            )
        }

        drawBarberEyebrows(canvas, w, h, leftEyeCx, rightEyeCx, eyeCy)
        drawAnimatedMouth(canvas, w * 0.498f, h * 0.585f, w * 0.12f, h, 0xFF7A4B3A.toInt())
    }

    private fun drawLivingKillerSeven(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        // Pulsing violet Xuanwu aura behind portrait
        val pulse = 0.65f + 0.35f * sin(animTick * 1.4f)
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            w * 0.48f, h * 0.45f,
            w * 0.54f,
            intArrayOf(
                Color.argb((110 * pulse).toInt(), 124, 58, 237),
                Color.argb(0, 124, 58, 237)
            ),
            floatArrayOf(0.25f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.48f, h * 0.45f, w * 0.54f, paint)
        paint.shader = null

        canvas.drawBitmap(killerBaseBitmap, null, RectF(0f, 0f, w, h), paint)

        // Calibrated to new Shadow Killer Seven portrait (334 x 423)
        val leftEyeCx = w * 0.205f
        val leftEyeCy = h * 0.358f
        val rightEyeCx = w * 0.365f
        val rightEyeCy = h * 0.312f
        val eyeRx = w * 0.046f
        val eyeRy = h * 0.019f

        // Animated 3D crimson-amber Shadow Killer irises + specular catchlights + blinking eyelids
        drawKillerEye(canvas, leftEyeCx, leftEyeCy, eyeRx, eyeRy, tiltDeg = -10f)
        drawKillerEye(canvas, rightEyeCx, rightEyeCy, eyeRx * 1.08f, eyeRy * 1.08f, tiltDeg = -14f)

        // Animated mouth at calibrated portrait mouth coordinates (0.317w, 0.469h)
        drawAnimatedMouth(canvas, w * 0.317f, h * 0.469f, w * 0.095f, h, 0xFF8C5A52.toInt())
    }

    private fun drawKillerEye(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        tiltDeg: Float
    ) {
        canvas.save()
        canvas.rotate(tiltDeg, cx, cy)

        val eyeRect = RectF(cx - rx, cy - ry, cx + rx, cy + ry)
        val clipPath = Path().apply { addOval(eyeRect, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        val irisCx = cx + currentLookX * (rx * 0.32f)
        val irisCy = cy + currentLookY * (ry * 0.25f)
        val irisR = (ry * 0.92f).coerceAtLeast(rx * 0.42f)

        // Crimson-orange glowing Shadow Killer iris
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            irisCx, irisCy,
            irisR,
            intArrayOf(0xFF450A0A.toInt(), 0xFFDC2626.toInt(), 0xFFF97316.toInt()),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(irisCx, irisCy, irisR, paint)
        paint.shader = null

        // Dark pupil core
        paint.color = 0xFF1F0505.toInt()
        canvas.drawCircle(irisCx, irisCy, irisR * 0.42f, paint)

        // Crisp specular catchlight
        paint.color = Color.WHITE
        canvas.drawCircle(irisCx - irisR * 0.28f, irisCy - irisR * 0.28f, irisR * 0.24f, paint)

        // Blink eyelid
        if (blinkProgress > 0.05f) {
            val lidBottom = (cy - ry) + (ry * 2f) * blinkProgress
            paint.color = 0xFFE8DFD8.toInt()
            canvas.drawRect(cx - rx - 2f, cy - ry - 2f, cx + rx + 2f, lidBottom, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.2f
            paint.color = 0xFF1C131D.toInt()
            canvas.drawLine(cx - rx, lidBottom, cx + rx, lidBottom, paint)
            paint.style = Paint.Style.FILL
        }

        canvas.restore()
    }

    private fun drawSingleRealisticEye(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        isLeftEye: Boolean,
        isCrimson: Boolean
    ) {
        val eyeRect = RectF(cx - rx, cy - ry, cx + rx, cy + ry)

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

        canvas.save()
        val clipPath = Path().apply { addOval(eyeRect, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        val irisCx = cx + currentLookX * (rx * 0.36f)
        val irisCy = cy + currentLookY * (ry * 0.28f)
        val irisR = (ry * 0.88f).coerceAtLeast(rx * 0.38f)

        paint.shader = RadialGradient(
            irisCx, irisCy,
            irisR,
            intArrayOf(0xFF2B120C.toInt(), 0xFF5C2C1D.toInt(), 0xFF3A1810.toInt()),
            floatArrayOf(0f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(irisCx, irisCy, irisR, paint)
        paint.shader = null

        paint.color = 0xFF140705.toInt()
        canvas.drawCircle(irisCx, irisCy, irisR * 0.48f, paint)

        paint.color = Color.WHITE
        canvas.drawCircle(irisCx - irisR * 0.32f, irisCy - irisR * 0.30f, irisR * 0.24f, paint)
        paint.color = Color.argb(200, 255, 255, 255)
        canvas.drawCircle(irisCx + irisR * 0.28f, irisCy + irisR * 0.26f, irisR * 0.11f, paint)

        val baseLidRatio = when (emotion) {
            FacialEmotion.BROKE_PANIC -> 0.05f
            FacialEmotion.HUNGRY_DROOL, FacialEmotion.WARM_CARE -> 0.14f
            FacialEmotion.BATTLE_FIERCE -> 0.34f
            FacialEmotion.LOVE_STRUCK -> 0.22f
            else -> 0.28f
        }
        val effectiveLid = (baseLidRatio + blinkProgress * (1f - baseLidRatio)).coerceIn(0f, 1f)
        if (effectiveLid > 0.01f) {
            val lidBottom = (cy - ry) + (ry * 2f) * effectiveLid
            paint.color = if (isLeftEye) 0xFFFCC7A4.toInt() else 0xFFDBAC8E.toInt()
            canvas.drawRect(cx - rx - 2f, cy - ry - 2f, cx + rx + 2f, lidBottom, paint)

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

        val (yShift, innerLift, outerLift) = when (emotion) {
            FacialEmotion.BROKE_PANIC -> Triple(-h * 0.018f, -h * 0.014f, h * 0.008f)
            FacialEmotion.BATTLE_FIERCE -> Triple(h * 0.008f, h * 0.015f, -h * 0.012f)
            FacialEmotion.SMUG_GRIN -> Triple(-h * 0.008f, -h * 0.004f, -h * 0.012f)
            FacialEmotion.LOVE_STRUCK, FacialEmotion.WARM_CARE -> Triple(-h * 0.010f, -h * 0.012f, h * 0.005f)
            FacialEmotion.HUNGRY_DROOL -> Triple(-h * 0.012f, -h * 0.008f, -h * 0.008f)
            else -> Triple(0f, 0f, 0f)
        }

        val browBaseY = eyeCy - h * 0.056f + yShift
        val browThick = h * 0.022f

        val leftBrow = Path().apply {
            moveTo(leftEyeCx - w * 0.115f, browBaseY - browThick * 0.55f + outerLift)
            lineTo(leftEyeCx + w * 0.105f, browBaseY + browThick * 0.25f + innerLift)
            lineTo(leftEyeCx + w * 0.095f, browBaseY + browThick * 0.95f + innerLift)
            lineTo(leftEyeCx - w * 0.125f, browBaseY + browThick * 0.25f + outerLift)
            close()
        }
        canvas.drawPath(leftBrow, paint)

        val rightBrow = Path().apply {
            moveTo(rightEyeCx + w * 0.115f, browBaseY - browThick * 0.55f + outerLift)
            lineTo(rightEyeCx - w * 0.105f, browBaseY + browThick * 0.25f + innerLift)
            lineTo(rightEyeCx - w * 0.095f, browBaseY + browThick * 0.95f + innerLift)
            lineTo(rightEyeCx + w * 0.125f, browBaseY + browThick * 0.25f + outerLift)
            close()
        }
        canvas.drawPath(rightBrow, paint)
    }

    private fun drawAnimatedMouth(
        canvas: Canvas,
        mouthCx: Float,
        mouthCy: Float,
        mouthW: Float,
        h: Float,
        strokeColor: Int
    ) {
        if (isSpeaking && mouthOpenAmount > 0.15f) {
            val openH = h * (0.011f + mouthOpenAmount * 0.022f)
            val openW = mouthW * (0.75f + mouthOpenAmount * 0.35f)
            val mouthRect = RectF(mouthCx - openW * 0.5f, mouthCy - openH * 0.35f, mouthCx + openW * 0.5f, mouthCy + openH)

            paint.style = Paint.Style.FILL
            paint.color = 0xFF4A151B.toInt()
            canvas.drawRoundRect(mouthRect, openH * 0.5f, openH * 0.5f, paint)

            paint.color = 0xFFE06D78.toInt()
            canvas.drawOval(
                RectF(mouthCx - openW * 0.32f, mouthCy + openH * 0.35f, mouthCx + openW * 0.32f, mouthCy + openH * 0.92f),
                paint
            )

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = 0xFF2B0D10.toInt()
            canvas.drawRoundRect(mouthRect, openH * 0.5f, openH * 0.5f, paint)
            paint.style = Paint.Style.FILL
            return
        }

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 2.6f
        paint.color = strokeColor

        val path = Path()
        when (emotion) {
            FacialEmotion.SMUG_GRIN -> {
                path.moveTo(mouthCx - mouthW * 0.45f, mouthCy + h * 0.004f)
                path.quadTo(mouthCx + mouthW * 0.1f, mouthCy + h * 0.012f, mouthCx + mouthW * 0.55f, mouthCy - h * 0.012f)
            }
            FacialEmotion.LOVE_STRUCK, FacialEmotion.HUNGRY_DROOL, FacialEmotion.WARM_CARE -> {
                path.moveTo(mouthCx - mouthW * 0.45f, mouthCy - h * 0.004f)
                path.quadTo(mouthCx, mouthCy + h * 0.016f, mouthCx + mouthW * 0.45f, mouthCy - h * 0.004f)
            }
            FacialEmotion.BROKE_PANIC -> {
                path.moveTo(mouthCx - mouthW * 0.45f, mouthCy + h * 0.004f)
                path.cubicTo(
                    mouthCx - mouthW * 0.15f, mouthCy - h * 0.010f,
                    mouthCx + mouthW * 0.15f, mouthCy + h * 0.014f,
                    mouthCx + mouthW * 0.45f, mouthCy - h * 0.002f
                )
            }
            else -> {
                path.moveTo(mouthCx - mouthW * 0.42f, mouthCy + h * 0.005f)
                path.quadTo(mouthCx, mouthCy - h * 0.005f, mouthCx + mouthW * 0.42f, mouthCy + h * 0.005f)
            }
        }
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
    }
}
