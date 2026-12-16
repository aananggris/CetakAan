package com.aan.cetakaan

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null,
    defStyleAttr: Int = 0
) : androidx.appcompat.widget.AppCompatImageView(context, attrs, defStyleAttr) {

    private val viewMatrix = Matrix()
    private val savedMatrix = Matrix()
    private var mode = NONE
    private val startPt = PointF()
    private val midPt = PointF()
    private var oldDist = 1f
    private var currentScale = 1f
    private val minScale = 1f
    private val maxScale = 5f
    private var initialized = false

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val factor = detector.scaleFactor
            val targetScale = (currentScale * factor).coerceIn(minScale, maxScale)
            val actualFactor = targetScale / currentScale
            currentScale = targetScale
            viewMatrix.postScale(actualFactor, actualFactor, detector.focusX, detector.focusY)
            fixTranslation()
            imageMatrix = viewMatrix
            return true
        }
    })

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            resetZoom()
            return true
        }
    })

    init {
        scaleType = ScaleType.MATRIX
        setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            scaleDetector.onTouchEvent(event)

            when (event.action and MotionEvent.ACTION_MASK) {
                MotionEvent.ACTION_DOWN -> {
                    savedMatrix.set(viewMatrix)
                    startPt.set(event.x, event.y)
                    mode = if (currentScale > 1.01f) DRAG else NONE
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    oldDist = spacing(event)
                    if (oldDist > 10f) {
                        savedMatrix.set(viewMatrix)
                        midPoint(midPt, event)
                        mode = ZOOM
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    if (mode == DRAG && currentScale > 1.01f) {
                        viewMatrix.set(savedMatrix)
                        val dx = event.x - startPt.x
                        val dy = event.y - startPt.y
                        viewMatrix.postTranslate(dx, dy)
                        fixTranslation()
                        imageMatrix = viewMatrix
                    } else if (mode == ZOOM && event.pointerCount >= 2) {
                        val newDist = spacing(event)
                        if (newDist > 10f) {
                            viewMatrix.set(savedMatrix)
                            val scaleFactor = newDist / oldDist
                            val targetScale = (currentScale * scaleFactor).coerceIn(minScale, maxScale)
                            val actualFactor = targetScale / currentScale
                            currentScale = targetScale
                            viewMatrix.postScale(actualFactor, actualFactor, midPt.x, midPt.y)
                            fixTranslation()
                            imageMatrix = viewMatrix
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> mode = NONE
            }
            true
        }
    }

    override fun setImageBitmap(bm: Bitmap?) {
        super.setImageBitmap(bm)
        post { fitToView() }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) fitToView()
    }

    fun resetZoom() {
        fitToView()
    }

    private fun fitToView() {
        val d = drawable ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val imgW = d.intrinsicWidth.toFloat()
        val imgH = d.intrinsicHeight.toFloat()
        if (viewW <= 0f || viewH <= 0f || imgW <= 0f || imgH <= 0f) return

        val scale = min(viewW / imgW, viewH / imgH)
        val dx = (viewW - imgW * scale) * 0.5f
        val dy = (viewH - imgH * scale) * 0.5f

        viewMatrix.reset()
        viewMatrix.postScale(scale, scale)
        viewMatrix.postTranslate(dx, dy)
        currentScale = 1f
        initialized = true
        imageMatrix = viewMatrix
    }

    private fun fixTranslation() {
        val d = drawable ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val imgW = d.intrinsicWidth.toFloat()
        val imgH = d.intrinsicHeight.toFloat()
        if (viewW <= 0f || viewH <= 0f || imgW <= 0f || imgH <= 0f) return

        val baseScale = min(viewW / imgW, viewH / imgH)
        val totalScale = baseScale * currentScale
        val scaledW = imgW * totalScale
        val scaledH = imgH * totalScale

        val vals = FloatArray(9)
        viewMatrix.getValues(vals)
        var transX = vals[Matrix.MTRANS_X]
        var transY = vals[Matrix.MTRANS_Y]

        transX = if (scaledW <= viewW) (viewW - scaledW) * 0.5f else transX.coerceIn(viewW - scaledW, 0f)
        transY = if (scaledH <= viewH) (viewH - scaledH) * 0.5f else transY.coerceIn(viewH - scaledH, 0f)

        vals[Matrix.MTRANS_X] = transX
        vals[Matrix.MTRANS_Y] = transY
        viewMatrix.setValues(vals)
    }

    private fun spacing(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        val x = event.getX(0) - event.getX(1)
        val y = event.getY(0) - event.getY(1)
        return kotlin.math.sqrt((x * x + y * y).toDouble()).toFloat()
    }

    private fun midPoint(point: PointF, event: MotionEvent) {
        if (event.pointerCount < 2) return
        val x = event.getX(0) + event.getX(1)
        val y = event.getY(0) + event.getY(1)
        point.set(x / 2f, y / 2f)
    }

    companion object {
        private const val NONE = 0
        private const val DRAG = 1
        private const val ZOOM = 2
    }
}

class MainActivity : AppCompatActivity() {

    enum class PhotoSizeType(val widthCm: Float, val heightCm: Float, val label: String) {
        SIZE_2X3(2.0f, 3.0f, "2x3"),
        SIZE_3X4(3.0f, 4.0f, "3x4"),
        SIZE_4X6(4.0f, 6.0f, "4x6")
    }

    enum class BgMode {
        ORIGINAL, RED, BLUE
    }

    enum class ScanFilterType(val label: String) {
        ORIGINAL("Asli Warna"),
        BW_DOC("Hitam Putih"),
        GRAY_DOC("Abu Dokumen"),
        BRIGHT_DOC("Terang Jelas")
    }

    enum class ScanFitMode(val label: String) {
        FIT_CENTER("Pas Kertas"),
        FILL_CROP("Penuh Kertas")
    }

    data class PhotoItem(
        val id: Long,
        val originalBitmap: Bitmap,
        var segmentedForeground: Bitmap? = null,
        var sizeType: PhotoSizeType = PhotoSizeType.SIZE_3X4,
        var bgMode: BgMode = BgMode.ORIGINAL,
        var xRatio: Float = 0.08f,
        var yRatio: Float = 0.06f,
        var brightness: Int = 0,
        var contrast: Int = 0,
        var saturation: Int = 100
    )

    data class ScanPageItem(
        val id: Long,
        var sourceBitmap: Bitmap,
        var filterType: ScanFilterType = ScanFilterType.ORIGINAL,
        var fitMode: ScanFitMode = ScanFitMode.FIT_CENTER,
        var paperSize: String = "A4"
    )

    private lateinit var btnTabPhoto: Button
    private lateinit var btnTabUndangan: Button
    private lateinit var btnTabScan: Button
    private lateinit var layoutTabPhoto: LinearLayout
    private lateinit var layoutTabUndangan: LinearLayout
    private lateinit var layoutTabScan: LinearLayout

    // Splash Intro Overlay (2 detik)
    private lateinit var splashOverlay: FrameLayout
    private lateinit var ivSplashLogo: ImageView
    private lateinit var tvSplashTitle: TextView
    private lateinit var tvSplashSubtitle: TextView

    // Tab 1: Pas Foto A4
    private lateinit var canvasContainer: FrameLayout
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

    // Tab 2: Undangan F4 2-in-1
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
    private var isUpdatingUndanganFields = false

    // Tab 3: Scan Dokumen & Editor PDF
    private lateinit var btnPrevScanPage: Button
    private lateinit var btnNextScanPage: Button
    private lateinit var tvScanPageIndicator: TextView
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

    private val photoItems = mutableListOf<PhotoItem>()
    private var selectedPhotoId: Long? = null
    private var nextPhotoId = 1L
    private var isUpdatingControls = false

    private val scanPages = mutableListOf<ScanPageItem>()
    private var currentScanIndex = -1
    private var nextScanId = 1L
    private var isUpdatingScanControls = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private var splashRunnable: Runnable? = null

    private val selfSegmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        Segmentation.getClient(options)
    }

    private var cameraTempUri: Uri? = null

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            handleSelectedPhotoUri(uri)
        }
    }

    private val takeCameraPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val uri = cameraTempUri ?: return@registerForActivityResult
            handleSelectedPhotoUri(uri)
        }
    }

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
        else Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show()
    }

    private val pickCustomFrameLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeSampledBitmap(uri, 1600, 2200)
            if (bmp != null) {
                customFrameBitmap = bmp
                if (spinnerTemplateBingkai.selectedItemPosition != 2) {
                    spinnerTemplateBingkai.setSelection(2)
                } else {
                    renderUndanganPreview()
                }
                Toast.makeText(this, "Bingkai kustom dimuat", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Gagal memuat gambar bingkai", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickScanGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            var added = 0
            for (uri in uris) {
                val bmp = decodeSampledBitmap(uri, 1600, 2200)
                if (bmp != null) {
                    val paper = if (spinnerScanPaperSize.selectedItemPosition == 1) "F4" else "A4"
                    scanPages.add(ScanPageItem(nextScanId++, bmp, paperSize = paper))
                    added++
                }
            }
            if (added > 0) {
                currentScanIndex = scanPages.size - 1
                updateScanUi()
                Toast.makeText(this, "$added halaman ditambahkan dari galeri", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickPdfForScanLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            importPdfPages(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupSplashIntro()
        setupTabs()
        setupPhotoTab()
        setupUndanganTab()
        setupScanTab()

        a4Paper.post {
            updateA4PaperDimensions()
            renderA4Canvas()
        }
        ivPreviewUndangan.post {
            renderUndanganPreview()
        }
        updateScanUi()
    }

    override fun onDestroy() {
        splashRunnable?.let { mainHandler.removeCallbacks(it) }
        super.onDestroy()
    }

    private fun initViews() {
        splashOverlay = findViewById(R.id.splashOverlay)
        ivSplashLogo = findViewById(R.id.ivSplashLogo)
        tvSplashTitle = findViewById(R.id.tvSplashTitle)
        tvSplashSubtitle = findViewById(R.id.tvSplashSubtitle)

        btnTabPhoto = findViewById(R.id.btnTabPhoto)
        btnTabUndangan = findViewById(R.id.btnTabUndangan)
        btnTabScan = findViewById(R.id.btnTabScan)
        layoutTabPhoto = findViewById(R.id.layoutTabPhoto)
        layoutTabUndangan = findViewById(R.id.layoutTabUndangan)
        layoutTabScan = findViewById(R.id.layoutTabScan)

        // Pas Foto
        canvasContainer = findViewById(R.id.canvasContainer)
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

        // Undangan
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

        // Scan & PDF
        btnPrevScanPage = findViewById(R.id.btnPrevScanPage)
        btnNextScanPage = findViewById(R.id.btnNextScanPage)
        tvScanPageIndicator = findViewById(R.id.tvScanPageIndicator)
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

    private fun setupSplashIntro() {
        splashOverlay.visibility = View.VISIBLE
        splashOverlay.alpha = 1f
        ivSplashLogo.alpha = 0f
        tvSplashTitle.alpha = 0f
        tvSplashSubtitle.alpha = 0f

        ivSplashLogo.scaleX = 0.85f
        ivSplashLogo.scaleY = 0.85f

        val logoAlpha = ObjectAnimator.ofFloat(ivSplashLogo, View.ALPHA, 0f, 1f).apply {
            duration = 350L
            interpolator = AccelerateDecelerateInterpolator()
        }
        val logoScaleX = ObjectAnimator.ofFloat(ivSplashLogo, View.SCALE_X, 0.85f, 1f).apply {
            duration = 350L
            interpolator = AccelerateDecelerateInterpolator()
        }
        val logoScaleY = ObjectAnimator.ofFloat(ivSplashLogo, View.SCALE_Y, 0.85f, 1f).apply {
            duration = 350L
            interpolator = AccelerateDecelerateInterpolator()
        }
        val titleAlpha = ObjectAnimator.ofFloat(tvSplashTitle, View.ALPHA, 0f, 1f).apply {
            duration = 300L
            startDelay = 120L
        }
        val subAlpha = ObjectAnimator.ofFloat(tvSplashSubtitle, View.ALPHA, 0f, 1f).apply {
            duration = 300L
            startDelay = 200L
        }

        AnimatorSet().apply {
            playTogether(logoAlpha, logoScaleX, logoScaleY, titleAlpha, subAlpha)
            start()
        }

        val runnable = Runnable {
            splashOverlay.animate()
                .alpha(0f)
                .setDuration(250L)
                .withEndAction {
                    splashOverlay.visibility = View.GONE
                }
                .start()
        }
        splashRunnable = runnable
        mainHandler.postDelayed(runnable, 2000L)
    }

    private fun setupTabs() {
        btnTabPhoto.setOnClickListener { switchTab(0) }
        btnTabUndangan.setOnClickListener { switchTab(1) }
        btnTabScan.setOnClickListener { switchTab(2) }
    }

    private fun switchTab(tabIndex: Int) {
        layoutTabPhoto.visibility = if (tabIndex == 0) View.VISIBLE else View.GONE
        layoutTabUndangan.visibility = if (tabIndex == 1) View.VISIBLE else View.GONE
        layoutTabScan.visibility = if (tabIndex == 2) View.VISIBLE else View.GONE

        btnTabPhoto.setBackgroundResource(if (tabIndex == 0) R.drawable.bg_btn_gold else R.drawable.bg_btn_outline_dark)
        btnTabPhoto.setTextColor(Color.parseColor(if (tabIndex == 0) "#111111" else "#E9ECEF"))

        btnTabUndangan.setBackgroundResource(if (tabIndex == 1) R.drawable.bg_btn_gold else R.drawable.bg_btn_outline_dark)
        btnTabUndangan.setTextColor(Color.parseColor(if (tabIndex == 1) "#111111" else "#E9ECEF"))

        btnTabScan.setBackgroundResource(if (tabIndex == 2) R.drawable.bg_btn_gold else R.drawable.bg_btn_outline_dark)
        btnTabScan.setTextColor(Color.parseColor(if (tabIndex == 2) "#111111" else "#E9ECEF"))

        if (tabIndex == 0) {
            a4Paper.post {
                updateA4PaperDimensions()
                renderA4Canvas()
            }
        } else if (tabIndex == 1) {
            ivPreviewUndangan.post {
                renderUndanganPreview()
            }
        } else if (tabIndex == 2) {
            updateScanUi()
        }
    }

    // =====================================================================
    // TAB 1: PAS FOTO A4
    // =====================================================================
    private fun setupPhotoTab() {
        val dpiOptions = listOf("300 DPI", "600 DPI", "150 DPI")
        val dpiAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, dpiOptions).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerDpi.adapter = dpiAdapter
        spinnerDpi.setSelection(0)

        rgSize.setOnCheckedChangeListener { _, checkedId ->
            if (isUpdatingControls) return@setOnCheckedChangeListener
            val item = getSelectedPhoto() ?: return@setOnCheckedChangeListener
            item.sizeType = when (checkedId) {
                R.id.rb2x3 -> PhotoSizeType.SIZE_2X3
                R.id.rb4x6 -> PhotoSizeType.SIZE_4X6
                else -> PhotoSizeType.SIZE_3X4
            }
            renderA4Canvas()
        }

        btnAddPhoto.setOnClickListener { showPhotoSourceDialog() }
        btnBgRed.setOnClickListener { applyBgModeToSelected(BgMode.RED) }
        btnBgBlue.setOnClickListener { applyBgModeToSelected(BgMode.BLUE) }
        btnBgReset.setOnClickListener { applyBgModeToSelected(BgMode.ORIGINAL) }

        btnDuplicate.setOnClickListener {
            val current = getSelectedPhoto()
            if (current == null) {
                Toast.makeText(this, "Pilih foto dulu di kanvas", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val copy = PhotoItem(
                id = nextPhotoId++,
                originalBitmap = current.originalBitmap,
                segmentedForeground = current.segmentedForeground,
                sizeType = current.sizeType,
                bgMode = current.bgMode,
                xRatio = (current.xRatio + 0.05f).coerceAtMost(0.8f),
                yRatio = (current.yRatio + 0.05f).coerceAtMost(0.8f),
                brightness = current.brightness,
                contrast = current.contrast,
                saturation = current.saturation
            )
            photoItems.add(copy)
            selectedPhotoId = copy.id
            syncControlsWithSelectedPhoto()
            renderA4Canvas()
        }

        btnAutoGrid.setOnClickListener {
            if (photoItems.isEmpty()) {
                Toast.makeText(this, "Tambahkan minimal 1 foto dulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            autoArrangeGrid()
            renderA4Canvas()
        }

        btnDelete.setOnClickListener {
            val current = getSelectedPhoto()
            if (current == null) {
                Toast.makeText(this, "Tidak ada foto terpilih", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            photoItems.removeAll { it.id == current.id }
            selectedPhotoId = photoItems.lastOrNull()?.id
            syncControlsWithSelectedPhoto()
            renderA4Canvas()
        }

        seekBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = progress - 100
                tvBrightnessVal.text = value.toString()
                if (isUpdatingControls || !fromUser) return
                getSelectedPhoto()?.brightness = value
                renderA4Canvas()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekContrast.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (isUpdatingControls || !fromUser) return
                getSelectedPhoto()?.contrast = progress - 50
                renderA4Canvas()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekSaturation.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (isUpdatingControls || !fromUser) return
                getSelectedPhoto()?.saturation = progress
                renderA4Canvas()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        cbCutGuide.setOnCheckedChangeListener { _, _ -> renderA4Canvas() }
        btnPrint.setOnClickListener { exportAndPrintA4() }
    }

    private fun showPhotoSourceDialog() {
        val options = arrayOf("Ambil dari Galeri", "Ambil Foto Kamera")
        AlertDialog.Builder(this)
            .setTitle("Tambah Pas Foto")
            .setItems(options) { _, which ->
                if (which == 0) {
                    val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    pickPhotoLauncher.launch(intent)
                } else {
                    checkCameraPermissionAndOpen()
                }
            }
            .show()
    }

    private fun checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCameraCapture() {
        val photoFile = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", photoFile)
        cameraTempUri = uri
        takeCameraPhotoLauncher.launch(uri)
    }

    private fun handleSelectedPhotoUri(uri: Uri) {
        val bmp = decodeSampledBitmap(uri, 1200, 1600)
        if (bmp == null) {
            Toast.makeText(this, "Gagal membaca gambar", Toast.LENGTH_SHORT).show()
            return
        }
        val sizeType = when (rgSize.checkedRadioButtonId) {
            R.id.rb2x3 -> PhotoSizeType.SIZE_2X3
            R.id.rb4x6 -> PhotoSizeType.SIZE_4X6
            else -> PhotoSizeType.SIZE_3X4
        }
        val item = PhotoItem(
            id = nextPhotoId++,
            originalBitmap = bmp,
            sizeType = sizeType
        )
        photoItems.add(item)
        selectedPhotoId = item.id
        syncControlsWithSelectedPhoto()
        renderA4Canvas()
    }

    private fun applyBgModeToSelected(mode: BgMode) {
        val item = getSelectedPhoto()
        if (item == null) {
            Toast.makeText(this, "Pilih foto dulu di kanvas", Toast.LENGTH_SHORT).show()
            return
        }
        if (mode == BgMode.ORIGINAL) {
            item.bgMode = BgMode.ORIGINAL
            renderA4Canvas()
            return
        }
        if (item.segmentedForeground != null) {
            item.bgMode = mode
            renderA4Canvas()
            return
        }
        Toast.makeText(this, "Memproses latar belakang...", Toast.LENGTH_SHORT).show()
        val inputImage = InputImage.fromBitmap(item.originalBitmap, 0)
        selfSegmenter.process(inputImage)
            .addOnSuccessListener { mask ->
                item.segmentedForeground = createSegmentedForeground(item.originalBitmap, mask)
                item.bgMode = mode
                renderA4Canvas()
            }
            .addOnFailureListener {
                item.bgMode = mode
                renderA4Canvas()
                Toast.makeText(this, "Segmentasi gagal, memakai warna latar standar", Toast.LENGTH_SHORT).show()
            }
    }

    private fun createSegmentedForeground(src: Bitmap, mask: com.google.mlkit.vision.segmentation.SegmentationMask): Bitmap {
        val w = src.width
        val h = src.height
        val maskBuf = mask.buffer
        maskBuf.rewind()
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val srcPixels = IntArray(w * h)
        val outPixels = IntArray(w * h)
        src.getPixels(srcPixels, 0, w, 0, 0, w, h)

        for (i in 0 until w * h) {
            val conf = if (maskBuf.hasRemaining()) maskBuf.float else 0f
            if (conf >= 0.55f) {
                val alpha = ((conf.coerceIn(0.55f, 1f) - 0.55f) / 0.45f * 255f).toInt().coerceIn(0, 255)
                val rgb = srcPixels[i] and 0x00FFFFFF
                outPixels[i] = (alpha shl 24) or rgb
            } else {
                outPixels[i] = Color.TRANSPARENT
            }
        }
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun autoArrangeGrid() {
        if (photoItems.isEmpty()) return
        val paperW = max(1, a4Paper.width)
        val paperH = max(1, a4Paper.height)
        val margin = dpToPx(8f)
        val gap = dpToPx(6f)
        var cursorX = margin
        var cursorY = margin
        var rowMaxH = 0

        for (item in photoItems) {
            val wPx = cmToCanvasPx(item.sizeType.widthCm)
            val hPx = cmToCanvasPx(item.sizeType.heightCm)
            if (cursorX + wPx > paperW - margin) {
                cursorX = margin
                cursorY += rowMaxH + gap
                rowMaxH = 0
            }
            item.xRatio = (cursorX.toFloat() / paperW.toFloat()).coerceIn(0f, 0.9f)
            item.yRatio = (cursorY.toFloat() / paperH.toFloat()).coerceIn(0f, 0.9f)
            cursorX += wPx + gap
            rowMaxH = max(rowMaxH, hPx)
        }
    }

    private fun getSelectedPhoto(): PhotoItem? = photoItems.find { it.id == selectedPhotoId }

    private fun syncControlsWithSelectedPhoto() {
        val item = getSelectedPhoto() ?: return
        isUpdatingControls = true
        when (item.sizeType) {
            PhotoSizeType.SIZE_2X3 -> rb2x3.isChecked = true
            PhotoSizeType.SIZE_3X4 -> rb3x4.isChecked = true
            PhotoSizeType.SIZE_4X6 -> rb4x6.isChecked = true
        }
        seekBrightness.progress = item.brightness + 100
        tvBrightnessVal.text = item.brightness.toString()
        seekContrast.progress = item.contrast + 50
        seekSaturation.progress = item.saturation
        isUpdatingControls = false
    }

    private fun updateA4PaperDimensions() {
        val availW = max(120, canvasContainer.width - canvasContainer.paddingLeft - canvasContainer.paddingRight)
        val availH = max(160, canvasContainer.height - canvasContainer.paddingTop - canvasContainer.paddingBottom)
        val ratio = 21.0f / 29.7f
        var paperW = availW
        var paperH = (paperW / ratio).toInt()
        if (paperH > availH) {
            paperH = availH
            paperW = (paperH * ratio).toInt()
        }
        a4Paper.layoutParams = FrameLayout.LayoutParams(paperW, paperH).apply {
            gravity = android.view.Gravity.CENTER
        }
    }

    private fun cmToCanvasPx(cm: Float): Int {
        val paperW = max(120, a4Paper.width)
        return ((cm / 21.0f) * paperW).toInt().coerceAtLeast(24)
    }

    private fun renderA4Canvas() {
        a4Paper.removeAllViews()
        val paperW = max(120, a4Paper.width)
        val paperH = max(160, a4Paper.height)

        for (item in photoItems) {
            val wPx = cmToCanvasPx(item.sizeType.widthCm)
            val hPx = cmToCanvasPx(item.sizeType.heightCm)
            val xPx = (item.xRatio * paperW).toInt().coerceIn(0, max(0, paperW - wPx))
            val yPx = (item.yRatio * paperH).toInt().coerceIn(0, max(0, paperH - hPx))

            val box = FrameLayout(this).apply {
                layoutParams = FrameLayout.LayoutParams(wPx, hPx).apply {
                    leftMargin = xPx
                    topMargin = yPx
                }
                setBackgroundColor(
                    when (item.bgMode) {
                        BgMode.RED -> Color.parseColor("#DB1514")
                        BgMode.BLUE -> Color.parseColor("#0B5ED7")
                        BgMode.ORIGINAL -> Color.TRANSPARENT
                    }
                )
            }

            val imgView = ImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
                val bmpToShow = if (item.bgMode != BgMode.ORIGINAL && item.segmentedForeground != null) {
                    item.segmentedForeground
                } else {
                    item.originalBitmap
                }
                setImageBitmap(bmpToShow)
                colorFilter = ColorMatrixColorFilter(buildAdjustmentMatrix(item.brightness, item.contrast, item.saturation))
            }
            box.addView(imgView)

            if (cbCutGuide.isChecked) {
                val border = View(this).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.TRANSPARENT)
                        setStroke(
                            dpToPx(if (item.id == selectedPhotoId) 2f else 1f),
                            if (item.id == selectedPhotoId) Color.parseColor("#D4AF37") else Color.parseColor("#888888")
                        )
                    }
                }
                box.addView(border)
            }

            var downX = 0f
            var downY = 0f
            var startLeft = xPx
            var startTop = yPx

            box.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        selectedPhotoId = item.id
                        syncControlsWithSelectedPhoto()
                        downX = event.rawX
                        downY = event.rawY
                        startLeft = box.left
                        startTop = box.top
                        renderA4Canvas()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - downX).toInt()
                        val dy = (event.rawY - downY).toInt()
                        val newLeft = (startLeft + dx).coerceIn(0, max(0, paperW - wPx))
                        val newTop = (startTop + dy).coerceIn(0, max(0, paperH - hPx))
                        val lp = box.layoutParams as FrameLayout.LayoutParams
                        lp.leftMargin = newLeft
                        lp.topMargin = newTop
                        box.layoutParams = lp
                        item.xRatio = newLeft.toFloat() / paperW.toFloat()
                        item.yRatio = newTop.toFloat() / paperH.toFloat()
                        true
                    }
                    else -> true
                }
            }

            a4Paper.addView(box)
        }
    }

    private fun buildAdjustmentMatrix(brightness: Int, contrast: Int, saturation: Int): ColorMatrix {
        val satMatrix = ColorMatrix().apply {
            setSaturation((saturation / 100f).coerceAtLeast(0f))
        }
        val c = ((contrast + 50) / 50f).coerceAtLeast(0.1f)
        val bOffset = brightness * 2.55f
        val t = (1f - c) * 127.5f + bOffset
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        bcMatrix.postConcat(satMatrix)
        return bcMatrix
    }

    private fun exportAndPrintA4() {
        if (photoItems.isEmpty()) {
            Toast.makeText(this, "Tambahkan foto dulu sebelum cetak", Toast.LENGTH_SHORT).show()
            return
        }
        val dpi = when (spinnerDpi.selectedItem?.toString()) {
            "600 DPI" -> 600
            "150 DPI" -> 150
            else -> 300
        }
        val pdfW = (21.0f / 2.54f * 72f).toInt()
        val pdfH = (29.7f / 2.54f * 72f).toInt()
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pdfW, pdfH, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = Color.DKGRAY
        }

        for (item in photoItems) {
            val left = (item.xRatio * pdfW)
            val top = (item.yRatio * pdfH)
            val w = (item.sizeType.widthCm / 21.0f * pdfW)
            val h = (item.sizeType.heightCm / 29.7f * pdfH)
            val rect = RectF(left, top, left + w, top + h)

            if (item.bgMode != BgMode.ORIGINAL) {
                val bgPaint = Paint().apply {
                    color = if (item.bgMode == BgMode.RED) Color.parseColor("#DB1514") else Color.parseColor("#0B5ED7")
                }
                canvas.drawRect(rect, bgPaint)
            }

            val srcBmp = if (item.bgMode != BgMode.ORIGINAL && item.segmentedForeground != null) {
                item.segmentedForeground!!
            } else {
                item.originalBitmap
            }

            val adjPaint = Paint(paint).apply {
                colorFilter = ColorMatrixColorFilter(buildAdjustmentMatrix(item.brightness, item.contrast, item.saturation))
            }
            val targetPxW = max(64, ((item.sizeType.widthCm / 2.54f) * dpi).toInt())
            val targetPxH = max(64, ((item.sizeType.heightCm / 2.54f) * dpi).toInt())
            val cropped = centerCropBitmap(srcBmp, targetPxW, targetPxH)
            canvas.drawBitmap(cropped, null, rect, adjPaint)

            if (cbCutGuide.isChecked) {
                canvas.drawRect(rect, borderPaint)
            }
        }

        doc.finishPage(page)
        saveAndOpenPdf(doc, "PasFoto_A4")
    }

    // =====================================================================
    // TAB 2: UNDANGAN F4 LANDSCAPE 2-IN-1
    // =====================================================================
    private fun setupUndanganTab() {
        val frameList = listOf(
            "Template 1: Klasik Emas Kop Keluarga",
            "Template 2: Elegan Simpel Formal",
            "Template 3: Bingkai Kustom Galeri"
        )
        spinnerTemplateBingkai.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, frameList).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerTemplateBingkai.setSelection(2)

        val categoryList = listOf(
            "1 Agenda (Tahlil / Haul / Syukuran)",
            "2 Agenda (Walimatul Ursy / Tasyakuran)",
            "3 Agenda Split Lengkap"
        )
        spinnerKategoriUndangan.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categoryList).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerKategoriUndangan.setSelection(0)

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!isUpdatingUndanganFields) renderUndanganPreview()
            }
            override fun afterTextChanged(s: Editable?) {}
        }

        listOf(
            etUndKeluargaAtas, etUndJudulAcara, etUndPembuka, etUndNamaUtama,
            etUndSubAgenda2, etUndNama2, etUndAgenda3, etUndHari, etUndTanggal,
            etUndJam, etUndTempat1, etUndTempat2, etUndKeluargaBawah
        ).forEach { it.addTextChangedListener(watcher) }

        cbNoSumbangan.setOnCheckedChangeListener { _, _ -> renderUndanganPreview() }

        spinnerTemplateBingkai.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                boxKeluargaAtas.visibility = if (position == 0) View.VISIBLE else View.GONE
                if (position == 2 && customFrameBitmap == null) {
                    pickCustomFrameLauncher.launch("image/*")
                }
                renderUndanganPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerKategoriUndangan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                boxSplitAgenda2.visibility = if (position >= 1) View.VISIBLE else View.GONE
                boxSplitAgenda3.visibility = if (position >= 2) View.VISIBLE else View.GONE
                renderUndanganPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnLoadCustomFrame.setOnClickListener {
            pickCustomFrameLauncher.launch("image/*")
        }

        btnSaveProjectUndangan.setOnClickListener { saveUndanganProjectDialog() }
        btnOpenProjectUndangan.setOnClickListener { openUndanganProjectDialog() }
        btnPrintUndangan.setOnClickListener { exportAndPrintUndanganF4() }
    }

    private fun saveUndanganProjectDialog() {
        val input = EditText(this).apply {
            hint = "Nama proyek (misal: Tahlil_Bpk_Abdul)"
            setText(etUndNamaUtama.text.toString().trim().replace(" ", "_").take(30))
        }
        AlertDialog.Builder(this)
            .setTitle("Simpan Proyek Undangan")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val rawName = input.text.toString().trim().ifEmpty { "Undangan_${System.currentTimeMillis()}" }
                val safeName = rawName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val dir = getUndanganProjectsDir()
                val file = File(dir, "$safeName.json")
                val json = JSONObject().apply {
                    put("templateIndex", spinnerTemplateBingkai.selectedItemPosition)
                    put("categoryIndex", spinnerKategoriUndangan.selectedItemPosition)
                    put("keluargaAtas", etUndKeluargaAtas.text.toString())
                    put("judulAcara", etUndJudulAcara.text.toString())
                    put("noSumbangan", cbNoSumbangan.isChecked)
                    put("pembuka", etUndPembuka.text.toString())
                    put("namaUtama", etUndNamaUtama.text.toString())
                    put("subAgenda2", etUndSubAgenda2.text.toString())
                    put("nama2", etUndNama2.text.toString())
                    put("agenda3", etUndAgenda3.text.toString())
                    put("hari", etUndHari.text.toString())
                    put("tanggal", etUndTanggal.text.toString())
                    put("jam", etUndJam.text.toString())
                    put("tempat1", etUndTempat1.text.toString())
                    put("tempat2", etUndTempat2.text.toString())
                    put("keluargaBawah", etUndKeluargaBawah.text.toString())
                }
                FileOutputStream(file).use { it.write(json.toString(2).toByteArray(Charsets.UTF_8)) }
                Toast.makeText(this, "Tersimpan: ${file.name}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun openUndanganProjectDialog() {
        val files = getUndanganProjectsDir().listFiles { f -> f.isFile && f.extension.equals("json", true) }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) {
            Toast.makeText(this, "Belum ada proyek undangan tersimpan", Toast.LENGTH_SHORT).show()
            return
        }
        val names = files.map { it.nameWithoutExtension }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Buka Proyek Undangan")
            .setItems(names) { _, which ->
                val json = JSONObject(files[which].readText(Charsets.UTF_8))
                isUpdatingUndanganFields = true
                spinnerTemplateBingkai.setSelection(json.optInt("templateIndex", 2))
                spinnerKategoriUndangan.setSelection(json.optInt("categoryIndex", 0))
                etUndKeluargaAtas.setText(json.optString("keluargaAtas", ""))
                etUndJudulAcara.setText(json.optString("judulAcara", ""))
                cbNoSumbangan.isChecked = json.optBoolean("noSumbangan", true)
                etUndPembuka.setText(json.optString("pembuka", ""))
                etUndNamaUtama.setText(json.optString("namaUtama", ""))
                etUndSubAgenda2.setText(json.optString("subAgenda2", ""))
                etUndNama2.setText(json.optString("nama2", ""))
                etUndAgenda3.setText(json.optString("agenda3", ""))
                etUndHari.setText(json.optString("hari", ""))
                etUndTanggal.setText(json.optString("tanggal", ""))
                etUndJam.setText(json.optString("jam", ""))
                etUndTempat1.setText(json.optString("tempat1", ""))
                etUndTempat2.setText(json.optString("tempat2", ""))
                etUndKeluargaBawah.setText(json.optString("keluargaBawah", ""))
                isUpdatingUndanganFields = false
                renderUndanganPreview()
                Toast.makeText(this, "Proyek dibuka: ${names[which]}", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun getUndanganProjectsDir(): File {
        val base = getExternalFilesDir(null) ?: filesDir
        return File(base, "AisyPrinting/ProyekUndangan").apply { mkdirs() }
    }

    private fun renderUndanganPreview() {
        val bmp = createUndanganF4Bitmap(1400, 900)
        ivPreviewUndangan.setImageBitmap(bmp)
    }

    private fun exportAndPrintUndanganF4() {
        val f4PtW = (33.0f / 2.54f * 72f).toInt()
        val f4PtH = (21.5f / 2.54f * 72f).toInt()
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(f4PtW, f4PtH, 1).create()
        val page = doc.startPage(pageInfo)
        val highResBmp = createUndanganF4Bitmap(2640, 1720)
        page.canvas.drawBitmap(highResBmp, null, RectF(0f, 0f, f4PtW.toFloat(), f4PtH.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        doc.finishPage(page)
        saveAndOpenPdf(doc, "Undangan_F4_2in1")
    }

    private fun createUndanganF4Bitmap(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val halfW = width / 2f
        val margin = width * 0.025f
        val pad = halfW * 0.08f

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B0B7C3")
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        }
        canvas.drawLine(halfW, 0f, halfW, height.toFloat(), dividerPaint)

        for (i in 0..1) {
            val cardLeft = if (i == 0) margin else halfW + margin * 0.5f
            val cardRight = if (i == 0) halfW - margin * 0.5f else width - margin
            val cardTop = margin
            val cardBottom = height - margin
            val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)

            if (spinnerTemplateBingkai.selectedItemPosition == 2 && customFrameBitmap != null) {
                canvas.drawBitmap(customFrameBitmap!!, null, cardRect, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = if (spinnerTemplateBingkai.selectedItemPosition == 0) 6f else 3f
                    color = Color.parseColor(if (spinnerTemplateBingkai.selectedItemPosition == 0) "#B8860B" else "#374151")
                }
                canvas.drawRect(cardRect, framePaint)
            }

            val centerX = (cardLeft + cardRight) / 2f
            var y = cardTop + pad + 18f
            val maxTextW = (cardRight - cardLeft) - pad * 2f

            if (spinnerTemplateBingkai.selectedItemPosition == 0 && etUndKeluargaAtas.text.isNotBlank()) {
                val kopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#374151")
                    textSize = height * 0.022f
                    textAlign = Paint.Align.LEFT
                }
                canvas.drawText(etUndKeluargaAtas.text.toString().trim(), cardLeft + pad, y, kopPaint)
            }

            val basmalahPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2937")
                textSize = height * 0.028f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ", centerX, y, basmalahPaint)
            y += height * 0.045f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = height * 0.036f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(etUndJudulAcara.text.toString().trim().uppercase(Locale.getDefault()), centerX, y, titlePaint)
            y += height * 0.034f

            if (cbNoSumbangan.isChecked) {
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#991B1B")
                    textSize = height * 0.021f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                canvas.drawText("TIDAK MENERIMA SUMBANGAN", centerX, y, badgePaint)
                y += height * 0.035f
            }

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2937")
                textSize = height * 0.024f
                textAlign = Paint.Align.CENTER
            }
            for (line in etUndPembuka.text.toString().split("
")) {
                if (line.isNotBlank()) {
                    canvas.drawText(line.trim(), centerX, y, bodyPaint)
                    y += height * 0.030f
                }
            }

            y += height * 0.015f
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = height * 0.038f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText(etUndNamaUtama.text.toString().trim(), centerX, y, namePaint)
            y += height * 0.042f

            val catPos = spinnerKategoriUndangan.selectedItemPosition
            if (catPos >= 1) {
                if (etUndSubAgenda2.text.isNotBlank()) {
                    canvas.drawText(etUndSubAgenda2.text.toString().trim(), centerX, y, bodyPaint)
                    y += height * 0.030f
                }
                if (etUndNama2.text.isNotBlank()) {
                    canvas.drawText(etUndNama2.text.toString().trim(), centerX, y, namePaint)
                    y += height * 0.038f
                }
            }
            if (catPos >= 2 && etUndAgenda3.text.isNotBlank()) {
                canvas.drawText(etUndAgenda3.text.toString().trim(), centerX, y, bodyPaint)
                y += height * 0.034f
            }

            val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = height * 0.024f
                textAlign = Paint.Align.LEFT
            }
            val labelPaint = Paint(detailPaint).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val labelX = cardLeft + pad + maxTextW * 0.08f
            val valX = cardLeft + pad + maxTextW * 0.28f

            val rows = listOf(
                "Hari / Tgl" to "${etUndHari.text.toString().trim()}, ${etUndTanggal.text.toString().trim()}",
                "Waktu" to etUndJam.text.toString().trim(),
                "Tempat" to etUndTempat1.text.toString().trim(),
                "" to etUndTempat2.text.toString().trim()
            )
            for ((lbl, value) in rows) {
                if (value.isNotBlank() && value != ", ") {
                    if (lbl.isNotEmpty()) canvas.drawText(lbl, labelX, y, labelPaint)
                    canvas.drawText(": $value", valX, y, detailPaint)
                    y += height * 0.032f
                }
            }

            y = max(y + height * 0.02f, cardBottom - pad - height * 0.04f)
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = height * 0.025f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(etUndKeluargaBawah.text.toString().trim(), centerX, y, footerPaint)
        }

        return bmp
    }

    // =====================================================================
    // TAB 3: SCAN DOKUMEN & EDITOR PDF LANJUTAN
    // =====================================================================
    private fun setupScanTab() {
        spinnerScanPaperSize.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listOf("Kertas A4", "Kertas F4")).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerScanFilter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, ScanFilterType.values().map { it.label }).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerScanFitMode.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, ScanFitMode.values().map { it.label }).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        btnPrevScanPage.setOnClickListener {
            if (currentScanIndex > 0) {
                currentScanIndex--
                updateScanUi()
            }
        }
        btnNextScanPage.setOnClickListener {
            if (currentScanIndex < scanPages.size - 1) {
                currentScanIndex++
                updateScanUi()
            }
        }

        btnStartMlKitScan.setOnClickListener { checkCameraPermissionAndOpenForScan() }
        btnImportScanGallery.setOnClickListener { pickScanGalleryLauncher.launch("image/*") }
        btnImportPdfToScan.setOnClickListener { pickPdfForScanLauncher.launch("application/pdf") }
        btnSaveProjectScan.setOnClickListener { saveScanProjectDialog() }
        btnLoadProjectScan.setOnClickListener { openScanProjectDialog() }

        spinnerScanPaperSize.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (isUpdatingScanControls) return
                val page = getCurrentScanPage() ?: return
                page.paperSize = if (position == 1) "F4" else "A4"
                renderCurrentScanPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerScanFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (isUpdatingScanControls) return
                val page = getCurrentScanPage() ?: return
                page.filterType = ScanFilterType.values().getOrElse(position) { ScanFilterType.ORIGINAL }
                renderCurrentScanPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerScanFitMode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (isUpdatingScanControls) return
                val page = getCurrentScanPage() ?: return
                page.fitMode = ScanFitMode.values().getOrElse(position) { ScanFitMode.FIT_CENTER }
                renderCurrentScanPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnScanRotateLeft.setOnClickListener { rotateCurrentScan(-90f) }
        btnScanRotateRight.setOnClickListener { rotateCurrentScan(90f) }

        btnMovePageUp.setOnClickListener {
            if (currentScanIndex > 0) {
                val idx = currentScanIndex
                val temp = scanPages[idx - 1]
                scanPages[idx - 1] = scanPages[idx]
                scanPages[idx] = temp
                currentScanIndex = idx - 1
                updateScanUi()
            }
        }

        btnMovePageDown.setOnClickListener {
            if (currentScanIndex in 0 until scanPages.size - 1) {
                val idx = currentScanIndex
                val temp = scanPages[idx + 1]
                scanPages[idx + 1] = scanPages[idx]
                scanPages[idx] = temp
                currentScanIndex = idx + 1
                updateScanUi()
            }
        }

        btnDeleteScanPage.setOnClickListener {
            if (currentScanIndex in scanPages.indices) {
                scanPages.removeAt(currentScanIndex)
                currentScanIndex = if (scanPages.isEmpty()) -1 else min(currentScanIndex, scanPages.size - 1)
                updateScanUi()
            }
        }

        btnSplitPdfScan.setOnClickListener { splitCurrentScanPagesToPdf() }
        btnPrintScanDoc.setOnClickListener { exportAllScanPagesToPdf() }
    }

    private fun checkCameraPermissionAndOpenForScan() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchScanCamera()
        } else {
            requestScanCameraLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private val requestScanCameraLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchScanCamera()
        else Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show()
    }

    private val takeScanCameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val uri = cameraTempUri ?: return@registerForActivityResult
            val bmp = decodeSampledBitmap(uri, 1600, 2200)
            if (bmp != null) {
                val paper = if (spinnerScanPaperSize.selectedItemPosition == 1) "F4" else "A4"
                scanPages.add(ScanPageItem(nextScanId++, bmp, filterType = ScanFilterType.BRIGHT_DOC, paperSize = paper))
                currentScanIndex = scanPages.size - 1
                updateScanUi()
            }
        }
    }

    private fun launchScanCamera() {
        val file = File(cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        cameraTempUri = uri
        takeScanCameraLauncher.launch(uri)
    }

    private fun importPdfPages(uri: Uri) {
        try {
            val pfd: ParcelFileDescriptor = contentResolver.openFileDescriptor(uri, "r") ?: return
            val renderer = PdfRenderer(pfd)
            var imported = 0
            val defaultPaper = if (spinnerScanPaperSize.selectedItemPosition == 1) "F4" else "A4"
            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                val w = (page.width * 2f).toInt().coerceIn(600, 1800)
                val h = (page.height * 2f).toInt().coerceIn(800, 2400)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(Color.WHITE)
                }
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                page.close()
                scanPages.add(ScanPageItem(nextScanId++, bmp, paperSize = defaultPaper))
                imported++
            }
            renderer.close()
            pfd.close()
            if (imported > 0) {
                currentScanIndex = scanPages.size - imported
                updateScanUi()
                Toast.makeText(this, "$imported halaman PDF diimpor", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membaca PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun rotateCurrentScan(degrees: Float) {
        val page = getCurrentScanPage() ?: return
        val m = Matrix().apply { postRotate(degrees) }
        page.sourceBitmap = Bitmap.createBitmap(
            page.sourceBitmap, 0, 0,
            page.sourceBitmap.width, page.sourceBitmap.height, m, true
        )
        renderCurrentScanPreview()
    }

    private fun getCurrentScanPage(): ScanPageItem? =
        if (currentScanIndex in scanPages.indices) scanPages[currentScanIndex] else null

    private fun updateScanUi() {
        val total = scanPages.size
        val currentNum = if (currentScanIndex in scanPages.indices) currentScanIndex + 1 else 0
        tvScanPageIndicator.text = if (total == 0) "Belum ada halaman (0 / 0)" else "Halaman $currentNum / $total"
        btnPrevScanPage.isEnabled = currentScanIndex > 0
        btnNextScanPage.isEnabled = currentScanIndex in 0 until (total - 1)

        val page = getCurrentScanPage()
        if (page == null) {
            ivPreviewScan.setImageBitmap(null)
            return
        }

        isUpdatingScanControls = true
        spinnerScanPaperSize.setSelection(if (page.paperSize == "F4") 1 else 0)
        spinnerScanFilter.setSelection(page.filterType.ordinal)
        spinnerScanFitMode.setSelection(page.fitMode.ordinal)
        isUpdatingScanControls = false

        renderCurrentScanPreview()
    }

    private fun renderCurrentScanPreview() {
        val page = getCurrentScanPage() ?: return
        val rendered = renderScanPageOnPaper(page, 900, 1270)
        ivPreviewScan.setImageBitmap(rendered)
    }

    private fun renderScanPageOnPaper(page: ScanPageItem, targetW: Int, targetH: Int): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)

        val filtered = applyScanFilter(page.sourceBitmap, page.filterType)
        val srcW = filtered.width.toFloat()
        val srcH = filtered.height.toFloat()
        val dstW = targetW.toFloat()
        val dstH = targetH.toFloat()

        val scale = if (page.fitMode == ScanFitMode.FILL_CROP) {
            max(dstW / srcW, dstH / srcH)
        } else {
            min(dstW / srcW, dstH / srcH)
        }
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = (dstW - drawW) * 0.5f
        val top = (dstH - drawH) * 0.5f
        canvas.drawBitmap(filtered, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun applyScanFilter(src: Bitmap, filter: ScanFilterType): Bitmap {
        if (filter == ScanFilterType.ORIGINAL) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = when (filter) {
            ScanFilterType.ORIGINAL -> ColorMatrix()
            ScanFilterType.GRAY_DOC -> ColorMatrix().apply { setSaturation(0f) }
            ScanFilterType.BRIGHT_DOC -> ColorMatrix(
                floatArrayOf(
                    1.2f, 0f, 0f, 0f, 18f,
                    0f, 1.2f, 0f, 0f, 18f,
                    0f, 0f, 1.2f, 0f, 18f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ScanFilterType.BW_DOC -> ColorMatrix().apply {
                setSaturation(0f)
                val bw = ColorMatrix(
                    floatArrayOf(
                        3.5f, 0f, 0f, 0f, -260f,
                        0f, 3.5f, 0f, 0f, -260f,
                        0f, 0f, 3.5f, 0f, -260f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                postConcat(bw)
            }
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun exportAllScanPagesToPdf() {
        if (scanPages.isEmpty()) {
            Toast.makeText(this, "Belum ada halaman dokumen untuk dicetak", Toast.LENGTH_SHORT).show()
            return
        }
        val doc = PdfDocument()
        scanPages.forEachIndexed { index, pageItem ->
            val isF4 = pageItem.paperSize == "F4"
            val wPt = (21.5f / 2.54f * 72f).toInt()
            val hPt = ((if (isF4) 33.0f else 29.7f) / 2.54f * 72f).toInt()
            val pageInfo = PdfDocument.PageInfo.Builder(wPt, hPt, index + 1).create()
            val pdfPage = doc.startPage(pageInfo)
            val bmp = renderScanPageOnPaper(pageItem, 1240, if (isF4) 1900 else 1754)
            pdfPage.canvas.drawBitmap(bmp, null, RectF(0f, 0f, wPt.toFloat(), hPt.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
            doc.finishPage(pdfPage)
        }
        saveAndOpenPdf(doc, "Scan_Dokumen_${scanPages.size}Hal")
    }

    private fun splitCurrentScanPagesToPdf() {
        if (scanPages.isEmpty()) {
            Toast.makeText(this, "Belum ada halaman untuk di-split", Toast.LENGTH_SHORT).show()
            return
        }
        val options = arrayOf(
            "Pisahkan Per Halaman (1 File / Halaman)",
            "Bagi Dua Bagian (Hal 1..N/2 & Sisanya)"
        )
        AlertDialog.Builder(this)
            .setTitle("Split PDF Dokumen")
            .setItems(options) { _, which ->
                if (which == 0) {
                    scanPages.forEachIndexed { idx, item ->
                        val doc = PdfDocument()
                        val isF4 = item.paperSize == "F4"
                        val wPt = (21.5f / 2.54f * 72f).toInt()
                        val hPt = ((if (isF4) 33.0f else 29.7f) / 2.54f * 72f).toInt()
                        val pdfPage = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 1).create())
                        val bmp = renderScanPageOnPaper(item, 1240, if (isF4) 1900 else 1754)
                        pdfPage.canvas.drawBitmap(bmp, null, RectF(0f, 0f, wPt.toFloat(), hPt.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
                        doc.finishPage(pdfPage)
                        savePdfSilently(doc, "Split_Hal_${idx + 1}")
                    }
                    Toast.makeText(this, "${scanPages.size} file PDF terpisah berhasil disimpan", Toast.LENGTH_LONG).show()
                } else {
                    if (scanPages.size < 2) {
                        Toast.makeText(this, "Minimal butuh 2 halaman untuk dibagi dua", Toast.LENGTH_SHORT).show()
                        return@setItems
                    }
                    val mid = scanPages.size / 2
                    val part1 = scanPages.subList(0, mid)
                    val part2 = scanPages.subList(mid, scanPages.size)

                    val doc1 = PdfDocument()
                    part1.forEachIndexed { i, item ->
                        val isF4 = item.paperSize == "F4"
                        val wPt = (21.5f / 2.54f * 72f).toInt()
                        val hPt = ((if (isF4) 33.0f else 29.7f) / 2.54f * 72f).toInt()
                        val p = doc1.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, i + 1).create())
                        p.canvas.drawBitmap(renderScanPageOnPaper(item, 1240, if (isF4) 1900 else 1754), null, RectF(0f, 0f, wPt.toFloat(), hPt.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
                        doc1.finishPage(p)
                    }
                    savePdfSilently(doc1, "Split_Bagian1_Hal1_${mid}")

                    val doc2 = PdfDocument()
                    part2.forEachIndexed { i, item ->
                        val isF4 = item.paperSize == "F4"
                        val wPt = (21.5f / 2.54f * 72f).toInt()
                        val hPt = ((if (isF4) 33.0f else 29.7f) / 2.54f * 72f).toInt()
                        val p = doc2.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, i + 1).create())
                        p.canvas.drawBitmap(renderScanPageOnPaper(item, 1240, if (isF4) 1900 else 1754), null, RectF(0f, 0f, wPt.toFloat(), hPt.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
                        doc2.finishPage(p)
                    }
                    saveAndOpenPdf(doc2, "Split_Bagian2_Hal${mid + 1}_${scanPages.size}")
                }
            }
            .show()
    }

    private fun saveScanProjectDialog() {
        if (scanPages.isEmpty()) {
            Toast.makeText(this, "Belum ada halaman scan untuk disimpan", Toast.LENGTH_SHORT).show()
            return
        }
        val input = EditText(this).apply {
            hint = "Nama proyek scan (misal: Berkas_01)"
        }
        AlertDialog.Builder(this)
            .setTitle("Simpan Proyek Scan")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val raw = input.text.toString().trim().ifEmpty { "Scan_${System.currentTimeMillis()}" }
                val safe = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val dir = File(getScanProjectsDir(), safe).apply { mkdirs() }
                val pagesArr = JSONArray()
                scanPages.forEachIndexed { idx, page ->
                    val imgFile = File(dir, "page_$idx.jpg")
                    FileOutputStream(imgFile).use { fos ->
                        page.sourceBitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    pagesArr.put(JSONObject().apply {
                        put("file", imgFile.name)
                        put("filter", page.filterType.name)
                        put("fit", page.fitMode.name)
                        put("paper", page.paperSize)
                    })
                }
                val meta = JSONObject().put("pages", pagesArr)
                FileOutputStream(File(dir, "project.json")).use { it.write(meta.toString(2).toByteArray(Charsets.UTF_8)) }
                Toast.makeText(this, "Proyek scan tersimpan: $safe", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun openScanProjectDialog() {
        val dirs = getScanProjectsDir().listFiles { f -> f.isDirectory && File(f, "project.json").exists() }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (dirs.isEmpty()) {
            Toast.makeText(this, "Belum ada proyek scan tersimpan", Toast.LENGTH_SHORT).show()
            return
        }
        val names = dirs.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Buka Proyek Scan")
            .setItems(names) { _, which ->
                val dir = dirs[which]
                val meta = JSONObject(File(dir, "project.json").readText(Charsets.UTF_8))
                val arr = meta.optJSONArray("pages") ?: JSONArray()
                scanPages.clear()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val imgFile = File(dir, obj.optString("file", ""))
                    if (imgFile.exists()) {
                        val bmp = BitmapFactory.decodeFile(imgFile.absolutePath)
                        if (bmp != null) {
                            val fType = runCatching { ScanFilterType.valueOf(obj.optString("filter", "ORIGINAL")) }.getOrDefault(ScanFilterType.ORIGINAL)
                            val mType = runCatching { ScanFitMode.valueOf(obj.optString("fit", "FIT_CENTER")) }.getOrDefault(ScanFitMode.FIT_CENTER)
                            val pSize = obj.optString("paper", "A4")
                            scanPages.add(ScanPageItem(nextScanId++, bmp, fType, mType, pSize))
                        }
                    }
                }
                currentScanIndex = if (scanPages.isEmpty()) -1 else 0
                updateScanUi()
                Toast.makeText(this, "Proyek dimuat: ${names[which]}", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun getScanProjectsDir(): File {
        val base = getExternalFilesDir(null) ?: filesDir
        return File(base, "AisyPrinting/ProyekScan").apply { mkdirs() }
    }

    // =====================================================================
    // UTILITAS PDF & BITMAP
    // =====================================================================
    private fun savePdfSilently(doc: PdfDocument, prefix: String): File? {
        return try {
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "${prefix}_$ts.pdf"
            val outFile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir, fileName)
            } else {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                File(dl, fileName)
            }
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()
            outFile
        } catch (e: Exception) {
            doc.close()
            null
        }
    }

    private fun saveAndOpenPdf(doc: PdfDocument, prefix: String) {
        val file = savePdfSilently(doc, prefix)
        if (file == null) {
            Toast.makeText(this, "Gagal menyimpan PDF", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "PDF tersimpan: ${file.name}", Toast.LENGTH_LONG).show()
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Buka / Cetak PDF"))
        } catch (_: Exception) {
        }
    }

    private fun decodeSampledBitmap(uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var inSampleSize = 1
            while (opts.outWidth / inSampleSize > reqWidth || opts.outHeight / inSampleSize > reqHeight) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize.coerceAtLeast(1)
                preferredConfig = Bitmap.Config.ARGB_8888
            }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Exception) {
            null
        }
    }

    private fun centerCropBitmap(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scale = max(targetW.toFloat() / src.width.toFloat(), targetH.toFloat() / src.height.toFloat())
        val drawW = src.width * scale
        val drawH = src.height * scale
        val dx = (targetW - drawW) * 0.5f
        val dy = (targetH - drawH) * 0.5f
        canvas.drawBitmap(src, null, RectF(dx, dy, dx + drawW, dy + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun dpToPx(dp: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics).toInt().coerceAtLeast(1)
}
