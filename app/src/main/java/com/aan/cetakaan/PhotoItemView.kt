package com.aan.cetakaan

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class PhotoItemView(
    context: Context,
    val rawBitmap: Bitmap,
    val widthCm: Float,
    val heightCm: Float,
    var brightness: Float = 0f,
    var contrast: Float = 1f,
    var saturation: Float = 1f,
    var showCutGuide: Boolean = true,
    var activeBitmap: Bitmap = rawBitmap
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

    private val cutGuidePaint = Paint().apply {
        color = Color.parseColor("#888888")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }

    private val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    var onSelected: ((PhotoItemView) -> Unit)? = null

    init {
        applyColorAdjustments(brightness, contrast, saturation)
    }

    fun setEditedBitmap(newBmp: Bitmap) {
        activeBitmap = newBmp
        invalidate()
    }

    fun resetOriginalBitmap() {
        activeBitmap = rawBitmap
        invalidate()
    }

    fun buildColorMatrix(): ColorMatrix {
        // 1. Matriks Saturasi
        val satMatrix = ColorMatrix().apply {
            setSaturation(saturation)
        }
        // 2. Matriks Kontras & Kecerahan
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
        satMatrix.postConcat(bcMatrix)
        return satMatrix
    }

    fun applyColorAdjustments(b: Float, c: Float, s: Float) {
        brightness = b
        contrast = c
        saturation = s
        photoPaint.colorFilter = ColorMatrixColorFilter(buildColorMatrix())
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val destRect = Rect(0, 0, width, height)
        canvas.drawBitmap(activeBitmap, null, destRect, photoPaint)

        if (showCutGuide) {
            canvas.drawRect(0.5f, 0.5f, width - 0.5f, height - 0.5f, cutGuidePaint)
        }
        if (isSelectedPhoto) {
            canvas.drawRect(2.5f, 2.5f, width - 2.5f, height - 2.5f, borderPaint)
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
