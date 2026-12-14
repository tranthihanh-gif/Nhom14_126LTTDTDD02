package com.nhom14.moneymate.ui.custom

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import com.nhom14.moneymate.data.entity.PeriodStatRow
import kotlin.math.max

/**
 * Custom native Dual Line Chart for Statistics (Income vs Expense) and compact Home Sparkline.
 */
class LineChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var rows: List<PeriodStatRow> = emptyList()
    var compactMode: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E2EFEF")
        strokeWidth = 2f
    }
    private val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#16A34A")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EF4444")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }

    fun setRows(data: List<PeriodStatRow>) {
        rows = data
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val padLeft = if (compactMode) 12f else 28f
        val padRight = if (compactMode) 12f else 28f
        val padTop = if (compactMode) 12f else 24f
        val padBottom = if (compactMode) 12f else 48f

        val chartW = (width - padLeft - padRight).coerceAtLeast(1f)
        val chartH = (height - padTop - padBottom).coerceAtLeast(1f)

        // Horizontal guide lines
        if (!compactMode) {
            for (i in 0..3) {
                val y = padTop + chartH * (i / 3f)
                canvas.drawLine(padLeft, y, padLeft + chartW, y, gridPaint)
            }
        } else {
            canvas.drawLine(padLeft, padTop + chartH, padLeft + chartW, padTop + chartH, gridPaint)
        }

        if (rows.isEmpty()) {
            if (!compactMode) {
                canvas.drawText("Chưa có dữ liệu biểu đồ", width / 2f, height / 2f, labelPaint)
            }
            return
        }

        val maxVal = max(
            rows.maxOfOrNull { max(it.income, it.expense) } ?: 0.0,
            1.0
        )

        val stepX = if (rows.size == 1) 0f else chartW / (rows.size - 1)
        val incomePath = Path()
        val expensePath = Path()

        rows.forEachIndexed { idx, row ->
            val x = if (rows.size == 1) padLeft + chartW / 2f else padLeft + idx * stepX
            val yInc = padTop + chartH - ((row.income / maxVal) * chartH).toFloat()
            val yExp = padTop + chartH - ((row.expense / maxVal) * chartH).toFloat()

            if (idx == 0) {
                incomePath.moveTo(x, yInc)
                expensePath.moveTo(x, yExp)
            } else {
                incomePath.lineTo(x, yInc)
                expensePath.lineTo(x, yExp)
            }
        }

        if (!compactMode) {
            canvas.drawPath(incomePath, incomePaint)
        }
        canvas.drawPath(expensePath, expensePaint)

        // Draw points and X labels
        val labelStep = max(1, rows.size / 6)
        rows.forEachIndexed { idx, row ->
            val x = if (rows.size == 1) padLeft + chartW / 2f else padLeft + idx * stepX
            val yInc = padTop + chartH - ((row.income / maxVal) * chartH).toFloat()
            val yExp = padTop + chartH - ((row.expense / maxVal) * chartH).toFloat()

            if (!compactMode) {
                dotPaint.color = Color.parseColor("#16A34A")
                canvas.drawCircle(x, yInc, 7f, dotPaint)
                dotPaint.color = Color.parseColor("#EF4444")
                canvas.drawCircle(x, yExp, 7f, dotPaint)

                if (idx % labelStep == 0 || idx == rows.lastIndex) {
                    canvas.drawText(row.label, x, height - 10f, labelPaint)
                }
            }
        }
    }
}
