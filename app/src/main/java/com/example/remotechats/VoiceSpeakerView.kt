package com.example.remotechats

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(63, 81, 181)
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(63, 81, 181)
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND
    }

    private var phase = 0f
    private var playing = false

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 650L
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
        val bob = if (playing) 1.6f * density * sin(angle) else 0f
        val centerY = height / 2f + bob

        val speakerWidth = 9f * density
        val speakerHeight = 11f * density
        val left = width / 2f - speakerWidth
        val top = centerY - speakerHeight / 2f
        val hornRight = left + speakerWidth * 1.9f

        canvas.drawRoundRect(
            left,
            top,
            left + speakerWidth,
            top + speakerHeight,
            2f * density,
            2f * density,
            fillPaint
        )

        val horn = Path().apply {
            moveTo(left + speakerWidth, top + 1.6f * density)
            lineTo(hornRight, centerY - 4.5f * density)
            lineTo(hornRight, centerY + 4.5f * density)
            lineTo(left + speakerWidth, top + speakerHeight - 1.6f * density)
            close()
        }
        canvas.drawPath(horn, fillPaint)

        val waveCenterX = hornRight + 3.2f * density
        val radius1 = (4.5f + if (playing) 2.8f * sin(angle) else 0.6f) * density
        val radius2 = (8f + if (playing) 3.2f * sin(angle + 1.3f) else 0.8f) * density
        drawWave(canvas, waveCenterX, centerY, radius1)
        drawWave(canvas, waveCenterX, centerY, radius2)
    }

    private fun drawWave(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        canvas.drawArc(
            RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius),
            -45f,
            90f,
            false,
            strokePaint
        )
    }
}
