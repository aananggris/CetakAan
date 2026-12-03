package com.aan.cetakaan

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class PhotoItemView(
    context: Context,
    val originalBitmap: Bitmap,
    val widthCm: Float,
    val heightCm: Float,
    var brightness: Float = 0f
) : View(context) {

    var isSelectedPhoto: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val borderPaint = Paint().apply {
        color = Color.parseColor("#0D6EFD")
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    private val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    var onSelected: ((PhotoItemView) -> Unit)? = null

    init {
        updateBrightness(brightness)
    }

    fun updateBrightness(value: Float) {
        brightness = value
        val cm = ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, brightness,
                0f, 1f, 0f, 0f, brightness,
                0f, 0f, 1f, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )
        photoPaint.colorFilter = ColorMatrixColorFilter(cm)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val destRect = Rect(0, 0, width, height)
        canvas.drawBitmap(originalBitmap, null, destRect, photoPaint)
        if (isSelectedPhoto) {
            canvas.drawRect(2f, 2f, width - 2f, height - 2f, borderPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val parentView = parent as? View ?: return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                onSelected?.invoke(this)
                lastTouchX = event.rawX
                lastTouchY = event.rawY
                bringToFront()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastTouchX
                val dy = event.rawY - lastTouchY
                val newX = (x + dx).coerceIn(0f, (parentView.width - width).toFloat().coerceAtLeast(0f))
                val newY = (y + dy).coerceIn(0f, (parentView.height - height).toFloat().coerceAtLeast(0f))
                x = newX
                y = newY
                lastTouchX = event.rawX
                lastTouchY = event.rawY
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
