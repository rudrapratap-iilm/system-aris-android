package com.thesystem.aris

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class ArisCoreView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var coreState = "IDLE"
    private var speaking = false
    private var animationTime = 0f

    fun setCoreState(state: String) {
        coreState = state
        invalidate()
    }

    fun setSpeaking(active: Boolean) {
        speaking = active
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) * 0.24f

        animationTime += 0.06f

        val pulse = 1f + sin(animationTime.toDouble()).toFloat() * 0.07f
        val currentRadius = radius * pulse

        val color = when {
            speaking -> Color.MAGENTA
            coreState == "LISTENING" -> Color.GREEN
            coreState == "THINKING" -> Color.YELLOW
            else -> Color.rgb(57, 223, 255)
        }

        // Outer glow
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.color = color
        paint.alpha = 65

        canvas.drawCircle(cx, cy, currentRadius * 1.55f, paint)

        // Main rings
        paint.alpha = 180
        paint.strokeWidth = 3f
        canvas.drawCircle(cx, cy, currentRadius * 1.25f, paint)

        paint.strokeWidth = 2f
        canvas.drawCircle(cx, cy, currentRadius * 1.05f, paint)

        // Rotating orbital arcs
        paint.strokeWidth = 5f
        paint.style = Paint.Style.STROKE

        val bounds = RectF(
            cx - currentRadius * 1.4f,
            cy - currentRadius * 1.4f,
            cx + currentRadius * 1.4f,
            cy + currentRadius * 1.4f
        )

        canvas.save()
        canvas.rotate(animationTime * 35f, cx, cy)
        canvas.drawArc(bounds, 20f, 100f, false, paint)
        canvas.drawArc(bounds, 200f, 100f, false, paint)
        canvas.restore()

        // Central energy core
        paint.style = Paint.Style.FILL
        paint.alpha = 220
        canvas.drawCircle(cx, cy, currentRadius * 0.72f, paint)

        paint.color = Color.WHITE
        paint.alpha = 230
        canvas.drawCircle(cx, cy, currentRadius * 0.28f, paint)

        // Orbiting particles
        paint.color = color
        paint.alpha = 255

        for (i in 0 until 4) {
            val angle = animationTime + i * Math.PI / 2
            val x = cx + cos(angle).toFloat() * currentRadius * 1.55f
            val y = cy + sin(angle).toFloat() * currentRadius * 1.55f

            canvas.drawCircle(x, y, 5f, paint)
        }

        // Status label
        paint.color = Color.WHITE
        paint.alpha = 230
        paint.textSize = 13f
        paint.textAlign = Paint.Align.CENTER

        val label = when {
            speaking -> "A.R.I.S. SPEAKING"
            coreState == "LISTENING" -> "LISTENING"
            coreState == "THINKING" -> "PROCESSING"
            else -> "A.R.I.S. ONLINE"
        }

        canvas.drawText(
            label,
            cx,
            cy + currentRadius * 1.9f,
            paint
        )

        postInvalidateDelayed(40)
    }
}