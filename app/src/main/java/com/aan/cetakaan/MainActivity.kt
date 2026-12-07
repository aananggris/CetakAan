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
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var a4Paper: FrameLayout
    private lateinit var seekBrightness: SeekBar
    private lateinit var tvBrightnessVal: TextView
    private lateinit var seekContrast: SeekBar
    private lateinit var seekSaturation: SeekBar
    private lateinit var spinnerDpi: Spinner
    private lateinit var cbCutGuide: CheckBox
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
            seekContrast = findViewById(R.id.seekContrast)
            seekSaturation = findViewById(R.id.seekSaturation)
            spinnerDpi = findViewById(R.id.spinnerDpi)
            cbCutGuide = findViewById(R.id.cbCutGuide)

            val dpiOptions = arrayOf("300 DPI", "450 DPI", "600 DPI")
            spinnerDpi.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, dpiOptions)

            val container = findViewById<FrameLayout>(R.id.canvasContainer)
            container.post {
                val maxW = (container.width - 20).coerceAtLeast(100)
                val maxH = (container.height - 20).coerceAtLeast(140)
                val ratio = a4HeightCm / a4WidthCm
                var paperW = maxW
                var paperH = (paperW * ratio).roundToInt()
                if (paperH > maxH) {
                    paperH = maxH
                    paperW = (paperH / ratio).roundToInt()
                }
                a4Paper.layoutParams = FrameLayout.LayoutParams(paperW, paperH, Gravity.CENTER)
            }

            cbCutGuide.setOnCheckedChangeListener { _, isChecked ->
                for (i in 0 until a4Paper.childCount) {
                    val child = a4Paper.getChildAt(i) as? PhotoItemView ?: continue
                    child.showCutGuide = isChecked
                    child.invalidate()
                }
            }

            findViewById<Button>(R.id.btnBgRed).setOnClickListener {
                applyBackgroundReplace(Color.parseColor("#DB1514"))
            }
            findViewById<Button>(R.id.btnBgBlue).setOnClickListener {
                applyBackgroundReplace(Color.parseColor("#0B5ED7"))
            }
            findViewById<Button>(R.id.btnBgReset).setOnClickListener {
                val current = selectedPhoto
                if (current == null) {
                    Toast.makeText(this, "Ketuk foto yang ingin dikembalikan dulu", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                current.resetOriginalBitmap()
                Toast.makeText(this, "Background dikembalikan ke asli", Toast.LENGTH_SHORT).show()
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
                val gapPx = (0.3f * (a4Paper.width / a4WidthCm))
                val nextX = (current.x + current.width + gapPx).let {
                    if (it + current.width > a4Paper.width) gapPx else it
                }
                val nextY = if (nextX == gapPx) {
                    (current.y + current.height + gapPx).coerceAtMost((a4Paper.height - current.height).toFloat().coerceAtLeast(0f))
                } else {
                    current.y
                }
                addPhotoToA4(
                    current.rawBitmap,
                    current.activeBitmap,
                    current.widthCm,
                    current.heightCm,
                    current.brightness,
                    current.contrast,
                    current.saturation,
                    nextX,
                    nextY
                )
            }

            findViewById<Button>(R.id.btnAutoGrid).setOnClickListener {
                val current = selectedPhoto
                if (current == null) {
                    Toast.makeText(this, "Ketuk salah satu foto sebagai contoh terlebih dahulu", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                showAutoGridDialog(current)
            }

            findViewById<Button>(R.id.btnDelete).setOnClickListener {
                selectedPhoto?.let {
                    a4Paper.removeView(it)
                    selectedPhoto = null
                }
            }

            val colorSeekListener = object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val bVal = (seekBrightness.progress - 100).toFloat()
                    tvBrightnessVal.text = bVal.toInt().toString()
                    val cVal = 0.5f + (seekContrast.progress / 100f)
                    val sVal = seekSaturation.progress / 100f
                    selectedPhoto?.applyColorAdjustments(bVal, cVal, sVal)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
            seekBrightness.setOnSeekBarChangeListener(colorSeekListener)
            seekContrast.setOnSeekBarChangeListener(colorSeekListener)
            seekSaturation.setOnSeekBarChangeListener(colorSeekListener)

            findViewById<Button>(R.id.btnPrint).setOnClickListener {
                if (a4Paper.childCount == 0) {
                    Toast.makeText(this, "Kertas A4 masih kosong", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val opsi = arrayOf(
                    "Langsung Cetak via Brother Mobile Connect",
                    "Simpan File PDF ke Folder Downloads",
                    "Cetak via Layanan Sistem Android (Print Spooler)"
                )
                AlertDialog.Builder(this)
                    .setTitle("Pilih Output Cetak")
                    .setItems(opsi) { _, which ->
                        when (which) {
                            0 -> sendDirectToBrotherApp()
                            1 -> saveDirectPdfToDownloads()
                            2 -> printA4Document()
                        }
                    }
                    .show()
            }
        } catch (e: Exception) {
            showErrorDialog("Error Layar Utama:\n${e.javaClass.simpleName}: ${e.message}")
        }
    }

    // Membuat file PDF A4 sementara dan langsung mengirimkannya ke aplikasi Brother Mobile Connect
    private fun sendDirectToBrotherApp() {
        try {
            val selectedDpiStr = spinnerDpi.selectedItem.toString().split(" ")[0]
            val dpi = selectedDpiStr.toIntOrNull() ?: 300
            val highResBitmap = renderHighResA4Bitmap(dpi)

            val pageWidthPts = ((a4WidthCm / 2.54f) * 72f).roundToInt()
            val pageHeightPts = ((a4HeightCm / 2.54f) * 72f).roundToInt()

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPts, pageHeightPts, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            page.canvas.drawBitmap(highResBitmap, null, Rect(0, 0, pageWidthPts, pageHeightPts), null)
            pdfDocument.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val pdfFile = File(cacheDir, "AisyPrinting_A4_$timeStamp.pdf")
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            val pdfUri: Uri = FileProvider.getUriForFile(
                this,
                "com.aan.cetakaan.fileprovider",
                pdfFile
            )

            // Cek paket aplikasi Brother Mobile Connect / Brother iPrint&Scan yang terpasang di HP
            val brotherPackages = listOf(
                "com.brother.mfc.mobileconnect",
                "com.brother.ptouch.iprintandlabel",
                "com.brother.mfc.brprint"
            )
            val installedBrotherPkg = brotherPackages.firstOrNull { pkg ->
                try {
                    packageManager.getPackageInfo(pkg, 0)
                    true
                } catch (_: Exception) {
                    false
                }
            }

            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(pdfUri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (installedBrotherPkg != null) {
                    setPackage(installedBrotherPkg)
                }
            }

            try {
                startActivity(viewIntent)
            } catch (_: Exception) {
                // Jika ACTION_VIEW ditolak oleh versi Brother tertentu, gunakan ACTION_SEND (Bagikan ke Brother)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, pdfUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (installedBrotherPkg != null) {
                        setPackage(installedBrotherPkg)
                    }
                }
                startActivity(Intent.createChooser(sendIntent, "Buka dengan Brother Mobile Connect"))
            }
        } catch (e: Exception) {
            showErrorDialog("Gagal membuka Brother Mobile Connect:\n${e.message}\n\nPastikan file_paths.xml dan AndroidManifest.xml sudah diperbarui.")
        }
    }

    private fun applyBackgroundReplace(targetColor: Int) {
        val current = selectedPhoto
        if (current == null) {
            Toast.makeText(this, "Ketuk pas foto di kertas A4 terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val replaced = replaceBackgroundFloodFill(current.rawBitmap, targetColor, tolerance = 52)
            current.setEditedBitmap(replaced)
            val colorName = if (targetColor == Color.parseColor("#DB1514")) "Merah" else "Biru"
            Toast.makeText(this, "Background diubah ke $colorName", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            showErrorDialog("Gagal mengganti background: ${e.message}")
        }
    }

    private fun replaceBackgroundFloodFill(src: Bitmap, newBgColor: Int, tolerance: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun pushIfValid(x: Int, y: Int, refR: Int, refG: Int, refB: Int) {
            if (x < 0 || x >= w || y < 0 || y >= h) return
            val idx = y * w + x
            if (visited[idx]) return
            val c = pixels[idx]
            val dr = abs(Color.red(c) - refR)
            val dg = abs(Color.green(c) - refG)
            val db = abs(Color.blue(c) - refB)
            if (dr + dg + db <= tolerance * 3) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        val seedCoords = listOf(
            Pair(2, 2),
            Pair(w - 3, 2),
            Pair(w / 2, 2),
            Pair(2, h / 3),
            Pair(w - 3, h / 3)
        )

        for ((sx, sy) in seedCoords) {
            if (sx in 0 until w && sy in 0 until h) {
                val sIdx = sy * w + sx
                if (!visited[sIdx]) {
                    visited[sIdx] = true
                    queue[tail++] = sIdx
                }
            }
        }

        while (head < tail) {
            val idx = queue[head++]
            val cx = idx % w
            val cy = idx / w
            val c = pixels[idx]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)

            pixels[idx] = newBgColor

            pushIfValid(cx + 1, cy, r, g, b)
            pushIfValid(cx - 1, cy, r, g, b)
            pushIfValid(cx, cy + 1, r, g, b)
            pushIfValid(cx, cy - 1, r, g, b)
        }

        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        return outBitmap
    }

    private fun showAutoGridDialog(sample: PhotoItemView) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText("6")
            setSelection(text.length)
        }
        val container = FrameLayout(this).apply {
            setPadding(48, 20, 48, 10)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Susun Otomatis (Auto-Grid)")
            .setMessage("Masukkan total jumlah pas foto ukuran ${sample.widthCm.toInt()}x${sample.heightCm.toInt()} cm yang ingin ditata rapi di kertas A4:")
            .setView(container)
            .setPositiveButton("Susun Sekarang") { _, _ ->
                val count = input.text.toString().toIntOrNull()?.coerceIn(1, 60) ?: 6
                arrangeAutoGrid(sample, count)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun arrangeAutoGrid(sample: PhotoItemView, totalCount: Int) {
        val pxPerCm = a4Paper.width.toFloat() / a4WidthCm
        val marginPx = 0.8f * pxPerCm
        val gapPx = 0.3f * pxPerCm
        val itemW = (sample.widthCm * pxPerCm).roundToInt().coerceAtLeast(20)
        val itemH = (sample.heightCm * pxPerCm).roundToInt().coerceAtLeast(20)

        a4Paper.removeAllViews()
        selectedPhoto = null

        var curX = marginPx
        var curY = marginPx
        var placed = 0

        for (i in 0 until totalCount) {
            if (curX + itemW > a4Paper.width - marginPx + 2f) {
                curX = marginPx
                curY += itemH + gapPx
            }
            if (curY + itemH > a4Paper.height - marginPx + 2f) {
                Toast.makeText(this, "Kertas penuh, tertata $placed dari $totalCount foto", Toast.LENGTH_SHORT).show()
                break
            }
            addPhotoToA4(
                sample.rawBitmap,
                sample.activeBitmap,
                sample.widthCm,
                sample.heightCm,
                sample.brightness,
                sample.contrast,
                sample.saturation,
                curX,
                curY
            )
            curX += itemW + gapPx
            placed++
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
                    showInteractiveCropDialog(rawBitmap, pendingWidthCm, pendingHeightCm)
                }
            } catch (e: Exception) {
                showErrorDialog("Gagal memproses foto: ${e.message}")
            }
        }
    }

    private fun showInteractiveCropDialog(srcBitmap: Bitmap, targetW: Float, targetH: Float) {
        val cropView = InteractiveCropView(this, srcBitmap, targetW / targetH)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 12)
            val infoText = TextView(this@MainActivity).apply {
                text = "Geser wajah dengan 1 jari, perbesar/perkecil dengan 2 jari:"
                textSize = 12f
                setTextColor(Color.DKGRAY)
                setPadding(0, 0, 0, 12)
            }
            addView(infoText)
            addView(cropView, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * 0.52).roundToInt()
            ))
        }

        AlertDialog.Builder(this)
            .setTitle("Potong Pas Foto (${targetW.toInt()}x${targetH.toInt()} cm)")
            .setView(layout)
            .setCancelable(false)
            .setPositiveButton("Potong & Tempel") { _, _ ->
                val cropped = cropView.getCroppedBitmap()
                addPhotoToA4(cropped, cropped, targetW, targetH, 0f, 1.0f, 1.0f, 20f, 20f)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun loadOptimizedBitmap(uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 1600) {
                    val scale = 1600f / maxSide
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

    private fun addPhotoToA4(
        rawBmp: Bitmap,
        activeBmp: Bitmap,
        wCm: Float,
        hCm: Float,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        posX: Float,
        posY: Float
    ) {
        val paperWidthPx = a4Paper.width.coerceAtLeast(300)
        val pxPerCm = paperWidthPx / a4WidthCm
        val viewW = (wCm * pxPerCm).roundToInt().coerceAtLeast(20)
        val viewH = (hCm * pxPerCm).roundToInt().coerceAtLeast(20)

        val photoView = PhotoItemView(
            this, rawBmp, wCm, hCm, brightness, contrast, saturation, cbCutGuide.isChecked, activeBmp
        ).apply {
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
        seekBrightness.progress = (photo.brightness + 100).toInt().coerceIn(0, 200)
        tvBrightnessVal.text = photo.brightness.toInt().toString()
        seekContrast.progress = ((photo.contrast - 0.5f) * 100f).roundToInt().coerceIn(0, 100)
        seekSaturation.progress = (photo.saturation * 100f).roundToInt().coerceIn(0, 200)
    }

    private fun renderHighResA4Bitmap(dpi: Int): Bitmap {
        val pxWidth = ((a4WidthCm / 2.54f) * dpi).roundToInt()
        val pxHeight = ((a4HeightCm / 2.54f) * dpi).roundToInt()

        val resultBitmap = Bitmap.createBitmap(pxWidth, pxHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(resultBitmap)
        canvas.drawColor(Color.WHITE)

        val scaleX = pxWidth.toFloat() / a4Paper.width.toFloat()
        val scaleY = pxHeight.toFloat() / a4Paper.height.toFloat()
        val drawCutGuide = cbCutGuide.isChecked

        val cutPaint = Paint().apply {
            color = Color.parseColor("#777777")
            style = Paint.Style.STROKE
            strokeWidth = (dpi / 150f).coerceAtLeast(1.5f)
        }

        for (i in 0 until a4Paper.childCount) {
            val child = a4Paper.getChildAt(i) as? PhotoItemView ?: continue
            val left = child.x * scaleX
            val top = child.y * scaleY
            val right = left + (child.width * scaleX)
            val bottom = top + (child.height * scaleY)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            paint.colorFilter = ColorMatrixColorFilter(child.buildColorMatrix())
            val rect = RectF(left, top, right, bottom)
            canvas.drawBitmap(child.activeBitmap, null, rect, paint)

            if (drawCutGuide) {
                canvas.drawRect(rect, cutPaint)
            }
        }
        return resultBitmap
    }

    private fun saveDirectPdfToDownloads() {
        try {
            val selectedDpiStr = spinnerDpi.selectedItem.toString().split(" ")[0]
            val dpi = selectedDpiStr.toIntOrNull() ?: 300
            val highResBitmap = renderHighResA4Bitmap(dpi)

            val pageWidthPts = ((a4WidthCm / 2.54f) * 72f).roundToInt()
            val pageHeightPts = ((a4HeightCm / 2.54f) * 72f).roundToInt()

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPts, pageHeightPts, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            page.canvas.drawBitmap(highResBitmap, null, Rect(0, 0, pageWidthPts, pageHeightPts), null)
            pdfDocument.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "AisyPrinting_A4_${dpi}DPI_$timeStamp.pdf"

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

    private fun printA4Document() {
        try {
            val selectedDpiStr = spinnerDpi.selectedItem.toString().split(" ")[0]
            val dpi = selectedDpiStr.toIntOrNull() ?: 300
            val wifiDpi = dpi.coerceAtMost(300)
            val highResBitmap = renderHighResA4Bitmap(wifiDpi)

            val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = "AisyPrinting_PasFoto_A4"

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

    class InteractiveCropView(
        context: Context,
        private val bitmap: Bitmap,
        private val aspectRatio: Float
    ) : View(context) {

        private val imgMatrix = Matrix()
        private var currentScale = 1f
        private var transX = 0f
        private var transY = 0f
        private var lastX = 0f
        private var lastY = 0f
        private var isInitialized = false
        private val cropRect = RectF()

        private val dimPaint = Paint().apply {
            color = Color.parseColor("#99000000")
            style = Paint.Style.FILL
        }
        private val framePaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        private val gridPaint = Paint().apply {
            color = Color.parseColor("#88FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }

        private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val factor = detector.scaleFactor
                val newScale = (currentScale * factor).coerceIn(0.2f, 8.0f)
                val realFactor = newScale / currentScale
                currentScale = newScale

                transX = detector.focusX - (detector.focusX - transX) * realFactor
                transY = detector.focusY - (detector.focusY - transY) * realFactor
                invalidate()
                return true
            }
        })

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w <= 0 || h <= 0) return

            val maxBoxH = h * 0.85f
            val maxBoxW = w * 0.85f
            var boxH = maxBoxH
            var boxW = boxH * aspectRatio
            if (boxW > maxBoxW) {
                boxW = maxBoxW
                boxH = boxW / aspectRatio
            }
            val left = (w - boxW) / 2f
            val top = (h - boxH) / 2f
            cropRect.set(left, top, left + boxW, top + boxH)

            if (!isInitialized) {
                val scaleX = boxW / bitmap.width.toFloat()
                val scaleY = boxH / bitmap.height.toFloat()
                currentScale = maxOf(scaleX, scaleY)
                transX = (w - bitmap.width * currentScale) / 2f
                transY = (h - bitmap.height * currentScale) / 2f
                isInitialized = true
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(Color.BLACK)

            imgMatrix.reset()
            imgMatrix.postScale(currentScale, currentScale)
            imgMatrix.postTranslate(transX, transY)
            canvas.drawBitmap(bitmap, imgMatrix, Paint(Paint.FILTER_BITMAP_FLAG))

            canvas.drawRect(0f, 0f, width.toFloat(), cropRect.top, dimPaint)
            canvas.drawRect(0f, cropRect.bottom, width.toFloat(), height.toFloat(), dimPaint)
            canvas.drawRect(0f, cropRect.top, cropRect.left, cropRect.bottom, dimPaint)
            canvas.drawRect(cropRect.right, cropRect.top, width.toFloat(), cropRect.bottom, dimPaint)

            canvas.drawRect(cropRect, framePaint)
            val thirdW = cropRect.width() / 3f
            val thirdH = cropRect.height() / 3f
            canvas.drawLine(cropRect.left + thirdW, cropRect.top, cropRect.left + thirdW, cropRect.bottom, gridPaint)
            canvas.drawLine(cropRect.left + thirdW * 2, cropRect.top, cropRect.left + thirdW * 2, cropRect.bottom, gridPaint)
            canvas.drawLine(cropRect.left, cropRect.top + thirdH, cropRect.right, cropRect.top + thirdH, gridPaint)
            canvas.drawLine(cropRect.left, cropRect.top + thirdH * 2, cropRect.right, cropRect.top + thirdH * 2, gridPaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                        transX += event.x - lastX
                        transY += event.y - lastY
                        lastX = event.x
                        lastY = event.y
                        invalidate()
                    }
                }
            }
            return true
        }

        fun getCroppedBitmap(): Bitmap {
            val outW = 900
            val outH = (outW / aspectRatio).roundToInt().coerceAtLeast(100)
            val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            canvas.drawColor(Color.WHITE)

            val scaleToOut = outW.toFloat() / cropRect.width()
            val mappedMatrix = Matrix().apply {
                postScale(currentScale, currentScale)
                postTranslate(transX - cropRect.left, transY - cropRect.top)
                postScale(scaleToOut, scaleToOut)
            }
            canvas.drawBitmap(bitmap, mappedMatrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            return result
        }
    }
}
