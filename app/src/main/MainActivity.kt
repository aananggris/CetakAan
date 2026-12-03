package com.aan.cetakaan

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.*
import android.print.pdf.PrintedPdfDocument
import android.view.Gravity
import android.widget.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import java.io.FileOutputStream
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var a4Paper: FrameLayout
    private lateinit var seekBrightness: SeekBar
    private lateinit var tvBrightnessVal: TextView
    private lateinit var spinnerDpi: Spinner
    private var selectedPhoto: PhotoItemView? = null
    private var pendingWidthCm = 3.0f
    private var pendingHeightCm = 4.0f

    private val a4WidthCm = 21.0f
    private val a4HeightCm = 29.7f

    // Pemilih foto resmi Android 15 (tanpa masalah izin galeri Funtouch OS)
    private val pickMediaLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri?.let { startCrop(it) }
    }

    private val cropImageLauncher = registerForActivityResult(CropImageContract()) { result ->
        if (result.isSuccessful) {
            result.uriContent?.let { croppedUri ->
                try {
                    val bitmap = loadOptimizedBitmap(croppedUri)
                    if (bitmap != null) {
                        addPhotoToA4(bitmap, pendingWidthCm, pendingHeightCm, 0f, 20f, 20f)
                    } else {
                        Toast.makeText(this, "Gagal memuat foto", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    showErrorDialog("Error muat foto: ${e.message}")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)

            a4Paper = findViewById(R.id.a4Paper)
            seekBrightness = findViewById(R.id.seekBrightness)
            tvBrightnessVal = findViewById(R.id.tvBrightnessVal)
            spinnerDpi = findViewById(R.id.spinnerDpi)

            val dpiOptions = arrayOf("300 DPI", "450 DPI", "600 DPI")
            spinnerDpi.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, dpiOptions)

            val container = findViewById<FrameLayout>(R.id.canvasContainer)
            container.post {
                val maxW = (container.width - 24).coerceAtLeast(100)
                val maxH = (container.height - 24).coerceAtLeast(140)
                val ratio = a4HeightCm / a4WidthCm
                var paperW = maxW
                var paperH = (paperW * ratio).roundToInt()
                if (paperH > maxH) {
                    paperH = maxH
                    paperW = (paperH / ratio).roundToInt()
                }
                a4Paper.layoutParams = FrameLayout.LayoutParams(paperW, paperH, Gravity.CENTER)
            }

            findViewById<Button>(R.id.btnAddPhoto).setOnClickListener {
                val checkedId = findViewById<RadioGroup>(R.id.rgSize).checkedRadioButtonId
                when (checkedId) {
                    R.id.rb2x3 -> { pendingWidthCm = 2.0f; pendingHeightCm = 3.0f }
                    R.id.rb3x4 -> { pendingWidthCm = 3.0f; pendingHeightCm = 4.0f }
                    R.id.rb4x6 -> { pendingWidthCm = 4.0f; pendingHeightCm = 6.0f }
                }
                pickMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }

            findViewById<Button>(R.id.btnDuplicate).setOnClickListener {
                val current = selectedPhoto
                if (current == null) {
                    Toast.makeText(this, "Ketuk salah satu foto di kertas A4 dulu", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val nextX = (current.x + current.width + 12f).let {
                    if (it + current.width > a4Paper.width) 20f else it
                }
                val nextY = if (nextX == 20f) {
                    (current.y + current.height + 12f).coerceAtMost((a4Paper.height - current.height).toFloat().coerceAtLeast(0f))
                } else {
                    current.y
                }
                addPhotoToA4(current.originalBitmap, current.widthCm, current.heightCm, current.brightness, nextX, nextY)
            }

            findViewById<Button>(R.id.btnDelete).setOnClickListener {
                selectedPhoto?.let {
                    a4Paper.removeView(it)
                    selectedPhoto = null
                }
            }

            seekBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val brightnessVal = (progress - 100).toFloat()
                    tvBrightnessVal.text = brightnessVal.toInt().toString()
                    selectedPhoto?.updateBrightness(brightnessVal)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })

            findViewById<Button>(R.id.btnPrint).setOnClickListener {
                if (a4Paper.childCount == 0) {
                    Toast.makeText(this, "Kertas A4 masih kosong", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                printA4Document()
            }
        } catch (e: Exception) {
            showErrorDialog("Penyebab Error:\n${e.javaClass.simpleName}: ${e.message}")
        }
    }

    // Batasi ukuran piksel foto pas foto maksimal 1500px agar hemat RAM 4 GB namun tetap tajam di 600 DPI
    private fun loadOptimizedBitmap(uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 1500) {
                    val scale = 1500f / maxSide
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt(),
                        (info.size.height * scale).roundToInt()
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }
    }

    private fun startCrop(uri: Uri) {
        try {
            val options = CropImageOptions(
                guidelines = CropImageView.Guidelines.ON,
                fixAspectRatio = true,
                aspectRatioX = pendingWidthCm.roundToInt(),
                aspectRatioY = pendingHeightCm.roundToInt(),
                outputCompressFormat = Bitmap.CompressFormat.JPEG,
                outputCompressQuality = 95
            )
            cropImageLauncher.launch(CropImageContractOptions(uri, options))
        } catch (e: Exception) {
            showErrorDialog("Error crop: ${e.message}")
        }
    }

    private fun addPhotoToA4(bitmap: Bitmap, wCm: Float, hCm: Float, brightness: Float, posX: Float, posY: Float) {
        val paperWidthPx = a4Paper.width.coerceAtLeast(300)
        val pxPerCm = paperWidthPx / a4WidthCm
        val viewW = (wCm * pxPerCm).roundToInt().coerceAtLeast(20)
        val viewH = (hCm * pxPerCm).roundToInt().coerceAtLeast(20)

        val photoView = PhotoItemView(this, bitmap, wCm, hCm, brightness).apply {
            layoutParams = FrameLayout.LayoutParams(viewW, viewH)
            x = posX
            y = posY
            onSelected = { clicked -> selectPhoto(clicked) }
        }
        a4Paper.addView(photoView)
        selectPhoto(photoView)
    }

    private fun selectPhoto(photo: PhotoItemView) {
        selectedPhoto?.isSelectedPhoto = false
        selectedPhoto = photo
        photo.isSelectedPhoto = true
        seekBrightness.progress = (photo.brightness + 100).toInt()
        tvBrightnessVal.text = photo.brightness.toInt().toString()
    }

    private fun renderHighResA4Bitmap(dpi: Int): Bitmap {
        val pxWidth = ((a4WidthCm / 2.54f) * dpi).roundToInt()
        val pxHeight = ((a4HeightCm / 2.54f) * dpi).roundToInt()

        val resultBitmap = Bitmap.createBitmap(pxWidth, pxHeight, Bitmap.Config.RGB_565)
        val canvas = Canvas(resultBitmap)
        canvas.drawColor(Color.WHITE)

        val scaleX = pxWidth.toFloat() / a4Paper.width.toFloat()
        val scaleY = pxHeight.toFloat() / a4Paper.height.toFloat()

        for (i in 0 until a4Paper.childCount) {
            val child = a4Paper.getChildAt(i) as? PhotoItemView ?: continue
            val left = child.x * scaleX
            val top = child.y * scaleY
            val right = left + (child.width * scaleX)
            val bottom = top + (child.height * scaleY)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val cm = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, child.brightness,
                    0f, 1f, 0f, 0f, child.brightness,
                    0f, 0f, 1f, 0f, child.brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(child.originalBitmap, null, RectF(left, top, right, bottom), paint)
        }
        return resultBitmap
    }

    private fun printA4Document() {
        try {
            val selectedDpiStr = spinnerDpi.selectedItem.toString().split(" ")[0]
            val dpi = selectedDpiStr.toIntOrNull() ?: 300
            val highResBitmap = renderHighResA4Bitmap(dpi)

            val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = "CetakAan_PasFoto_A4_${dpi}DPI"

            val printAdapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val pdfDocument = PrintedPdfDocument(
                        this@MainActivity,
                        PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setResolution(PrintAttributes.Resolution("res", "print", dpi, dpi))
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()
                    )
                    val page = pdfDocument.startPage(0)
                    val pageCanvas = page.canvas
                    val destRect = Rect(0, 0, pageCanvas.width, pageCanvas.height)
                    pageCanvas.drawBitmap(highResBitmap, null, destRect, null)
                    pdfDocument.finishPage(page)

                    try {
                        pdfDocument.writeTo(FileOutputStream(destination.fileDescriptor))
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    } finally {
                        pdfDocument.close()
                        highResBitmap.recycle()
                    }
                }
            }

            val printAttributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            printManager.print(jobName, printAdapter, printAttributes)
        } catch (e: Exception) {
            showErrorDialog("Error saat mencetak: ${e.message}")
        }
    }

    private fun showErrorDialog(msg: String) {
        AlertDialog.Builder(this)
            .setTitle("Info Error")
            .setMessage(msg)
            .setPositiveButton("OK", null)
            .show()
    }
}
