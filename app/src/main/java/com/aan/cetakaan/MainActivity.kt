package com.aan.cetakaan

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Editable
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.*
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

class MainActivity : AppCompatActivity() {

    // --- UI TAB NAVIGATION ---
    private lateinit var btnTabPhoto: Button
    private lateinit var btnTabUndangan: Button
    private lateinit var btnTabScan: Button
    private lateinit var layoutTabPhoto: LinearLayout
    private lateinit var layoutTabUndangan: LinearLayout
    private lateinit var layoutTabScan: LinearLayout

    // --- TAB 1: PAS FOTO (A4) ---
    private lateinit var a4Paper: FrameLayout
    private lateinit var rgSize: RadioGroup
    private lateinit var rb2x3: RadioButton
    private lateinit var rb3x4: RadioButton
    private lateinit var rb4x6: RadioButton
    private lateinit var btnAddPhoto: Button
    private lateinit var btnBgRed: Button
    private lateinit var btnBgBlue: Button
    private lateinit var btnBgReset: Button
    private lateinit var btnDuplicate: Button
    private lateinit var btnAutoGrid: Button
    private lateinit var btnDelete: Button
    private lateinit var seekBrightness: SeekBar
    private lateinit var tvBrightnessVal: TextView
    private lateinit var seekContrast: SeekBar
    private lateinit var seekSaturation: SeekBar
    private lateinit var spinnerDpi: Spinner
    private lateinit var cbCutGuide: CheckBox
    private lateinit var btnPrint: Button

    private val photoItems = mutableListOf<PhotoItemView>()
    private var selectedItem: PhotoItemView? = null
    private var pendingCropBitmap: Bitmap? = null

    // --- TAB 2: UNDANGAN F4 LANDSCAPE 2-IN-1 ---
    private lateinit var ivPreviewUndangan: ZoomableImageView
    private lateinit var btnSaveProjectUndangan: Button
    private lateinit var btnOpenProjectUndangan: Button
    private lateinit var btnLoadCustomFrame: Button
    private lateinit var spinnerTemplateBingkai: Spinner
    private lateinit var spinnerKategoriUndangan: Spinner
    private lateinit var boxKeluargaAtas: LinearLayout
    private lateinit var etUndKeluargaAtas: EditText
    private lateinit var boxJudulAcara: LinearLayout
    private lateinit var etUndJudulAcara: EditText
    private lateinit var cbNoSumbangan: CheckBox
    private lateinit var etUndPembuka: EditText
    private lateinit var lblNama1: TextView
    private lateinit var etUndNamaUtama: EditText
    private lateinit var boxSplitAgenda2: LinearLayout
    private lateinit var lblSubAgenda2: TextView
    private lateinit var etUndSubAgenda2: EditText
    private lateinit var lblNama2: TextView
    private lateinit var etUndNama2: EditText
    private lateinit var boxSplitAgenda3: LinearLayout
    private lateinit var etUndAgenda3: EditText
    private lateinit var etUndHari: EditText
    private lateinit var etUndTanggal: EditText
    private lateinit var etUndJam: EditText
    private lateinit var etUndTempat1: EditText
    private lateinit var etUndTempat2: EditText
    private lateinit var etUndKeluargaBawah: EditText
    private lateinit var btnPrintUndangan: Button

    private var customFrameBitmap: Bitmap? = null
    private var isUpdatingUndangan = false

    // --- TAB 3: SCAN DOKUMEN ML KIT & EDITOR PDF ---
    private lateinit var btnPrevScanPage: Button
    private lateinit var tvScanPageIndicator: TextView
    private lateinit var btnNextScanPage: Button
    private lateinit var ivPreviewScan: ZoomableImageView
    private lateinit var btnStartMlKitScan: Button
    private lateinit var btnImportScanGallery: Button
    private lateinit var btnImportPdfToScan: Button
    private lateinit var btnSaveProjectScan: Button
    private lateinit var btnLoadProjectScan: Button
    private lateinit var spinnerScanPaperSize: Spinner
    private lateinit var spinnerScanFilter: Spinner
    private lateinit var spinnerScanFitMode: Spinner
    private lateinit var btnScanRotateLeft: Button
    private lateinit var btnScanRotateRight: Button
    private lateinit var btnMovePageUp: Button
    private lateinit var btnMovePageDown: Button
    private lateinit var btnDeleteScanPage: Button
    private lateinit var btnSplitPdfScan: Button
    private lateinit var btnPrintScanDoc: Button

    private val scannedPages = mutableListOf<Bitmap>()
    private var currentScanPageIndex = -1

    // --- ACTIVITY RESULT LAUNCHERS ---
    private val pickPhotoLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val bmp = loadBitmapFromUri(it)
            if (bmp != null) showCropDialog(bmp)
        }
    }

    private val pickFrameLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val bmp = loadBitmapFromUri(it)
            if (bmp != null) {
                customFrameBitmap = bmp
                spinnerTemplateBingkai.setSelection(2)
                renderUndanganPreview()
            }
        }
    }

    private val pickScanGalleryLauncher = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            for (u in uris) {
                loadBitmapFromUri(u)?.let { scannedPages.add(it) }
            }
            if (currentScanPageIndex < 0 && scannedPages.isNotEmpty()) currentScanPageIndex = 0
            else currentScanPageIndex = scannedPages.size - 1
            updateScanPreview()
        }
    }

    private val pickPdfImportLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { importPdfPages(it) }
    }

    private val mlKitScannerLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            scanResult?.pages?.forEach { page ->
                loadBitmapFromUri(page.imageUri)?.let { scannedPages.add(it) }
            }
            if (scannedPages.isNotEmpty()) {
                currentScanPageIndex = scannedPages.size - 1
                updateScanPreview()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupSplashAnimation()
        setupTabNavigation()
        setupPhotoTab()
        setupUndanganTab()
        setupScanTab()
    }

    private fun initViews() {
        btnTabPhoto = findViewById(R.id.btnTabPhoto)
        btnTabUndangan = findViewById(R.id.btnTabUndangan)
        btnTabScan = findViewById(R.id.btnTabScan)
        layoutTabPhoto = findViewById(R.id.layoutTabPhoto)
        layoutTabUndangan = findViewById(R.id.layoutTabUndangan)
        layoutTabScan = findViewById(R.id.layoutTabScan)

        a4Paper = findViewById(R.id.a4Paper)
        rgSize = findViewById(R.id.rgSize)
        rb2x3 = findViewById(R.id.rb2x3)
        rb3x4 = findViewById(R.id.rb3x4)
        rb4x6 = findViewById(R.id.rb4x6)
        btnAddPhoto = findViewById(R.id.btnAddPhoto)
        btnBgRed = findViewById(R.id.btnBgRed)
        btnBgBlue = findViewById(R.id.btnBgBlue)
        btnBgReset = findViewById(R.id.btnBgReset)
        btnDuplicate = findViewById(R.id.btnDuplicate)
        btnAutoGrid = findViewById(R.id.btnAutoGrid)
        btnDelete = findViewById(R.id.btnDelete)
        seekBrightness = findViewById(R.id.seekBrightness)
        tvBrightnessVal = findViewById(R.id.tvBrightnessVal)
        seekContrast = findViewById(R.id.seekContrast)
        seekSaturation = findViewById(R.id.seekSaturation)
        spinnerDpi = findViewById(R.id.spinnerDpi)
        cbCutGuide = findViewById(R.id.cbCutGuide)
        btnPrint = findViewById(R.id.btnPrint)

        ivPreviewUndangan = findViewById(R.id.ivPreviewUndangan)
        btnSaveProjectUndangan = findViewById(R.id.btnSaveProjectUndangan)
        btnOpenProjectUndangan = findViewById(R.id.btnOpenProjectUndangan)
        btnLoadCustomFrame = findViewById(R.id.btnLoadCustomFrame)
        spinnerTemplateBingkai = findViewById(R.id.spinnerTemplateBingkai)
        spinnerKategoriUndangan = findViewById(R.id.spinnerKategoriUndangan)
        boxKeluargaAtas = findViewById(R.id.boxKeluargaAtas)
        etUndKeluargaAtas = findViewById(R.id.etUndKeluargaAtas)
        boxJudulAcara = findViewById(R.id.boxJudulAcara)
        etUndJudulAcara = findViewById(R.id.etUndJudulAcara)
        cbNoSumbangan = findViewById(R.id.cbNoSumbangan)
        etUndPembuka = findViewById(R.id.etUndPembuka)
        lblNama1 = findViewById(R.id.lblNama1)
        etUndNamaUtama = findViewById(R.id.etUndNamaUtama)
        boxSplitAgenda2 = findViewById(R.id.boxSplitAgenda2)
        lblSubAgenda2 = findViewById(R.id.lblSubAgenda2)
        etUndSubAgenda2 = findViewById(R.id.etUndSubAgenda2)
        lblNama2 = findViewById(R.id.lblNama2)
        etUndNama2 = findViewById(R.id.etUndNama2)
        boxSplitAgenda3 = findViewById(R.id.boxSplitAgenda3)
        etUndAgenda3 = findViewById(R.id.etUndAgenda3)
        etUndHari = findViewById(R.id.etUndHari)
        etUndTanggal = findViewById(R.id.etUndTanggal)
        etUndJam = findViewById(R.id.etUndJam)
        etUndTempat1 = findViewById(R.id.etUndTempat1)
        etUndTempat2 = findViewById(R.id.etUndTempat2)
        etUndKeluargaBawah = findViewById(R.id.etUndKeluargaBawah)
        btnPrintUndangan = findViewById(R.id.btnPrintUndangan)

        btnPrevScanPage = findViewById(R.id.btnPrevScanPage)
        tvScanPageIndicator = findViewById(R.id.tvScanPageIndicator)
        btnNextScanPage = findViewById(R.id.btnNextScanPage)
        ivPreviewScan = findViewById(R.id.ivPreviewScan)
        btnStartMlKitScan = findViewById(R.id.btnStartMlKitScan)
        btnImportScanGallery = findViewById(R.id.btnImportScanGallery)
        btnImportPdfToScan = findViewById(R.id.btnImportPdfToScan)
        btnSaveProjectScan = findViewById(R.id.btnSaveProjectScan)
        btnLoadProjectScan = findViewById(R.id.btnLoadProjectScan)
        spinnerScanPaperSize = findViewById(R.id.spinnerScanPaperSize)
        spinnerScanFilter = findViewById(R.id.spinnerScanFilter)
        spinnerScanFitMode = findViewById(R.id.spinnerScanFitMode)
        btnScanRotateLeft = findViewById(R.id.btnScanRotateLeft)
        btnScanRotateRight = findViewById(R.id.btnScanRotateRight)
        btnMovePageUp = findViewById(R.id.btnMovePageUp)
        btnMovePageDown = findViewById(R.id.btnMovePageDown)
        btnDeleteScanPage = findViewById(R.id.btnDeleteScanPage)
        btnSplitPdfScan = findViewById(R.id.btnSplitPdfScan)
        btnPrintScanDoc = findViewById(R.id.btnPrintScanDoc)
    }

    private fun setupSplashAnimation() {
        val splashOverlay = findViewById<FrameLayout>(R.id.splashOverlay)
        val ivSplashLogo = findViewById<ImageView>(R.id.ivSplashLogo)
        val tvSplashTitle = findViewById<TextView>(R.id.tvSplashTitle)

        ivSplashLogo.animate().alpha(1f).setDuration(350).start()
        tvSplashTitle.animate().alpha(1f).setDuration(350).withEndAction {
            splashOverlay.postDelayed({
                splashOverlay.animate().alpha(0f).setDuration(250).setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        splashOverlay.visibility = View.GONE
                    }
                }).start()
            }, 500)
        }.start()
    }

    private fun setupTabNavigation() {
        fun selectTab(index: Int) {
            layoutTabPhoto.visibility = if (index == 0) View.VISIBLE else View.GONE
            layoutTabUndangan.visibility = if (index == 1) View.VISIBLE else View.GONE
            layoutTabScan.visibility = if (index == 2) View.VISIBLE else View.GONE

            val buttons = listOf(btnTabPhoto, btnTabUndangan, btnTabScan)
            buttons.forEachIndexed { idx, btn ->
                if (idx == index) {
                    btn.setBackgroundResource(R.drawable.bg_btn_gold)
                    btn.setTextColor(Color.parseColor("#111111"))
                } else {
                    btn.setBackgroundResource(R.drawable.bg_btn_outline_dark)
                    btn.setTextColor(Color.parseColor("#E9ECEF"))
                }
            }
            if (index == 1) renderUndanganPreview()
        }

        btnTabPhoto.setOnClickListener { selectTab(0) }
        btnTabUndangan.setOnClickListener { selectTab(1) }
        btnTabScan.setOnClickListener { selectTab(2) }
    }

    // =========================================================================
    // TAB 1: PAS FOTO A4 LOGIC
    // =========================================================================
    private fun setupPhotoTab() {
        val dpiOptions = arrayOf("300 DPI", "600 DPI")
        spinnerDpi.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, dpiOptions)

        a4Paper.post {
            val containerW = (a4Paper.parent as View).width - 24
            val containerH = (a4Paper.parent as View).height - 24
            if (containerW > 0 && containerH > 0) {
                val ratio = 210f / 297f
                var targetW = containerW
                var targetH = (targetW / ratio).toInt()
                if (targetH > containerH) {
                    targetH = containerH
                    targetW = (targetH * ratio).toInt()
                }
                val lp = a4Paper.layoutParams
                lp.width = targetW
                lp.height = targetH
                a4Paper.layoutParams = lp
            }
        }

        btnAddPhoto.setOnClickListener { pickPhotoLauncher.launch("image/*") }

        rgSize.setOnCheckedChangeListener { _, checkedId ->
            selectedItem?.let { item ->
                val (wMm, hMm) = when (checkedId) {
                    R.id.rb2x3 -> Pair(21.6f, 27.9f)
                    R.id.rb4x6 -> Pair(38.1f, 55.9f)
                    else -> Pair(27.9f, 38.1f)
                }
                updatePhotoItemDimensions(item, wMm, hMm)
            }
        }

        btnBgRed.setOnClickListener { applySubjectBackgroundColor(Color.parseColor("#DB1514")) }
        btnBgBlue.setOnClickListener { applySubjectBackgroundColor(Color.parseColor("#0B5ED7")) }
        btnBgReset.setOnClickListener {
            selectedItem?.let { item ->
                item.resetBackground()
                applyColorAdjustmentsToSelected()
            }
        }

        btnDuplicate.setOnClickListener {
            selectedItem?.let { item ->
                addPhotoToCanvas(item.originalBitmap, item.widthMm, item.heightMm, item.bgColor, item.brightness, item.contrast, item.saturation)
            }
        }

        btnAutoGrid.setOnClickListener { arrangeAutoGrid() }

        btnDelete.setOnClickListener {
            selectedItem?.let { item ->
                a4Paper.removeView(item)
                photoItems.remove(item)
                selectedItem = photoItems.lastOrNull()
                selectedItem?.setSelectedState(true)
            }
        }

        val seekListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    tvBrightnessVal.text = (seekBrightness.progress - 100).toString()
                    applyColorAdjustmentsToSelected()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        seekBrightness.setOnSeekBarChangeListener(seekListener)
        seekContrast.setOnSeekBarChangeListener(seekListener)
        seekSaturation.setOnSeekBarChangeListener(seekListener)

        btnPrint.setOnClickListener { printOrExportPasFotoPdf() }
    }

    private fun showCropDialog(sourceBitmap: Bitmap) {
        val ratio = when (rgSize.checkedRadioButtonId) {
            R.id.rb2x3 -> 21.6f / 27.9f
            R.id.rb4x6 -> 38.1f / 55.9f
            else -> 27.9f / 38.1f
        }
        val cropView = InteractiveCropView(this, sourceBitmap, ratio)
        AlertDialog.Builder(this)
            .setTitle("Potong Pas Foto")
            .setView(cropView)
            .setPositiveButton("GUNAKAN") { _, _ ->
                val cropped = cropView.getCroppedBitmap()
                val (wMm, hMm) = when (rgSize.checkedRadioButtonId) {
                    R.id.rb2x3 -> Pair(21.6f, 27.9f)
                    R.id.rb4x6 -> Pair(38.1f, 55.9f)
                    else -> Pair(27.9f, 38.1f)
                }
                addPhotoToCanvas(cropped, wMm, hMm, null, 0f, 1f, 1f)
            }
            .setNegativeButton("BATAL", null)
            .show()
    }

    private fun addPhotoToCanvas(
        bmp: Bitmap,
        wMm: Float,
        hMm: Float,
        bgColor: Int?,
        brightness: Float,
        contrast: Float,
        saturation: Float
    ) {
        val item = PhotoItemView(this, bmp, wMm, hMm)
        item.bgColor = bgColor
        item.brightness = brightness
        item.contrast = contrast
        item.saturation = saturation

        updatePhotoItemDimensions(item, wMm, hMm)
        val offset = (photoItems.size % 8) * 14f
        item.x = 20f + offset
        item.y = 20f + offset

        item.setOnSelectListener { clicked ->
            selectPhotoItem(clicked)
        }

        a4Paper.addView(item)
        photoItems.add(item)
        selectPhotoItem(item)
        if (bgColor != null) {
            applySubjectBackgroundColor(bgColor)
        } else {
            item.applyFilters()
        }
    }

    private fun selectPhotoItem(item: PhotoItemView) {
        photoItems.forEach { it.setSelectedState(it == item) }
        selectedItem = item
        seekBrightness.progress = (item.brightness + 100f).toInt().coerceIn(0, 200)
        tvBrightnessVal.text = item.brightness.toInt().toString()
        seekContrast.progress = ((item.contrast - 0.5f) * 100f).toInt().coerceIn(0, 100)
        seekSaturation.progress = (item.saturation * 100f).toInt().coerceIn(0, 200)
    }

    private fun updatePhotoItemDimensions(item: PhotoItemView, wMm: Float, hMm: Float) {
        item.widthMm = wMm
        item.heightMm = hMm
        val pxPerMm = a4Paper.width / 210f
        val lp = FrameLayout.LayoutParams(
            max(20, (wMm * pxPerMm).toInt()),
            max(20, (hMm * pxPerMm).toInt())
        )
        item.layoutParams = lp
    }

    private fun applyColorAdjustmentsToSelected() {
        selectedItem?.let { item ->
            item.brightness = (seekBrightness.progress - 100).toFloat()
            item.contrast = 0.5f + (seekContrast.progress / 100f)
            item.saturation = seekSaturation.progress / 100f
            item.applyFilters()
        }
    }

    private fun applySubjectBackgroundColor(targetColor: Int) {
        val item = selectedItem ?: return
        val src = item.originalBitmap
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundBitmap()
            .build()
        val segmenter = SubjectSegmentation.getClient(options)
        val inputImage = InputImage.fromBitmap(src, 0)

        segmenter.process(inputImage)
            .addOnSuccessListener { result ->
                val fg = result.foregroundBitmap
                if (fg != null) {
                    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(out)
                    canvas.drawColor(targetColor)
                    canvas.drawBitmap(fg, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    item.bgColor = targetColor
                    item.setProcessedBaseBitmap(out)
                    item.applyFilters()
                } else {
                    Toast.makeText(this, "Subjek tidak terdeteksi", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal memproses background: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun arrangeAutoGrid() {
        if (photoItems.isEmpty()) return
        val pxPerMm = a4Paper.width / 210f
        val marginPx = 8f * pxPerMm
        val gapPx = 3f * pxPerMm
        var curX = marginPx
        var curY = marginPx
        var maxRowH = 0f

        for (item in photoItems) {
            val wPx = item.widthMm * pxPerMm
            val hPx = item.heightMm * pxPerMm
            if (curX + wPx > a4Paper.width - marginPx) {
                curX = marginPx
                curY += maxRowH + gapPx
                maxRowH = 0f
            }
            item.x = curX
            item.y = curY
            curX += wPx + gapPx
            if (hPx > maxRowH) maxRowH = hPx
        }
    }

    private fun printOrExportPasFotoPdf() {
        if (photoItems.isEmpty()) {
            Toast.makeText(this, "Tambahkan foto terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        val dpi = if (spinnerDpi.selectedItemPosition == 1) 600 else 300
        val pageW = (8.2677f * dpi).toInt()
        val pageH = (11.6929f * dpi).toInt()
        val pxPerMm = pageW / 210f
        val scaleCanvasToPdf = pageW.toFloat() / a4Paper.width.toFloat()

        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint().apply {
            color = Color.parseColor("#888888")
            style = Paint.Style.STROKE
            strokeWidth = max(1f, dpi / 150f)
        }

        for (item in photoItems) {
            val left = item.x * scaleCanvasToPdf
            val top = item.y * scaleCanvasToPdf
            val right = left + (item.widthMm * pxPerMm)
            val bottom = top + (item.heightMm * pxPerMm)
            val destRect = RectF(left, top, right, bottom)
            item.getCurrentBitmap()?.let { bmp ->
                canvas.drawBitmap(bmp, null, destRect, paint)
                if (cbCutGuide.isChecked) {
                    canvas.drawRect(destRect, borderPaint)
                }
            }
        }
        pdfDoc.finishPage(page)

        val outFile = File(cacheDir, "PasFoto_AisyPrinting_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
        pdfDoc.close()

        printPdfFile(outFile, "Pas Foto A4 - Aisy Printing")
    }

    // =========================================================================
    // TAB 2: UNDANGAN F4 LANDSCAPE 2-IN-1 LOGIC
    // =========================================================================
    private fun setupUndanganTab() {
        val templates = arrayOf(
            "Template 1: Klasik Kop Keluarga Kiri",
            "Template 2: Kaligrafi Bismillah Tengah",
            "Template 3: Bingkai Kustom Galeri"
        )
        spinnerTemplateBingkai.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, templates)

        val categories = arrayOf(
            "1 Agenda (Tahlil / Haul / Syukuran)",
            "2 Agenda (Walimatul Ursy & Khitan)",
            "3 Agenda (Tahlil + Aqiqah + Khitan)"
        )
        spinnerKategoriUndangan.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)

        spinnerTemplateBingkai.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                boxKeluargaAtas.visibility = if (pos == 0) View.VISIBLE else View.GONE
                if (!isUpdatingUndangan) renderUndanganPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerKategoriUndangan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                boxSplitAgenda2.visibility = if (pos >= 1) View.VISIBLE else View.GONE
                boxSplitAgenda3.visibility = if (pos == 2) View.VISIBLE else View.GONE
                if (!isUpdatingUndangan) renderUndanganPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdatingUndangan) renderUndanganPreview()
            }
        }

        val fields = listOf(
            etUndKeluargaAtas, etUndJudulAcara, etUndPembuka, etUndNamaUtama,
            etUndSubAgenda2, etUndNama2, etUndAgenda3, etUndHari, etUndTanggal,
            etUndJam, etUndTempat1, etUndTempat2, etUndKeluargaBawah
        )
        fields.forEach { it.addTextChangedListener(watcher) }
        cbNoSumbangan.setOnCheckedChangeListener { _, _ -> if (!isUpdatingUndangan) renderUndanganPreview() }

        btnLoadCustomFrame.setOnClickListener { pickFrameLauncher.launch("image/*") }
        btnSaveProjectUndangan.setOnClickListener { saveUndanganProjectDialog() }
        btnOpenProjectUndangan.setOnClickListener { openUndanganProjectDialog() }
        btnPrintUndangan.setOnClickListener { printOrExportUndanganPdf() }
    }

    private fun renderUndanganF4Bitmap(dpi: Int): Bitmap {
        // F4 Landscape: 330mm x 215mm
        val widthPx = ((330f / 25.4f) * dpi).toInt()
        val heightPx = ((215f / 25.4f) * dpi).toInt()
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val halfW = widthPx / 2f
        val margin = widthPx * 0.025f

        for (side in 0..1) {
            val offsetX = side * halfW
            drawSingleInvitation(canvas, offsetX + margin, margin, halfW - 2 * margin, heightPx - 2 * margin)
        }

        // Garis potong tengah vertikal
        val cutPaint = Paint().apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = max(1f, dpi / 120f)
            pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        }
        canvas.drawLine(halfW, 0f, halfW, heightPx.toFloat(), cutPaint)
        return bmp
    }

    private fun drawSingleInvitation(canvas: Canvas, left: Float, top: Float, w: Float, h: Float) {
        val tplIndex = spinnerTemplateBingkai.selectedItemPosition
        val catIndex = spinnerKategoriUndangan.selectedItemPosition

        if (tplIndex == 2 && customFrameBitmap != null) {
            canvas.drawBitmap(customFrameBitmap!!, null, RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = w * 0.008f
            }
            val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = w * 0.003f
            }
            canvas.drawRect(left, top, left + w, top + h, outerPaint)
            val inset = w * 0.015f
            canvas.drawRect(left + inset, top + inset, left + w - inset, top + h - inset, innerPaint)
        }

        val padX = left + w * 0.06f
        val contentW = w * 0.88f
        var curY = top + h * 0.06f

        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val regularPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        // Header Kop
        if (tplIndex == 0) {
            boldPaint.textSize = h * 0.024f
            canvas.drawText(etUndKeluargaAtas.text.toString(), padX, curY + boldPaint.textSize, boldPaint)
            regularPaint.textSize = h * 0.020f
            canvas.drawText("Kepada Yth. Bapak / Saudara :", padX + contentW * 0.52f, curY + regularPaint.textSize, regularPaint)
            curY += h * 0.06f
            canvas.drawLine(padX, curY, padX + contentW, curY, regularPaint)
            curY += h * 0.025f
        } else {
            boldPaint.textSize = h * 0.032f
            boldPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ", left + w / 2f, curY + boldPaint.textSize, boldPaint)
            boldPaint.textAlign = Paint.Align.LEFT
            curY += h * 0.065f
        }

        // Judul Acara
        boldPaint.textSize = h * 0.034f
        boldPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(etUndJudulAcara.text.toString().uppercase(), left + w / 2f, curY + boldPaint.textSize, boldPaint)
        curY += h * 0.055f

        if (cbNoSumbangan.isChecked) {
            boldPaint.textSize = h * 0.020f
            canvas.drawText("TIDAK MENERIMA SUMBANGAN", left + w / 2f, curY + boldPaint.textSize, boldPaint)
            curY += h * 0.04f
        }
        boldPaint.textAlign = Paint.Align.LEFT

        // Kalimat Pembuka
        regularPaint.textSize = h * 0.021f
        curY = drawMultilineCentered(canvas, etUndPembuka.text.toString(), regularPaint, left + w / 2f, curY, contentW) + h * 0.025f

        // Nama Utama
        boldPaint.textSize = h * 0.032f
        boldPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(etUndNamaUtama.text.toString(), left + w / 2f, curY + boldPaint.textSize, boldPaint)
        curY += h * 0.055f

        // Split Agenda 2 & 3
        if (catIndex >= 1) {
            regularPaint.textSize = h * 0.020f
            regularPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(etUndSubAgenda2.text.toString(), left + w / 2f, curY + regularPaint.textSize, regularPaint)
            curY += h * 0.035f
            boldPaint.textSize = h * 0.028f
            canvas.drawText(etUndNama2.text.toString(), left + w / 2f, curY + boldPaint.textSize, boldPaint)
            curY += h * 0.05f
        }
        if (catIndex == 2) {
            regularPaint.textSize = h * 0.020f
            regularPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(etUndAgenda3.text.toString(), left + w / 2f, curY + regularPaint.textSize, regularPaint)
            curY += h * 0.045f
        }
        boldPaint.textAlign = Paint.Align.LEFT
        regularPaint.textAlign = Paint.Align.LEFT

        // Detail Waktu & Tempat
        regularPaint.textSize = h * 0.021f
        canvas.drawText("Yang Insya Allah akan dilaksanakan pada :", padX, curY + regularPaint.textSize, regularPaint)
        curY += h * 0.04f

        val labelX = padX + contentW * 0.08f
        val colonX = padX + contentW * 0.30f
        val valX = padX + contentW * 0.33f
        val lineStep = h * 0.034f

        val rows = listOf(
            Pair("Hari", etUndHari.text.toString()),
            Pair("Tanggal", etUndTanggal.text.toString()),
            Pair("Jam", etUndJam.text.toString()),
            Pair("Tempat", etUndTempat1.text.toString()),
            Pair("", etUndTempat2.text.toString())
        )
        for ((k, v) in rows) {
            if (k.isNotEmpty()) {
                canvas.drawText(k, labelX, curY + regularPaint.textSize, regularPaint)
                canvas.drawText(":", colonX, curY + regularPaint.textSize, regularPaint)
            }
            boldPaint.textSize = h * 0.021f
            canvas.drawText(v, valX, curY + boldPaint.textSize, boldPaint)
            curY += lineStep
        }

        curY += h * 0.015f
        regularPaint.textSize = h * 0.020f
        canvas.drawText("Merupakan suatu kehormatan bagi kami apabila Bapak/Saudara berkenan hadir.", padX, curY + regularPaint.textSize, regularPaint)
        curY += h * 0.045f

        // Hormat Kami Bawah
        regularPaint.textAlign = Paint.Align.CENTER
        boldPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Hormat Kami,", left + w / 2f, curY + regularPaint.textSize, regularPaint)
        curY += h * 0.04f
        boldPaint.textSize = h * 0.024f
        canvas.drawText(etUndKeluargaBawah.text.toString(), left + w / 2f, curY + boldPaint.textSize, boldPaint)
    }

    private fun drawMultilineCentered(canvas: Canvas, text: String, paint: TextPaint, centerX: Float, startY: Float, maxW: Float): Float {
        var y = startY
        val lines = text.split("
")
        paint.textAlign = Paint.Align.CENTER
        for (line in lines) {
            canvas.drawText(line, centerX, y + paint.textSize, paint)
            y += paint.textSize * 1.3f
        }
        paint.textAlign = Paint.Align.LEFT
        return y
    }

    private fun renderUndanganPreview() {
        val previewBmp = renderUndanganF4Bitmap(120)
        ivPreviewUndangan.setImageBitmap(previewBmp)
    }

    private fun saveUndanganProjectDialog() {
        val input = EditText(this).apply { hint = "Nama proyek undangan" }
        AlertDialog.Builder(this)
            .setTitle("Simpan Proyek Undangan")
            .setView(input)
            .setPositiveButton("SIMPAN") { _, _ ->
                val name = input.text.toString().trim().ifEmpty { "Undangan_${System.currentTimeMillis()}" }
                val json = JSONObject().apply {
                    put("template", spinnerTemplateBingkai.selectedItemPosition)
                    put("kategori", spinnerKategoriUndangan.selectedItemPosition)
                    put("kelAtas", etUndKeluargaAtas.text.toString())
                    put("judul", etUndJudulAcara.text.toString())
                    put("noSumbangan", cbNoSumbangan.isChecked)
                    put("pembuka", etUndPembuka.text.toString())
                    put("nama1", etUndNamaUtama.text.toString())
                    put("sub2", etUndSubAgenda2.text.toString())
                    put("nama2", etUndNama2.text.toString())
                    put("agenda3", etUndAgenda3.text.toString())
                    put("hari", etUndHari.text.toString())
                    put("tanggal", etUndTanggal.text.toString())
                    put("jam", etUndJam.text.toString())
                    put("tempat1", etUndTempat1.text.toString())
                    put("tempat2", etUndTempat2.text.toString())
                    put("kelBawah", etUndKeluargaBawah.text.toString())
                }
                val dir = File(filesDir, "undangan_projects").apply { mkdirs() }
                File(dir, "$name.json").writeText(json.toString())
                Toast.makeText(this, "Proyek '$name' tersimpan", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("BATAL", null)
            .show()
    }

    private fun openUndanganProjectDialog() {
        val dir = File(filesDir, "undangan_projects")
        val files = dir.listFiles()?.filter { it.extension == "json" } ?: emptyList()
        if (files.isEmpty()) {
            Toast.makeText(this, "Belum ada proyek tersimpan", Toast.LENGTH_SHORT).show()
            return
        }
        val names = files.map { it.nameWithoutExtension }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih Proyek Undangan")
            .setItems(names) { _, which ->
                val json = JSONObject(files[which].readText())
                isUpdatingUndangan = true
                spinnerTemplateBingkai.setSelection(json.optInt("template", 0))
                spinnerKategoriUndangan.setSelection(json.optInt("kategori", 0))
                etUndKeluargaAtas.setText(json.optString("kelAtas"))
                etUndJudulAcara.setText(json.optString("judul"))
                cbNoSumbangan.isChecked = json.optBoolean("noSumbangan", true)
                etUndPembuka.setText(json.optString("pembuka"))
                etUndNamaUtama.setText(json.optString("nama1"))
                etUndSubAgenda2.setText(json.optString("sub2"))
                etUndNama2.setText(json.optString("nama2"))
                etUndAgenda3.setText(json.optString("agenda3"))
                etUndHari.setText(json.optString("hari"))
                etUndTanggal.setText(json.optString("tanggal"))
                etUndJam.setText(json.optString("jam"))
                etUndTempat1.setText(json.optString("tempat1"))
                etUndTempat2.setText(json.optString("tempat2"))
                etUndKeluargaBawah.setText(json.optString("kelBawah"))
                isUpdatingUndangan = false
                renderUndanganPreview()
            }
            .show()
    }

    private fun printOrExportUndanganPdf() {
        val fullBmp = renderUndanganF4Bitmap(300)
        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(fullBmp.width, fullBmp.height, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        page.canvas.drawBitmap(fullBmp, 0f, 0f, null)
        pdfDoc.finishPage(page)

        val outFile = File(cacheDir, "Undangan_F4_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
        pdfDoc.close()
        printPdfFile(outFile, "Undangan F4 2-in-1 - Aisy Printing")
    }

    // =========================================================================
    // TAB 3: SCAN DOKUMEN ML KIT & EDITOR PDF LOGIC
    // =========================================================================
    private fun setupScanTab() {
        spinnerScanPaperSize.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arrayOf("A4 (210x297)", "F4 (215x330)"))
        spinnerScanFilter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arrayOf("Asli", "Dokumen Tajam", "Hitam Putih"))
        spinnerScanFitMode.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arrayOf("Fit Margin", "Full Page"))

        spinnerScanFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) = updateScanPreview()
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnStartMlKitScan.setOnClickListener { startMlKitDocumentScanner() }
        btnImportScanGallery.setOnClickListener { pickScanGalleryLauncher.launch("image/*") }
        btnImportPdfToScan.setOnClickListener { pickPdfImportLauncher.launch(arrayOf("application/pdf")) }

        btnPrevScanPage.setOnClickListener {
            if (currentScanPageIndex > 0) {
                currentScanPageIndex--
                updateScanPreview()
            }
        }
        btnNextScanPage.setOnClickListener {
            if (currentScanPageIndex < scannedPages.size - 1) {
                currentScanPageIndex++
                updateScanPreview()
            }
        }

        btnScanRotateLeft.setOnClickListener { rotateCurrentScanPage(-90f) }
        btnScanRotateRight.setOnClickListener { rotateCurrentScanPage(90f) }

        btnMovePageUp.setOnClickListener {
            if (currentScanPageIndex > 0) {
                val tmp = scannedPages[currentScanPageIndex]
                scannedPages[currentScanPageIndex] = scannedPages[currentScanPageIndex - 1]
                scannedPages[currentScanPageIndex - 1] = tmp
                currentScanPageIndex--
                updateScanPreview()
            }
        }

        btnMovePageDown.setOnClickListener {
            if (currentScanPageIndex >= 0 && currentScanPageIndex < scannedPages.size - 1) {
                val tmp = scannedPages[currentScanPageIndex]
                scannedPages[currentScanPageIndex] = scannedPages[currentScanPageIndex + 1]
                scannedPages[currentScanPageIndex + 1] = tmp
                currentScanPageIndex++
                updateScanPreview()
            }
        }

        btnDeleteScanPage.setOnClickListener {
            if (currentScanPageIndex in scannedPages.indices) {
                scannedPages.removeAt(currentScanPageIndex)
                if (scannedPages.isEmpty()) currentScanPageIndex = -1
                else if (currentScanPageIndex >= scannedPages.size) currentScanPageIndex = scannedPages.size - 1
                updateScanPreview()
            }
        }

        btnSaveProjectScan.setOnClickListener { saveScanProject() }
        btnLoadProjectScan.setOnClickListener { loadScanProject() }
        btnSplitPdfScan.setOnClickListener { splitScanPdfDialog() }
        btnPrintScanDoc.setOnClickListener { exportAndPrintScanPdf(scannedPages) }
    }

    private fun startMlKitDocumentScanner() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        val scanner = GmsDocumentScanning.getClient(options)
        scanner.getStartScanIntent(this)
            .addOnSuccessListener { intentSender ->
                mlKitScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                Toast.makeText(this, "ML Kit Scanner gagal: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun importPdfPages(uri: Uri) {
        try {
            val pfd = contentResolver.openFileDescriptor(uri, "r") ?: return
            val renderer = PdfRenderer(pfd)
            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                scannedPages.add(bmp)
                page.close()
            }
            renderer.close()
            pfd.close()
            if (scannedPages.isNotEmpty()) {
                currentScanPageIndex = scannedPages.size - 1
                updateScanPreview()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membuka PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun rotateCurrentScanPage(degrees: Float) {
        if (currentScanPageIndex !in scannedPages.indices) return
        val src = scannedPages[currentScanPageIndex]
        val matrix = Matrix().apply { postRotate(degrees) }
        scannedPages[currentScanPageIndex] = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        updateScanPreview()
    }

    private fun applyScanFilter(src: Bitmap): Bitmap {
        val mode = spinnerScanFilter.selectedItemPosition
        if (mode == 0) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = ColorMatrix()
        if (mode == 1) {
            // Dokumen Tajam (Kontras tinggi)
            val c = 1.45f
            val t = (-0.5f * c + 0.5f) * 255f
            cm.set(floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            ))
        } else {
            // Hitam Putih
            cm.setSaturation(0f)
            val c = 1.6f
            val t = (-0.5f * c + 0.5f) * 255f
            val contrastCm = ColorMatrix(floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            ))
            cm.postConcat(contrastCm)
        }
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun updateScanPreview() {
        if (scannedPages.isEmpty() || currentScanPageIndex !in scannedPages.indices) {
            tvScanPageIndicator.text = "Belum ada halaman (0 / 0)"
            ivPreviewScan.setImageBitmap(null)
            return
        }
        tvScanPageIndicator.text = "Halaman ${currentScanPageIndex + 1} / ${scannedPages.size}"
        ivPreviewScan.setImageBitmap(applyScanFilter(scannedPages[currentScanPageIndex]))
    }

    private fun saveScanProject() {
        if (scannedPages.isEmpty()) return
        val dir = File(filesDir, "scan_project_autosave").apply {
            deleteRecursively()
            mkdirs()
        }
        scannedPages.forEachIndexed { idx, bmp ->
            FileOutputStream(File(dir, "page_$idx.jpg")).use {
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, it)
            }
        }
        Toast.makeText(this, "${scannedPages.size} halaman tersimpan", Toast.LENGTH_SHORT).show()
    }

    private fun loadScanProject() {
        val dir = File(filesDir, "scan_project_autosave")
        val files = dir.listFiles()?.sortedBy { it.name } ?: emptyList()
        if (files.isEmpty()) {
            Toast.makeText(this, "Tidak ada proyek scan tersimpan", Toast.LENGTH_SHORT).show()
            return
        }
        scannedPages.clear()
        for (f in files) {
            BitmapFactory.decodeFile(f.absolutePath)?.let { scannedPages.add(it) }
        }
        currentScanPageIndex = if (scannedPages.isNotEmpty()) 0 else -1
        updateScanPreview()
    }

    private fun splitScanPdfDialog() {
        if (scannedPages.size < 2) {
            Toast.makeText(this, "Minimal 2 halaman untuk Split PDF", Toast.LENGTH_SHORT).show()
            return
        }
        val input = EditText(this).apply { hint = "Contoh: 1-2 (rentang halaman)" }
        AlertDialog.Builder(this)
            .setTitle("Split / Ekstrak Halaman PDF")
            .setView(input)
            .setPositiveButton("EKSPOR") { _, _ ->
                val parts = input.text.toString().split("-")
                val start = (parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 1).coerceIn(1, scannedPages.size)
                val end = (parts.getOrNull(1)?.trim()?.toIntOrNull() ?: start).coerceIn(start, scannedPages.size)
                val subset = scannedPages.subList(start - 1, end).toList()
                exportAndPrintScanPdf(subset)
            }
            .setNegativeButton("BATAL", null)
            .show()
    }

    private fun exportAndPrintScanPdf(pages: List<Bitmap>) {
        if (pages.isEmpty()) {
            Toast.makeText(this, "Belum ada halaman dokumen", Toast.LENGTH_SHORT).show()
            return
        }
        val isF4 = spinnerScanPaperSize.selectedItemPosition == 1
        val pageW = if (isF4) 1270 else 1240
        val pageH = if (isF4) 1949 else 1754
        val isFullPage = spinnerScanFitMode.selectedItemPosition == 1
        val margin = if (isFullPage) 0f else 48f

        val pdfDoc = PdfDocument()
        pages.forEachIndexed { idx, rawBmp ->
            val bmp = applyScanFilter(rawBmp)
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val availW = pageW - 2 * margin
            val availH = pageH - 2 * margin
            val scale = min(availW / bmp.width, availH / bmp.height)
            val drawW = bmp.width * scale
            val drawH = bmp.height * scale
            val left = (pageW - drawW) / 2f
            val top = (pageH - drawH) / 2f
            canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
            pdfDoc.finishPage(page)
        }

        val outFile = File(cacheDir, "ScanDokumen_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
        pdfDoc.close()
        printPdfFile(outFile, "Dokumen Scan - Aisy Printing")
    }

    // =========================================================================
    // HELPER: LOAD BITMAP & ANDROID PRINT FRAMEWORK
    // =========================================================================
    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        return try {
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun printPdfFile(pdfFile: File, jobName: String) {
        val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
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
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    pdfFile.inputStream().use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}

// =============================================================================
// CUSTOM VIEW: INTERACTIVE CROP VIEW UNTUK PAS FOTO
// =============================================================================
class InteractiveCropView(
    context: Context,
    private val sourceBitmap: Bitmap,
    private val targetAspectRatio: Float
) : View(context) {

    private val cropRect = RectF()
    private val imageRect = RectF()
    private val paintDim = Paint().apply { color = Color.parseColor("#99000000") }
    private val paintBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D4AF37")
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    private var lastX = 0f
    private var lastY = 0f
    private var activeCorner = -1 // 0: move, 1: TL, 2: TR, 3: BL, 4: BR

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (w * 0.9f).toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val scale = min(w.toFloat() / sourceBitmap.width, h.toFloat() / sourceBitmap.height)
        val drawW = sourceBitmap.width * scale
        val drawH = sourceBitmap.height * scale
        val left = (w - drawW) / 2f
        val top = (h - drawH) / 2f
        imageRect.set(left, top, left + drawW, top + drawH)

        var cw = drawW * 0.65f
        var ch = cw / targetAspectRatio
        if (ch > drawH * 0.8f) {
            ch = drawH * 0.8f
            cw = ch * targetAspectRatio
        }
        val cx = imageRect.centerX()
        val cy = imageRect.centerY()
        cropRect.set(cx - cw / 2f, cy - ch / 2f, cx + cw / 2f, cy + ch / 2f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawBitmap(sourceBitmap, null, imageRect, null)
        canvas.drawRect(imageRect.left, imageRect.top, imageRect.right, cropRect.top, paintDim)
        canvas.drawRect(imageRect.left, cropRect.bottom, imageRect.right, imageRect.bottom, paintDim)
        canvas.drawRect(imageRect.left, cropRect.top, cropRect.left, cropRect.bottom, paintDim)
        canvas.drawRect(cropRect.right, cropRect.top, imageRect.right, cropRect.bottom, paintDim)
        canvas.drawRect(cropRect, paintBorder)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        val tol = 55f
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                lastX = x
                lastY = y
                activeCorner = when {
                    Math.hypot((x - cropRect.right).toDouble(), (y - cropRect.bottom).toDouble()) < tol -> 4
                    Math.hypot((x - cropRect.left).toDouble(), (y - cropRect.top).toDouble()) < tol -> 1
                    cropRect.contains(x, y) -> 0
                    else -> -1
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = x - lastX
                val dy = y - lastY
                if (activeCorner == 0) {
                    val newL = (cropRect.left + dx).coerceIn(imageRect.left, imageRect.right - cropRect.width())
                    val newT = (cropRect.top + dy).coerceIn(imageRect.top, imageRect.bottom - cropRect.height())
                    cropRect.offsetTo(newL, newT)
                } else if (activeCorner == 4) {
                    val newW = (cropRect.width() + dx).coerceIn(60f, imageRect.right - cropRect.left)
                    val newH = newW / targetAspectRatio
                    if (cropRect.top + newH <= imageRect.bottom) {
                        cropRect.right = cropRect.left + newW
                        cropRect.bottom = cropRect.top + newH
                    }
                }
                lastX = x
                lastY = y
                invalidate()
            }
        }
        return true
    }

    fun getCroppedBitmap(): Bitmap {
        val scaleX = sourceBitmap.width / imageRect.width()
        val scaleY = sourceBitmap.height / imageRect.height()
        val l = ((cropRect.left - imageRect.left) * scaleX).toInt().coerceIn(0, sourceBitmap.width - 1)
        val t = ((cropRect.top - imageRect.top) * scaleY).toInt().coerceIn(0, sourceBitmap.height - 1)
        val w = (cropRect.width() * scaleX).toInt().coerceIn(1, sourceBitmap.width - l)
        val h = (cropRect.height() * scaleY).toInt().coerceIn(1, sourceBitmap.height - t)
        return Bitmap.createBitmap(sourceBitmap, l, t, w, h)
    }
}
