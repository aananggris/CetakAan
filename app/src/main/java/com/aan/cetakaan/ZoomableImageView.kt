package com.aan.cetakaan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val matrixTransform = Matrix()
    private val matrixValues = FloatArray(9)

    private var currentScale = 1f
    private val minScale = 1f
    private val maxScale = 5f

    private var baseWidth = 0f
    private var baseHeight = 0f
    private var viewWidth = 0f
    private var viewHeight = 0f

    private val lastTouch = PointF()
    private var isDragging = false

    private val scaleDetector: ScaleGestureDetector
    private val gestureDetector: GestureDetector

    init {
        scaleType = ScaleType.MATRIX

        scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                var scaleFactor = detector.scaleFactor
                val targetScale = currentScale * scaleFactor

                if (targetScale > maxScale) {
                    scaleFactor = maxScale / currentScale
                } else if (targetScale < minScale) {
                    scaleFactor = minScale / currentScale
                }

                currentScale *= scaleFactor
                matrixTransform.postScale(scaleFactor, scaleFactor, detector.focusX, detector.focusY)
                fixBounds()
                imageMatrix = matrixTransform
                return true
            }
        })

        gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (currentScale > 1.05f) {
                    resetZoom()
                } else {
                    val targetScale = 2.5f
                    val scaleFactor = targetScale / currentScale
                    currentScale = targetScale
                    matrixTransform.postScale(scaleFactor, scaleFactor, e.x, e.y)
                    fixBounds()
                    imageMatrix = matrixTransform
                }
                return true
            }
        })
    }

    override fun setImageBitmap(bm: Bitmap?) {
        super.setImageBitmap(bm)
        // Pertahankan posisi zoom saat teks form diedit agar pratinjau tidak lompat-lompat
        if (currentScale <= 1.01f) {
            fitToCenter()
        }
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        if (currentScale <= 1.01f) {
            fitToCenter()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        viewWidth = w.toFloat()
        viewHeight = h.toFloat()
        fitToCenter()
    }

    fun resetZoom() {
        currentScale = 1f
        fitToCenter()
    }

    private fun fitToCenter() {
        val d = drawable ?: return
        val dWidth = d.intrinsicWidth.toFloat()
        val dHeight = d.intrinsicHeight.toFloat()
        if (dWidth <= 0f || dHeight <= 0f || viewWidth <= 0f || viewHeight <= 0f) return

        val scale = minOf(viewWidth / dWidth, viewHeight / dHeight)
        baseWidth = dWidth * scale
        baseHeight = dHeight * scale

        val offsetX = (viewWidth - baseWidth) / 2f
        val offsetY = (viewHeight - baseHeight) / 2f

        matrixTransform.reset()
        matrixTransform.postScale(scale, scale)
        matrixTransform.postTranslate(offsetX, offsetY)
        currentScale = 1f
        imageMatrix = matrixTransform
    }

    private fun fixBounds() {
        matrixTransform.getValues(matrixValues)
        var transX = matrixValues[Matrix.MTRANS_X]
        var transY = matrixValues[Matrix.MTRANS_Y]

        val scaledWidth = baseWidth * currentScale
        val scaledHeight = baseHeight * currentScale

        // Batas Horizontal
        if (scaledWidth <= viewWidth) {
            transX = (viewWidth - scaledWidth) / 2f
        } else {
            val minX = viewWidth - scaledWidth
            if (transX < minX) transX = minX
            if (transX > 0f) transX = 0f
        }

        // Batas Vertikal
        if (scaledHeight <= viewHeight) {
            transY = (viewHeight - scaledHeight) / 2f
        } else {
            val minY = viewHeight - scaledHeight
            if (transY < minY) transY = minY
            if (transY > 0f) transY = 0f
        }

        matrixValues[Matrix.MTRANS_X] = transX
        matrixValues[Matrix.MTRANS_Y] = transY
        matrixTransform.setValues(matrixValues)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        // Cegah ScrollView form mencuri sentuhan saat 2 jari atau saat sedang zoomed-in
        val shouldLockParent = event.pointerCount > 1 || currentScale > 1.02f
        parent?.requestDisallowInterceptTouchEvent(shouldLockParent)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouch.set(event.x, event.y)
                isDragging = true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                // Reset titik geser saat jari kedua menyentuh layar
                isDragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging && event.pointerCount == 1 && !scaleDetector.isInProgress && currentScale > 1.02f) {
                    val dx = event.x - lastTouch.x
                    val dy = event.y - lastTouch.y
                    matrixTransform.postTranslate(dx, dy)
                    fixBounds()
                    imageMatrix = matrixTransform
                    lastTouch.set(event.x, event.y)
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                // Ambil posisi jari yang tersisa agar tidak lompat saat 1 jari diangkat
                val remainingIndex = if (event.actionIndex == 0) 1 else 0
                if (remainingIndex < event.pointerCount) {
                    lastTouch.set(event.getX(remainingIndex), event.getY(remainingIndex))
                    isDragging = true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }
}
