package com.nhom14.moneymate.ui.custom

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.nhom14.moneymate.data.entity.PetMood
import kotlin.math.min

/**
 * Custom native Canvas view rendering the adorable cyan cat mascot "Miu" from Reference Image 2,
 * dynamically adapting facial expression & accents to PetMood (NORMAL, HAPPY, WORRIED, ANGRY).
 */
class PetMascotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var mood: PetMood = PetMood.HAPPY
        set(value) {
            field = value
            invalidate()
        }

    private val fillCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#80FFFF")
        style = Paint.Style.FILL
    }
    private val fillBelly = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0FFFF")
        style = Paint.Style.FILL
    }
    private val strokeDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#083344")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#083344")
        style = Paint.Style.FILL
    }
    private val fillWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val fillPink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF9EB5")
        style = Paint.Style.FILL
    }
    private val fillSweat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.FILL
    }
    private val fillDanger = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EF4444")
        style = Paint.Style.FILL
    }
    private val fillSparkle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F59E0B")
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 0f) return

        val ox = (width - size) / 2f
        val oy = (height - size) / 2f
        canvas.save()
        canvas.translate(ox, oy)

        strokeDark.strokeWidth = (size * 0.032f).coerceAtLeast(2.2f)

        // Subtle mood tint on fur
        fillCyan.color = when (mood) {
            PetMood.HAPPY -> Color.parseColor("#75FFFF")
            PetMood.NORMAL -> Color.parseColor("#88FFFF")
            PetMood.WORRIED -> Color.parseColor("#9CF2F5")
            PetMood.ANGRY -> Color.parseColor("#A5F0F5")
        }

        // Tail curling on right
        val tailPath = Path().apply {
            moveTo(size * 0.72f, size * 0.78f)
            cubicTo(size * 0.90f, size * 0.78f, size * 0.92f, size * 0.60f, size * 0.82f, size * 0.58f)
        }
        val oldWidth = strokeDark.strokeWidth
        strokeDark.strokeWidth = size * 0.075f
        strokeDark.color = Color.parseColor("#083344")
        canvas.drawPath(tailPath, strokeDark)
        strokeDark.strokeWidth = size * 0.042f
        strokeDark.color = fillCyan.color
        canvas.drawPath(tailPath, strokeDark)
        strokeDark.strokeWidth = oldWidth
        strokeDark.color = Color.parseColor("#083344")

        // Body (chubby rounded rectangle)
        val bodyRect = RectF(size * 0.27f, size * 0.58f, size * 0.73f, size * 0.89f)
        canvas.drawRoundRect(bodyRect, size * 0.16f, size * 0.16f, fillCyan)
        canvas.drawRoundRect(bodyRect, size * 0.16f, size * 0.16f, strokeDark)

        // Belly patch
        val bellyRect = RectF(size * 0.37f, size * 0.67f, size * 0.63f, size * 0.85f)
        canvas.drawOval(bellyRect, fillBelly)

        // Little feet
        val leftPaw = RectF(size * 0.30f, size * 0.82f, size * 0.45f, size * 0.92f)
        val rightPaw = RectF(size * 0.55f, size * 0.82f, size * 0.70f, size * 0.92f)
        canvas.drawOval(leftPaw, fillCyan)
        canvas.drawOval(leftPaw, strokeDark)
        canvas.drawOval(rightPaw, fillCyan)
        canvas.drawOval(rightPaw, strokeDark)

        // Left & Right Ears
        val leftEar = Path().apply {
            moveTo(size * 0.22f, size * 0.34f)
            lineTo(size * 0.19f, size * 0.10f)
            lineTo(size * 0.40f, size * 0.22f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(size * 0.78f, size * 0.34f)
            lineTo(size * 0.81f, size * 0.10f)
            lineTo(size * 0.60f, size * 0.22f)
            close()
        }
        canvas.drawPath(leftEar, fillCyan)
        canvas.drawPath(leftEar, strokeDark)
        canvas.drawPath(rightEar, fillCyan)
        canvas.drawPath(rightEar, strokeDark)

        // Inner pink ears
        val leftInner = Path().apply {
            moveTo(size * 0.25f, size * 0.29f)
            lineTo(size * 0.23f, size * 0.16f)
            lineTo(size * 0.35f, size * 0.23f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(size * 0.75f, size * 0.29f)
            lineTo(size * 0.77f, size * 0.16f)
            lineTo(size * 0.65f, size * 0.23f)
            close()
        }
        canvas.drawPath(leftInner, fillPink)
        canvas.drawPath(rightInner, fillPink)

        // Head
        val headRect = RectF(size * 0.17f, size * 0.20f, size * 0.83f, size * 0.68f)
        canvas.drawRoundRect(headRect, size * 0.22f, size * 0.22f, fillCyan)
        canvas.drawRoundRect(headRect, size * 0.22f, size * 0.22f, strokeDark)

        // Forehead stripes
        canvas.drawLine(size * 0.50f, size * 0.21f, size * 0.50f, size * 0.28f, strokeDark)
        canvas.drawLine(size * 0.44f, size * 0.22f, size * 0.45f, size * 0.27f, strokeDark)
        canvas.drawLine(size * 0.56f, size * 0.22f, size * 0.55f, size * 0.27f, strokeDark)

        // Whiskers
        canvas.drawLine(size * 0.10f, size * 0.44f, size * 0.22f, size * 0.46f, strokeDark)
        canvas.drawLine(size * 0.11f, size * 0.52f, size * 0.22f, size * 0.51f, strokeDark)
        canvas.drawLine(size * 0.90f, size * 0.44f, size * 0.78f, size * 0.46f, strokeDark)
        canvas.drawLine(size * 0.89f, size * 0.52f, size * 0.78f, size * 0.51f, strokeDark)

        // Expression based on mood
        when (mood) {
            PetMood.HAPPY -> {
                // Rosy cheeks
                fillPink.alpha = 180
                canvas.drawOval(RectF(size * 0.23f, size * 0.47f, size * 0.34f, size * 0.53f), fillPink)
                canvas.drawOval(RectF(size * 0.66f, size * 0.47f, size * 0.77f, size * 0.53f), fillPink)
                fillPink.alpha = 255

                // Happy curved eyes (^ ^)
                val leftEye = Path().apply {
                    moveTo(size * 0.31f, size * 0.44f)
                    quadTo(size * 0.37f, size * 0.35f, size * 0.43f, size * 0.44f)
                }
                val rightEye = Path().apply {
                    moveTo(size * 0.57f, size * 0.44f)
                    quadTo(size * 0.63f, size * 0.35f, size * 0.69f, size * 0.44f)
                }
                canvas.drawPath(leftEye, strokeDark)
                canvas.drawPath(rightEye, strokeDark)

                // Cute 'w' smile
                drawCatSmile(canvas, size)

                // Golden sparkle
                drawSparkle(canvas, size * 0.88f, size * 0.20f, size * 0.06f)
            }

            PetMood.NORMAL -> {
                fillPink.alpha = 140
                canvas.drawOval(RectF(size * 0.24f, size * 0.48f, size * 0.34f, size * 0.53f), fillPink)
                canvas.drawOval(RectF(size * 0.66f, size * 0.48f, size * 0.76f, size * 0.53f), fillPink)
                fillPink.alpha = 255

                // Bright round eyes
                canvas.drawCircle(size * 0.37f, size * 0.42f, size * 0.048f, fillDark)
                canvas.drawCircle(size * 0.63f, size * 0.42f, size * 0.048f, fillDark)
                canvas.drawCircle(size * 0.355f, size * 0.405f, size * 0.018f, fillWhite)
                canvas.drawCircle(size * 0.615f, size * 0.405f, size * 0.018f, fillWhite)

                drawCatSmile(canvas, size)
            }

            PetMood.WORRIED -> {
                // Worried tilted eyebrows
                canvas.drawLine(size * 0.30f, size * 0.36f, size * 0.42f, size * 0.32f, strokeDark)
                canvas.drawLine(size * 0.70f, size * 0.36f, size * 0.58f, size * 0.32f, strokeDark)

                // Wide eyes
                canvas.drawCircle(size * 0.37f, size * 0.44f, size * 0.048f, fillDark)
                canvas.drawCircle(size * 0.63f, size * 0.44f, size * 0.048f, fillDark)
                canvas.drawCircle(size * 0.355f, size * 0.425f, size * 0.018f, fillWhite)
                canvas.drawCircle(size * 0.615f, size * 0.425f, size * 0.018f, fillWhite)

                // Wavy worried mouth
                val mouth = Path().apply {
                    moveTo(size * 0.43f, size * 0.55f)
                    quadTo(size * 0.47f, size * 0.51f, size * 0.50f, size * 0.55f)
                    quadTo(size * 0.53f, size * 0.59f, size * 0.57f, size * 0.55f)
                }
                canvas.drawPath(mouth, strokeDark)

                // Sweat drop
                val drop = Path().apply {
                    moveTo(size * 0.74f, size * 0.25f)
                    quadTo(size * 0.80f, size * 0.34f, size * 0.74f, size * 0.37f)
                    quadTo(size * 0.68f, size * 0.34f, size * 0.74f, size * 0.25f)
                }
                canvas.drawPath(drop, fillSweat)
            }

            PetMood.ANGRY -> {
                // Sharp furrowed eyebrows
                canvas.drawLine(size * 0.29f, size * 0.33f, size * 0.43f, size * 0.39f, strokeDark)
                canvas.drawLine(size * 0.71f, size * 0.33f, size * 0.57f, size * 0.39f, strokeDark)

                // Stern eyes
                canvas.drawCircle(size * 0.37f, size * 0.44f, size * 0.045f, fillDark)
                canvas.drawCircle(size * 0.63f, size * 0.44f, size * 0.045f, fillDark)
                canvas.drawCircle(size * 0.36f, size * 0.43f, size * 0.014f, fillWhite)
                canvas.drawCircle(size * 0.62f, size * 0.43f, size * 0.014f, fillWhite)

                // Sad/angry frown
                val frown = Path().apply {
                    moveTo(size * 0.42f, size * 0.57f)
                    quadTo(size * 0.50f, size * 0.50f, size * 0.58f, size * 0.57f)
                }
                canvas.drawPath(frown, strokeDark)

                // Red alert exclamation badge top-right
                canvas.drawCircle(size * 0.85f, size * 0.18f, size * 0.085f, fillDanger)
                val exclPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    strokeWidth = size * 0.028f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(size * 0.85f, size * 0.13f, size * 0.85f, size * 0.19f, exclPaint)
                canvas.drawCircle(size * 0.85f, size * 0.225f, size * 0.014f, fillWhite)
            }
        }

        // Cute tiny nose
        val nose = Path().apply {
            moveTo(size * 0.475f, size * 0.485f)
            lineTo(size * 0.525f, size * 0.485f)
            lineTo(size * 0.50f, size * 0.515f)
            close()
        }
        canvas.drawPath(nose, fillPink)

        canvas.restore()
    }

    private fun drawCatSmile(canvas: Canvas, size: Float) {
        val smile = Path().apply {
            moveTo(size * 0.43f, size * 0.53f)
            quadTo(size * 0.465f, size * 0.58f, size * 0.50f, size * 0.54f)
            quadTo(size * 0.535f, size * 0.58f, size * 0.57f, size * 0.53f)
        }
        canvas.drawPath(smile, strokeDark)
    }

    private fun drawSparkle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        canvas.drawPath(p, fillSparkle)
    }
}
