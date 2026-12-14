package com.nhom14.moneymate.ui.custom

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * Custom native Donut Chart view for Money Mate Statistics (Pie/Donut view).
 */
class DonutChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class Slice(val label: String, val value: Double, val colorInt: Int)

    private var slices: List<Slice> = emptyList()
    private var centerTitle: String = "TỔNG CHI TIÊU"
    private var centerValue: String = "0 đ"

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val emptyTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#E2F1F1")
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    fun setData(items: List<Slice>, title: String, formattedTotal: String) {
        slices = items.filter { it.value > 0.0 }
        centerTitle = title
        centerValue = formattedTotal
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 0f) return

        val strokeW = size * 0.16f
        arcPaint.strokeWidth = strokeW
        emptyTrackPaint.strokeWidth = strokeW

        val padding = strokeW / 2f + size * 0.04f
        val left = (width - size) / 2f + padding
        val top = (height - size) / 2f + padding
        val rect = RectF(left, top, left + size - padding * 2f, top + size - padding * 2f)

        val total = slices.sumOf { it.value }
        if (total <= 0.0) {
            canvas.drawArc(rect, 0f, 360f, false, emptyTrackPaint)
        } else {
            var startAngle = -90f
            val gap = if (slices.size > 1) 2f else 0f
            for (slice in slices) {
                val sweep = ((slice.value / total) * 360.0).toFloat()
                arcPaint.color = slice.colorInt
                canvas.drawArc(rect, startAngle, (sweep - gap).coerceAtLeast(1f), false, arcPaint)
                startAngle += sweep
            }
        }

        val cx = width / 2f
        val cy = height / 2f
        titlePaint.textSize = size * 0.062f
        valuePaint.textSize = size * 0.095f
        canvas.drawText(centerTitle, cx, cy - size * 0.03f, titlePaint)
        canvas.drawText(centerValue, cx, cy + size * 0.08f, valuePaint)
    }
}
