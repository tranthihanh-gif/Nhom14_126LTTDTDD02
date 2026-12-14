package com.nhom14.moneymate.ui.custom

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.nhom14.moneymate.data.entity.FlowerType
import com.nhom14.moneymate.data.entity.GrowthStage
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom native Canvas view rendering TREE SAVES potted flowers across all 5 flower species
 * (Tulip, Sunflower, Rose, Daisy, Lavender) and all 6 growth stages (0..5: Seed -> Full Bloom).
 */
class FlowerPotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var flowerType: FlowerType = FlowerType.TULIP
        set(value) {
            field = value
            invalidate()
        }

    var growthStage: GrowthStage = GrowthStage.FULL_BLOOM
        set(value) {
            field = value
            invalidate()
        }

    fun setGoalProgress(flowerKey: String, percent: Double) {
        flowerType = FlowerType.fromKey(flowerKey)
        growthStage = GrowthStage.fromProgress(percent)
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width, height).toFloat()
        if (s <= 0f) return
        val ox = (width - s) / 2f
        val oy = (height - s) / 2f
        canvas.save()
        canvas.translate(ox, oy)
        strokePaint.strokeWidth = (s * 0.028f).coerceAtLeast(1.8f)

        val potColor = when (flowerType) {
            FlowerType.TULIP -> Color.parseColor("#D8C7F3")
            FlowerType.SUNFLOWER -> Color.parseColor("#FDE2B8")
            FlowerType.ROSE -> Color.parseColor("#FAD4E0")
            FlowerType.DAISY -> Color.parseColor("#C7EEFF")
            FlowerType.LAVENDER -> Color.parseColor("#E3D5FA")
        }
        val potRimColor = when (flowerType) {
            FlowerType.TULIP -> Color.parseColor("#C5AEEB")
            FlowerType.SUNFLOWER -> Color.parseColor("#F7CE8F")
            FlowerType.ROSE -> Color.parseColor("#F4B6CA")
            FlowerType.DAISY -> Color.parseColor("#A3E0FC")
            FlowerType.LAVENDER -> Color.parseColor("#CEB8F5")
        }

        // Draw plant above soil based on growth stage (0..5)
        when (growthStage) {
            GrowthStage.SEED -> drawSeed(canvas, s)
            GrowthStage.SPROUT -> drawSprout(canvas, s)
            GrowthStage.YOUNG_PLANT -> drawYoungPlant(canvas, s)
            GrowthStage.BUDDING -> drawBudding(canvas, s)
            GrowthStage.ALMOST_BLOOM -> drawAlmostBloom(canvas, s)
            GrowthStage.FULL_BLOOM -> drawFullBloom(canvas, s)
        }

        // Soil mound inside pot rim
        fillPaint.color = Color.parseColor("#8D6E63")
        canvas.drawOval(RectF(s * 0.30f, s * 0.63f, s * 0.70f, s * 0.71f), fillPaint)

        // Pot body (trapezoid)
        val potBody = Path().apply {
            moveTo(s * 0.31f, s * 0.70f)
            lineTo(s * 0.69f, s * 0.70f)
            lineTo(s * 0.63f, s * 0.91f)
            lineTo(s * 0.37f, s * 0.91f)
            close()
        }
        fillPaint.color = potColor
        canvas.drawPath(potBody, fillPaint)
        canvas.drawPath(potBody, strokePaint)

        // Pot rim
        val rimRect = RectF(s * 0.26f, s * 0.65f, s * 0.74f, s * 0.73f)
        fillPaint.color = potRimColor
        canvas.drawRoundRect(rimRect, s * 0.03f, s * 0.03f, fillPaint)
        canvas.drawRoundRect(rimRect, s * 0.03f, s * 0.03f, strokePaint)

        canvas.restore()
    }

    private fun drawSeed(canvas: Canvas, s: Float) {
        // Cute brown seed resting in soil with tiny sprout glint
        fillPaint.color = Color.parseColor("#A16207")
        val seedRect = RectF(s * 0.44f, s * 0.56f, s * 0.56f, s * 0.66f)
        canvas.drawOval(seedRect, fillPaint)
        canvas.drawOval(seedRect, strokePaint)
        // Small water drop shimmer above
        fillPaint.color = Color.parseColor("#38BDF8")
        val drop = Path().apply {
            moveTo(s * 0.58f, s * 0.44f)
            quadTo(s * 0.63f, s * 0.51f, s * 0.58f, s * 0.53f)
            quadTo(s * 0.53f, s * 0.51f, s * 0.58f, s * 0.44f)
        }
        canvas.drawPath(drop, fillPaint)
    }

    private fun drawSprout(canvas: Canvas, s: Float) {
        drawStem(canvas, s, s * 0.50f, s * 0.66f, s * 0.50f, s * 0.50f)
        drawLeaf(canvas, s * 0.50f, s * 0.52f, -s * 0.13f, -s * 0.08f, "#4ADE80")
        drawLeaf(canvas, s * 0.50f, s * 0.52f, s * 0.13f, -s * 0.08f, "#22C55E")
    }

    private fun drawYoungPlant(canvas: Canvas, s: Float) {
        drawStem(canvas, s, s * 0.50f, s * 0.66f, s * 0.50f, s * 0.36f)
        drawLeaf(canvas, s * 0.50f, s * 0.56f, -s * 0.17f, -s * 0.08f, "#22C55E")
        drawLeaf(canvas, s * 0.50f, s * 0.54f, s * 0.17f, -s * 0.09f, "#16A34A")
        drawLeaf(canvas, s * 0.50f, s * 0.42f, -s * 0.14f, -s * 0.09f, "#4ADE80")
        drawLeaf(canvas, s * 0.50f, s * 0.40f, s * 0.14f, -s * 0.08f, "#4ADE80")
    }

    private fun drawBudding(canvas: Canvas, s: Float) {
        drawStem(canvas, s, s * 0.50f, s * 0.66f, s * 0.50f, s * 0.34f)
        drawLeaf(canvas, s * 0.50f, s * 0.56f, -s * 0.18f, -s * 0.08f, "#22C55E")
        drawLeaf(canvas, s * 0.50f, s * 0.52f, s * 0.18f, -s * 0.09f, "#16A34A")
        // Closed colored bud
        fillPaint.color = Color.parseColor(flowerType.primaryColorHex)
        val bud = Path().apply {
            moveTo(s * 0.50f, s * 0.21f)
            quadTo(s * 0.60f, s * 0.30f, s * 0.50f, s * 0.37f)
            quadTo(s * 0.40f, s * 0.30f, s * 0.50f, s * 0.21f)
            close()
        }
        canvas.drawPath(bud, fillPaint)
        canvas.drawPath(bud, strokePaint)
        // Green sepal hugging base
        drawLeaf(canvas, s * 0.50f, s * 0.37f, -s * 0.07f, -s * 0.05f, "#16A34A")
        drawLeaf(canvas, s * 0.50f, s * 0.37f, s * 0.07f, -s * 0.05f, "#16A34A")
    }

    private fun drawAlmostBloom(canvas: Canvas, s: Float) {
        drawStem(canvas, s, s * 0.50f, s * 0.66f, s * 0.50f, s * 0.34f)
        drawLeaf(canvas, s * 0.50f, s * 0.56f, -s * 0.19f, -s * 0.08f, "#22C55E")
        drawLeaf(canvas, s * 0.50f, s * 0.52f, s * 0.19f, -s * 0.09f, "#16A34A")
        // Half-opened 3-petal bloom
        fillPaint.color = Color.parseColor(flowerType.primaryColorHex)
        val leftPetal = RectF(s * 0.36f, s * 0.18f, s * 0.52f, s * 0.37f)
        val rightPetal = RectF(s * 0.48f, s * 0.18f, s * 0.64f, s * 0.37f)
        val centerPetal = RectF(s * 0.42f, s * 0.15f, s * 0.58f, s * 0.36f)
        canvas.drawOval(leftPetal, fillPaint)
        canvas.drawOval(leftPetal, strokePaint)
        canvas.drawOval(rightPetal, fillPaint)
        canvas.drawOval(rightPetal, strokePaint)
        fillPaint.color = lightenColor(Color.parseColor(flowerType.primaryColorHex))
        canvas.drawOval(centerPetal, fillPaint)
        canvas.drawOval(centerPetal, strokePaint)
    }

    private fun drawFullBloom(canvas: Canvas, s: Float) {
        drawStem(canvas, s, s * 0.50f, s * 0.66f, s * 0.50f, s * 0.34f)
        drawLeaf(canvas, s * 0.50f, s * 0.57f, -s * 0.20f, -s * 0.08f, "#22C55E")
        drawLeaf(canvas, s * 0.50f, s * 0.52f, s * 0.20f, -s * 0.09f, "#16A34A")

        val cx = s * 0.50f
        val cy = s * 0.27f

        when (flowerType) {
            FlowerType.TULIP -> {
                fillPaint.color = Color.parseColor("#FF6B9D")
                val cup = Path().apply {
                    moveTo(cx - s * 0.15f, cy - s * 0.12f)
                    lineTo(cx - s * 0.06f, cy - s * 0.03f)
                    lineTo(cx, cy - s * 0.14f)
                    lineTo(cx + s * 0.06f, cy - s * 0.03f)
                    lineTo(cx + s * 0.15f, cy - s * 0.12f)
                    quadTo(cx + s * 0.18f, cy + s * 0.11f, cx, cy + s * 0.11f)
                    quadTo(cx - s * 0.18f, cy + s * 0.11f, cx - s * 0.15f, cy - s * 0.12f)
                    close()
                }
                canvas.drawPath(cup, fillPaint)
                canvas.drawPath(cup, strokePaint)
            }

            FlowerType.SUNFLOWER -> {
                fillPaint.color = Color.parseColor("#FBBF24")
                for (i in 0 until 10) {
                    val angle = Math.toRadians(i * 36.0)
                    val px = cx + (cos(angle) * s * 0.12f).toFloat()
                    val py = cy + (sin(angle) * s * 0.12f).toFloat()
                    canvas.drawCircle(px, py, s * 0.055f, fillPaint)
                    canvas.drawCircle(px, py, s * 0.055f, strokePaint)
                }
                fillPaint.color = Color.parseColor("#78350F")
                canvas.drawCircle(cx, cy, s * 0.085f, fillPaint)
                canvas.drawCircle(cx, cy, s * 0.085f, strokePaint)
            }

            FlowerType.ROSE -> {
                fillPaint.color = Color.parseColor("#F43F5E")
                canvas.drawCircle(cx, cy, s * 0.145f, fillPaint)
                canvas.drawCircle(cx, cy, s * 0.145f, strokePaint)
                fillPaint.color = Color.parseColor("#FB7185")
                canvas.drawCircle(cx, cy, s * 0.095f, fillPaint)
                canvas.drawCircle(cx, cy, s * 0.095f, strokePaint)
                fillPaint.color = Color.parseColor("#FDA4AF")
                canvas.drawCircle(cx, cy, s * 0.048f, fillPaint)
                canvas.drawCircle(cx, cy, s * 0.048f, strokePaint)
            }

            FlowerType.DAISY -> {
                fillPaint.color = Color.parseColor("#E0F2FE")
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val px = cx + (cos(angle) * s * 0.115f).toFloat()
                    val py = cy + (sin(angle) * s * 0.115f).toFloat()
                    canvas.drawCircle(px, py, s * 0.055f, fillPaint)
                    canvas.drawCircle(px, py, s * 0.055f, strokePaint)
                }
                fillPaint.color = Color.parseColor("#FACC15")
                canvas.drawCircle(cx, cy, s * 0.068f, fillPaint)
                canvas.drawCircle(cx, cy, s * 0.068f, strokePaint)
            }

            FlowerType.LAVENDER -> {
                fillPaint.color = Color.parseColor("#A78BFA")
                val offsets = listOf(
                    Pair(0f, -0.14f), Pair(-0.06f, -0.08f), Pair(0.06f, -0.08f),
                    Pair(-0.07f, 0.00f), Pair(0.07f, 0.00f), Pair(0f, -0.02f),
                    Pair(-0.05f, 0.07f), Pair(0.05f, 0.07f)
                )
                for ((dx, dy) in offsets) {
                    val px = cx + s * dx
                    val py = cy + s * dy
                    canvas.drawCircle(px, py, s * 0.05f, fillPaint)
                    canvas.drawCircle(px, py, s * 0.05f, strokePaint)
                }
            }
        }

        // Celebratory sparkles on full bloom
        fillPaint.color = Color.parseColor("#F59E0B")
        canvas.drawCircle(s * 0.22f, s * 0.20f, s * 0.025f, fillPaint)
        canvas.drawCircle(s * 0.78f, s * 0.24f, s * 0.022f, fillPaint)
        fillPaint.color = Color.parseColor("#009B95")
        canvas.drawCircle(s * 0.76f, s * 0.14f, s * 0.018f, fillPaint)
    }

    private fun drawStem(canvas: Canvas, s: Float, x1: Float, y1: Float, x2: Float, y2: Float) {
        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16A34A")
            style = Paint.Style.STROKE
            strokeWidth = (s * 0.048f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(x1, y1, x2, y2, stemPaint)
    }

    private fun drawLeaf(canvas: Canvas, startX: Float, startY: Float, dx: Float, dy: Float, colorHex: String) {
        val path = Path().apply {
            moveTo(startX, startY)
            quadTo(startX + dx * 0.55f, startY + dy * 1.4f, startX + dx, startY + dy)
            quadTo(startX + dx * 0.45f, startY + dy * 0.1f, startX, startY)
            close()
        }
        fillPaint.color = Color.parseColor(colorHex)
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
    }

    private fun lightenColor(color: Int): Int {
        val r = (Color.red(color) + 35).coerceAtMost(255)
        val g = (Color.green(color) + 35).coerceAtMost(255)
        val b = (Color.blue(color) + 35).coerceAtMost(255)
        return Color.rgb(r, g, b)
    }
}
