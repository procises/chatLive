package com.example.remotechats

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.sin

class VoiceSpeakerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(63, 81, 181)
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * density
        strokeCap = Paint.Cap.ROUND
    }

    private val arcOffsets = floatArrayOf(-12f, 0f, 12f)
    private val arcWidth = 6f * density
    private val minHeight = 9f * density
    private val maxHeight = 26f * density

    private var phase = 0f
    private var playing = false

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 700L
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setPlaying(value: Boolean) {
        if (playing == value) return
        playing = value
        if (value) {
            phase = 0f
            animator.start()
        } else {
            animator.cancel()
            phase = 0f
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val angle = phase * 2f * PI.toFloat()
        val centerX = width / 2f
        val centerY = height / 2f

        for (i in arcOffsets.indices) {
            val phaseOffset = i * 2f * PI.toFloat() / 3f
            val level = if (playing) {
                0.3f + 0.7f * (0.5f + 0.5f * sin(angle + phaseOffset))
            } else {
                0.3f + 0.2f * i
            }
            val arcHeight = minHeight + (maxHeight - minHeight) * level
            val arcCenterX = centerX + arcOffsets[i] * density
            val rect = RectF(
                arcCenterX - arcWidth / 2f,
                centerY - arcHeight / 2f,
                arcCenterX + arcWidth / 2f,
                centerY + arcHeight / 2f
            )
            canvas.drawArc(rect, -90f, 180f, false, strokePaint)
        }
    }
}
