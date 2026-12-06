package com.aan.cetakaan

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.*
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var a4Paper: FrameLayout
    private lateinit var seekBrightness: SeekBar
    private lateinit var tvBrightnessVal: TextView
    private lateinit var spinnerDpi: Spinner
    private var selectedPhoto: PhotoItemView? = null
    private var pendingWidthCm = 3.0f
    private var pendingHeightCm = 4.0f

    private val a4WidthCm = 21.0f
    private val a4HeightCm = 29.7f
    private val PICK_IMAGE_CODE = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            runOnUiThread {
                showErrorDialog("Crash Terdeteksi:\n${throwable.javaClass.simpleName}: ${throwable.message}")
            }
        }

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
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"
                }
                startActivityForResult(Intent.createChooser(intent, "Pilih Foto"), PICK_IMAGE_CODE)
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

            // Klik singkat: Pilih Cetak langsung ke Printer Wi-Fi atau Simpan PDF langsung ke folder Downloads
            findViewById<Button>(R.id.btnPrint).setOnClickListener {
                if (a4Paper.childCount == 0) {
                    Toast.makeText(this, "Kertas A4 masih kosong", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val opsi = arrayOf(
                    "Cetak ke Printer Wi-Fi (Brother DCP-T430W)",
                    "Simpan Langsung ke File PDF (Folder Downloads)"
                )
                AlertDialog.Builder(this)
                    .setTitle("Pilih Output Cetak")
                    .setItems(opsi) { _, which ->
                        if (which == 0) {
                            printA4Document()
                        } else {
                            saveDirectPdfToDownloads()
                        }
                    }
                    .show()
            }
        } catch (e: Exception) {
            showErrorDialog("Error Layar Utama:\n${e.javaClass.simpleName}: ${e.message}")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_CODE && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val rawBitmap = loadOptimizedBitmap(uri)
                if (rawBitmap != null) {
                    val cropped = cropCenterRatio(rawBitmap, pendingWidthCm, pendingHeightCm)
                    addPhotoToA4(cropped, pendingWidthCm, pendingHeightCm, 0f, 20f, 20f)
                }
            } catch (e: Exception) {
                showErrorDialog("Gagal memproses foto: ${e.message}")
            }
        }
    }

    private fun cropCenterRatio(src: Bitmap, targetW: Float, targetH: Float): Bitmap {
        val targetRatio = targetW / targetH
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        var cropW = src.width
        var cropH = src.height
        var startX = 0
        var startY = 0

        if (srcRatio > targetRatio) {
            cropW = (src.height * targetRatio).roundToInt()
            startX = (src.width - cropW) / 2
        } else if (srcRatio < targetRatio) {
            cropH = (src.width / targetRatio).roundToInt()
            startY = (src.height - cropH) / 2
        }
        return Bitmap.createBitmap(src, startX, startY, cropW, cropH)
    }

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
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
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

        val resultBitmap = Bitmap.createBitmap(pxWidth, pxHeight, Bitmap.Config.ARGB_8888)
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

    // Simpan PDF langsung ke folder Downloads tanpa melalui dialog Print Spooler
    private fun saveDirectPdfToDownloads() {
        try {
            val selectedDpiStr = spinnerDpi.selectedItem.toString().split(" ")[0]
            val dpi = selectedDpiStr.toIntOrNull() ?: 300
            val highResBitmap = renderHighResA4Bitmap(dpi)

            // Ukuran standar A4 dalam satuan PostScript points (72 points = 1 inch)
            val pageWidthPts = ((a4WidthCm / 2.54f) * 72f).roundToInt()
            val pageHeightPts = ((a4HeightCm / 2.54f) * 72f).roundToInt()

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPts, pageHeightPts, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            page.canvas.drawBitmap(highResBitmap, null, Rect(0, 0, pageWidthPts, pageHeightPts), null)
            pdfDocument.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "CetakAan_A4_${dpi}DPI_$timeStamp.pdf"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        pdfDocument.writeTo(out)
                    }
                    Toast.makeText(this, "PDF tersimpan di Downloads:\n$fileName", Toast.LENGTH_LONG).show()
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    pdfDocument.writeTo(out)
                }
                Toast.makeText(this, "PDF tersimpan di Downloads:\n$fileName", Toast.LENGTH_LONG).show()
            }

            pdfDocument.close()
        } catch (e: Exception) {
            showErrorDialog("Gagal menyimpan PDF: ${e.message}")
        }
    }

    // Cetak ke Printer Wi-Fi (Brother DCP-T430W) dengan kompatibilitas penuh Android 15
    private fun printA4Document() {
        try {
            val selectedDpiStr = spinnerDpi.selectedItem.toString().split(" ")[0]
            val dpi = selectedDpiStr.toIntOrNull() ?: 300
            // Batasi maksimal 300 DPI untuk pengiriman Wi-Fi Direct agar Brother Print Service tidak timeout
            val wifiDpi = dpi.coerceAtMost(300)
            val highResBitmap = renderHighResA4Bitmap(wifiDpi)

            val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = "CetakAan_PasFoto_A4"

            val printAdapter = object : PrintDocumentAdapter() {
                private var currentAttributes: PrintAttributes? = null

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    currentAttributes = newAttributes
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO)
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
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }

                    val attrs = currentAttributes ?: PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()

                    val pdfDocument = PrintedPdfDocument(this@MainActivity, attrs)
                    val page = pdfDocument.startPage(0)
                    val pageCanvas = page.canvas

                    // Gambar penuh mengikuti area halaman aktif (mendukung A4 maupun A4s Borderless)
                    val destRect = Rect(0, 0, pageCanvas.width, pageCanvas.height)
                    pageCanvas.drawBitmap(highResBitmap, null, destRect, null)
                    pdfDocument.finishPage(page)

                    try {
                        FileOutputStream(destination.fileDescriptor).use { outStream ->
                            pdfDocument.writeTo(outStream)
                            outStream.flush()
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    } finally {
                        pdfDocument.close()
                        // Sengaja TIDAK memanggil highResBitmap.recycle() di sini agar bisa dicetak ulang saat ganti printer
                    }
                }
            }

            val printAttributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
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
