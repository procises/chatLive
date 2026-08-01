package com.example.remotechats

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

class VoiceLevelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val barCount = 7
    private val barWidth = 6f * density
    private val barSpacing = 9f * density
    private val minBarHeight = 14f * density
    private val maxBarHeight = 76f * density
    private val cornerRadius = 4f * density

    private val shape = floatArrayOf(0.45f, 0.85f, 0.6f, 1f, 0.6f, 0.85f, 0.45f)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private var currentLevel = 0f
    private var targetLevel = 0f

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 120L
        addUpdateListener {
            currentLevel = it.animatedValue as Float
            invalidate()
        }
    }

    fun setLevel(level: Float) {
        targetLevel = level.coerceIn(0f, 1f)
        animator.cancel()
        animator.setFloatValues(currentLevel, targetLevel)
        animator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val totalWidth = barCount * barWidth + (barCount - 1) * barSpacing
        var left = (width - totalWidth) / 2f
        val centerY = height / 2f
        for (i in 0 until barCount) {
            val wave = 0.5f + 0.5f * abs(sin(i * 1.1).toFloat())
            val barHeight = minBarHeight +
                (maxBarHeight - minBarHeight) * currentLevel * shape[i] * wave
            val top = centerY - barHeight / 2f
            canvas.drawRoundRect(
                left,
                top,
                left + barWidth,
                top + barHeight,
                cornerRadius,
                cornerRadius,
                paint
            )
            left += barWidth + barSpacing
        }
    }
}
