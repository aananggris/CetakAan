package com.aan.cetakaan

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class PhotoItemView(
    context: Context,
    val originalBitmap: Bitmap,
    var widthMm: Float,
    var heightMm: Float
) : View(context) {

    var bgColor: Int? = null
    var brightness: Float = 0f
    var contrast: Float = 1f
    var saturation: Float = 1f

    private var baseBitmap: Bitmap = originalBitmap
    private var displayBitmap: Bitmap = originalBitmap
    private var isSelectedItem: Boolean = false
    private var onSelectListener: ((PhotoItemView) -> Unit)? = null

    private var dX = 0f
    private var dY = 0f

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D4AF37")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }

    fun setOnSelectListener(listener: (PhotoItemView) -> Unit) {
        onSelectListener = listener
    }

    fun setSelectedState(selected: Boolean) {
        isSelectedItem = selected
        invalidate()
    }

    fun setProcessedBaseBitmap(bmp: Bitmap) {
        baseBitmap = bmp
    }

    fun resetBackground() {
        bgColor = null
        baseBitmap = originalBitmap
    }

    fun getCurrentBitmap(): Bitmap? = displayBitmap

    fun applyFilters() {
        val out = Bitmap.createBitmap(baseBitmap.width, baseBitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val cm = ColorMatrix()
        cm.setSaturation(saturation)

        val scale = contrast
        val translate = (-0.5f * scale + 0.5f) * 255f + brightness
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(bcMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(baseBitmap, 0f, 0f, paint)
        displayBitmap = out
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(displayBitmap, null, rect, bitmapPaint)
        if (isSelectedItem) {
            canvas.drawRect(3f, 3f, width - 3f, height - 3f, selectionPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                onSelectListener?.invoke(this)
                bringToFront()
                dX = x - event.rawX
                dY = y - event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val parentView = parent as? View
                var newX = event.rawX + dX
                var newY = event.rawY + dY
                if (parentView != null) {
                    newX = newX.coerceIn(0f, (parentView.width - width).coerceAtLeast(0).toFloat())
                    newY = newY.coerceIn(0f, (parentView.height - height).coerceAtLeast(0).toFloat())
                }
                x = newX
                y = newY
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
