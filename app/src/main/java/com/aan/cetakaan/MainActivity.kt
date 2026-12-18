package com.aan.cetakaan

import android.app.Activity
import android.media.MediaPlayer
import android.app.AlertDialog
import android.content.ContentValues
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
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private enum class ActiveTab { PHOTO, UNDANGAN, SCAN, POLAROID, SURAT }
    private var currentTab = ActiveTab.PHOTO

    // --- AUDIO LATAR ---
    private lateinit var btnToggleMusic: Button
    private var mediaPlayer: MediaPlayer? = null
    private var isMusicMuted = false

    // --- SPLASH OVERLAY ---
    private lateinit var splashOverlay: FrameLayout
    private lateinit var ivSplashLogo: ImageView
    private lateinit var tvSplashTitle: TextView
    private lateinit var tvSplashSubtitle: TextView

    // --- HEADER & NAVIGASI TAB ---
    private lateinit var btnTabPhoto: Button
    private lateinit var btnTabUndangan: Button
    private lateinit var btnTabScan: Button
    private lateinit var btnTabPolaroid: Button
    private lateinit var btnTabSurat: Button

    private lateinit var layoutTabPhoto: LinearLayout
    private lateinit var layoutTabUndangan: LinearLayout
    private lateinit var layoutTabScan: LinearLayout
    private lateinit var layoutTabPolaroid: LinearLayout
    private lateinit var layoutTabSurat: LinearLayout

    // --- TAB 1: PAS FOTO (A4) ---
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

    private data class PhotoSlot(
        val id: Int,
        val view: PhotoItemView,
        val originalBitmap: Bitmap,
        var currentBitmap: Bitmap,
        var sizeCm: Pair<Float, Float>,
        var bgColorHex: String? = null,
        var brightness: Float = 0f,
        var contrast: Float = 1f,
        var saturation: Float = 1f
    )

    private val photoSlots = mutableListOf<PhotoSlot>()
    private var selectedPhotoSlot: PhotoSlot? = null
    private var photoIdCounter = 1
    private var isUpdatingPhotoSliders = false

    // --- TAB 2: UNDANGAN F4 LANDSCAPE 2-IN-1 ---
    private lateinit var ivPreviewUndangan: ZoomableImageView
    private lateinit var btnSaveProjectUndangan: Button
    private lateinit var btnOpenProjectUndangan: Button
    private lateinit var btnLoadCustomFrame: Button
    private lateinit var spinnerTemplateBingkai: Spinner
    private lateinit var spinnerKategoriUndangan: Spinner
    private lateinit var boxKeluargaAtas: LinearLayout
    private lateinit var boxJudulAcara: LinearLayout
    private lateinit var etUndKeluargaAtas: EditText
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

    private data class ScanPage(
        val id: Int,
        val sourceBitmap: Bitmap,
        var rotationDeg: Int = 0,
        var filterMode: Int = 0
    )

    private val scanPages = mutableListOf<ScanPage>()
    private var currentScanIndex = -1
    private var scanIdCounter = 1

    // --- TAB 4: POLAROID 30x45 CM (25 SLOT 6x9 CM, FOTO 5x7 CM) ---
    private lateinit var polaroidCanvasContainer: FrameLayout
    private lateinit var polaroidSheet30x45: FrameLayout
    private lateinit var btnPick25Polaroid: Button
    private lateinit var tvPolaroidSelectedSlot: TextView
    private lateinit var btnPolaroidRotateLeft: Button
    private lateinit var btnPolaroidRotateRight: Button
    private lateinit var btnPolaroidCropDialog: Button
    private lateinit var btnPolaroidResetCrop: Button
    private lateinit var btnPolaroidClearSlot: Button
    private lateinit var spinnerPolaroidFilter: Spinner
    private lateinit var seekPolaroidBrightness: SeekBar
    private lateinit var tvPolaroidBrightnessVal: TextView
    private lateinit var seekPolaroidContrast: SeekBar
    private lateinit var tvPolaroidContrastVal: TextView
    private lateinit var spinnerPolaroidDpi: Spinner
    private lateinit var btnPrintPolaroidPdf: Button

    private data class PolaroidSlotData(
        val index: Int,
        var originalBitmap: Bitmap? = null,
        var rotationDeg: Int = 0,
        var filterMode: Int = 0,
        var brightness: Float = 0f,
        var contrast: Float = 1f,
        var zoom: Float = 1f,
        var panX: Float = 0f,
        var panY: Float = 0f,
        var cropRect: RectF = RectF(0f, 0f, 1f, 1f),
        var slotView: FrameLayout? = null,
        var photoView: ImageView? = null
    )

    private val polaroidSlots = MutableList(25) { PolaroidSlotData(it) }
    private var selectedPolaroidIndex = 0
    private var isUpdatingPolaroidControls = false

    // --- TAB 5: SURAT (SURATKU - F4 21x33.5 CM) ---
    private var suratController: SuratkuTabController? = null

    // --- ACTIVITY LAUNCHERS ---
    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { addPhotoFromUri(it) }
    }

    private val pickCustomFrameLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val bmp = decodeBitmapFromUri(it, 2000)
            if (bmp != null) {
                customFrameBitmap = bmp
                spinnerTemplateBingkai.setSelection(3)
                updateUndanganPreview()
                Toast.makeText(this, "Bingkai kustom dimuat", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val mlKitScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pages = scanResult?.pages
            if (!pages.isNullOrEmpty()) {
                var added = 0
                for (page in pages) {
                    val bmp = decodeBitmapFromUri(page.imageUri, 2400)
                    if (bmp != null) {
                        scanPages.add(ScanPage(scanIdCounter++, bmp))
                        added++
                    }
                }
                if (added > 0) {
                    currentScanIndex = scanPages.size - 1
                    refreshScanPreview()
                    Toast.makeText(this, "$added halaman hasil scan ditambahkan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val pickScanGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            var added = 0
            for (uri in uris) {
                val bmp = decodeBitmapFromUri(uri, 2400)
                if (bmp != null) {
                    scanPages.add(ScanPage(scanIdCounter++, bmp))
                    added++
                }
            }
            if (added > 0) {
                currentScanIndex = scanPages.size - 1
                refreshScanPreview()
                Toast.makeText(this, "$added gambar masuk ke editor PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickPdfToScanLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { importPdfPages(it) }
    }

    private var pendingSinglePolaroidIndex: Int = -1

    private val pickSinglePolaroidLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val targetIdx = pendingSinglePolaroidIndex
        pendingSinglePolaroidIndex = -1
        if (uri != null && targetIdx in 0..24) {
            val bmp = decodeBitmapFromUri(uri, 1800)
            if (bmp != null) {
                val slot = polaroidSlots[targetIdx]
                slot.originalBitmap = bmp
                slot.rotationDeg = 0
                slot.zoom = 1f
                slot.panX = 0f
                slot.panY = 0f
                slot.cropRect = RectF(0f, 0f, 1f, 1f)
                selectPolaroidSlot(targetIdx)
                renderPolaroidSheetCanvas()
                Toast.makeText(this, "Foto slot #${targetIdx + 1} berhasil diupload", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pick25PolaroidLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            var targetIdx = selectedPolaroidIndex
            var filled = 0
            for (uri in uris) {
                if (targetIdx >= 25) break
                val bmp = decodeBitmapFromUri(uri, 1800)
                if (bmp != null) {
                    val slot = polaroidSlots[targetIdx]
                    slot.originalBitmap = bmp
                    slot.rotationDeg = 0
                    slot.zoom = 1f
                    slot.panX = 0f
                    slot.panY = 0f
                    slot.cropRect = RectF(0f, 0f, 1f, 1f)
                    filled++
                }
                targetIdx++
            }
            selectPolaroidSlot(min(selectedPolaroidIndex, 24))
            renderPolaroidSheetCanvas()
            Toast.makeText(this, "$filled foto dimuat ke lembar Polaroid 30x45 cm", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ensureStorageDirectories()
        bindViews()
        setupSpinners()
        setupTabNavigation()
        setupPhotoTab()
        setupUndanganTab()
        setupScanTab()
        setupPolaroidTab()
        setupSuratTab()
        setupMusicPlayer()
        runSplashAnimation()
    }

    override fun onPause() {
        super.onPause()
        mediaPlayer?.let { mp -> if (mp.isPlaying) mp.pause() }
    }

    override fun onResume() {
        super.onResume()
        if (!isMusicMuted) {
            mediaPlayer?.let { mp -> if (!mp.isPlaying) mp.start() }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    private fun ensureStorageDirectories() {
        val base = File(getExternalFilesDir(null), "AisyPrinting")
        listOf("projects", "pdfs", "pngs", "photos", "invitations", "scans").forEach {
            File(base, it).mkdirs()
        }
    }

    private fun bindViews() {
        splashOverlay = findViewById(R.id.splashOverlay)
        ivSplashLogo = findViewById(R.id.ivSplashLogo)
        tvSplashTitle = findViewById(R.id.tvSplashTitle)
        tvSplashSubtitle = findViewById(R.id.tvSplashSubtitle)

        btnTabPhoto = findViewById(R.id.btnTabPhoto)
        btnTabUndangan = findViewById(R.id.btnTabUndangan)
        btnTabScan = findViewById(R.id.btnTabScan)
        btnTabPolaroid = findViewById(R.id.btnTabPolaroid)
        btnTabSurat = findViewById(R.id.btnTabSurat)
        btnToggleMusic = findViewById(R.id.btnToggleMusic)

        layoutTabPhoto = findViewById(R.id.layoutTabPhoto)
        layoutTabUndangan = findViewById(R.id.layoutTabUndangan)
        layoutTabScan = findViewById(R.id.layoutTabScan)
        layoutTabPolaroid = findViewById(R.id.layoutTabPolaroid)
        layoutTabSurat = findViewById(R.id.layoutTabSurat)

        // Tab 1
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

        // Tab 2
        ivPreviewUndangan = findViewById(R.id.ivPreviewUndangan)
        btnSaveProjectUndangan = findViewById(R.id.btnSaveProjectUndangan)
        btnOpenProjectUndangan = findViewById(R.id.btnOpenProjectUndangan)
        btnLoadCustomFrame = findViewById(R.id.btnLoadCustomFrame)
        spinnerTemplateBingkai = findViewById(R.id.spinnerTemplateBingkai)
        spinnerKategoriUndangan = findViewById(R.id.spinnerKategoriUndangan)
        boxKeluargaAtas = findViewById(R.id.boxKeluargaAtas)
        boxJudulAcara = findViewById(R.id.boxJudulAcara)
        etUndKeluargaAtas = findViewById(R.id.etUndKeluargaAtas)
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

        // Tab 3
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

        // Tab 4
        polaroidCanvasContainer = findViewById(R.id.polaroidCanvasContainer)
        polaroidSheet30x45 = findViewById(R.id.polaroidSheet30x45)
        btnPick25Polaroid = findViewById(R.id.btnPick25Polaroid)
        tvPolaroidSelectedSlot = findViewById(R.id.tvPolaroidSelectedSlot)
        btnPolaroidRotateLeft = findViewById(R.id.btnPolaroidRotateLeft)
        btnPolaroidRotateRight = findViewById(R.id.btnPolaroidRotateRight)
        btnPolaroidCropDialog = findViewById(R.id.btnPolaroidCropDialog)
        btnPolaroidResetCrop = findViewById(R.id.btnPolaroidResetCrop)
        btnPolaroidClearSlot = findViewById(R.id.btnPolaroidClearSlot)
        spinnerPolaroidFilter = findViewById(R.id.spinnerPolaroidFilter)
        seekPolaroidBrightness = findViewById(R.id.seekPolaroidBrightness)
        tvPolaroidBrightnessVal = findViewById(R.id.tvPolaroidBrightnessVal)
        seekPolaroidContrast = findViewById(R.id.seekPolaroidContrast)
        tvPolaroidContrastVal = findViewById(R.id.tvPolaroidContrastVal)
        spinnerPolaroidDpi = findViewById(R.id.spinnerPolaroidDpi)
        btnPrintPolaroidPdf = findViewById(R.id.btnPrintPolaroidPdf)
    }

    private fun setupSpinners() {
        fun bindSpinner(spinner: Spinner, items: List<String>) {
            val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.setTextColor(Color.WHITE)
                    v.textSize = 11f
                    return v
                }

                override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getDropDownView(position, convertView, parent) as TextView
                    v.setBackgroundColor(Color.parseColor("#1E222B"))
                    v.setTextColor(Color.WHITE)
                    v.textSize = 12f
                    return v
                }
            }
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }

        bindSpinner(spinnerDpi, listOf("300 DPI", "450 DPI", "600 DPI"))
        bindSpinner(spinnerTemplateBingkai, listOf("Template 1 (Umum / Tahlil)", "Template 2 (Walimatul Ursy)", "Template 3 (Kaligrafi)", "Bingkai Kustom"))
        bindSpinner(
            spinnerKategoriUndangan,
            listOf(
                "Tahlil / Haul",
                "Walimatul Ursy",
                "Khitanan",
                "Aqiqah",
                "Selapan / Tedhak Siten",
                "Maulid Nabi"
            )
        )
        bindSpinner(spinnerScanPaperSize, listOf("A4 (21x29.7)", "F4 (21x33)"))
        bindSpinner(spinnerScanFilter, listOf("Warna Asli", "Dokumen Tajam", "Grayscale", "Hitam Putih"))
        bindSpinner(spinnerScanFitMode, listOf("Fit Halaman", "Isi Penuh"))
        bindSpinner(spinnerPolaroidFilter, listOf("Normal", "Warm Vintage", "BW Klasik", "Vivid"))
        bindSpinner(spinnerPolaroidDpi, listOf("300 DPI", "450 DPI", "600 DPI"))
    }

    private fun setupTabNavigation() {
        btnTabPhoto.setOnClickListener { switchTab(ActiveTab.PHOTO) }
        btnTabUndangan.setOnClickListener { switchTab(ActiveTab.UNDANGAN) }
        btnTabScan.setOnClickListener { switchTab(ActiveTab.SCAN) }
        btnTabPolaroid.setOnClickListener { switchTab(ActiveTab.POLAROID) }
        btnTabSurat.setOnClickListener { switchTab(ActiveTab.SURAT) }
    }

    private fun switchTab(tab: ActiveTab) {
        currentTab = tab
        layoutTabPhoto.visibility = if (tab == ActiveTab.PHOTO) View.VISIBLE else View.GONE
        layoutTabUndangan.visibility = if (tab == ActiveTab.UNDANGAN) View.VISIBLE else View.GONE
        layoutTabScan.visibility = if (tab == ActiveTab.SCAN) View.VISIBLE else View.GONE
        layoutTabPolaroid.visibility = if (tab == ActiveTab.POLAROID) View.VISIBLE else View.GONE
        layoutTabSurat.visibility = if (tab == ActiveTab.SURAT) View.VISIBLE else View.GONE

        val tabs = listOf(
            ActiveTab.PHOTO to btnTabPhoto,
            ActiveTab.UNDANGAN to btnTabUndangan,
            ActiveTab.SCAN to btnTabScan,
            ActiveTab.POLAROID to btnTabPolaroid,
            ActiveTab.SURAT to btnTabSurat
        )
        for ((t, btn) in tabs) {
            if (t == tab) {
                btn.setBackgroundResource(R.drawable.bg_btn_gold)
                btn.setTextColor(Color.parseColor("#111111"))
            } else {
                btn.setBackgroundResource(R.drawable.bg_btn_outline_dark)
                btn.setTextColor(Color.parseColor("#E9ECEF"))
            }
        }

        if (tab == ActiveTab.UNDANGAN) updateUndanganPreview()
        if (tab == ActiveTab.SCAN) refreshScanPreview()
        if (tab == ActiveTab.POLAROID) renderPolaroidSheetCanvas()
        if (tab == ActiveTab.SURAT) suratController?.onTabShown()
    }

    private fun setupMusicPlayer() {
        mediaPlayer = MediaPlayer.create(this, R.raw.audio_1)?.apply {
            isLooping = true
            setVolume(0.45f, 0.45f)
        }
        updateMusicButtonIcon()

        btnToggleMusic.setOnClickListener {
            if (!isMusicMuted) {
                isMusicMuted = true
                mediaPlayer?.let { mp -> if (mp.isPlaying) mp.pause() }
            } else {
                isMusicMuted = false
                mediaPlayer?.let { mp ->
                    mp.seekTo(0)
                    mp.isLooping = true
                    mp.start()
                }
            }
            updateMusicButtonIcon()
        }
    }

    private fun updateMusicButtonIcon() {
        btnToggleMusic.text = if (isMusicMuted) "🔇" else "🔊"
    }

    private fun runSplashAnimation() {
        splashOverlay.visibility = View.VISIBLE
        ivSplashLogo.animate().alpha(1f).setDuration(550).start()
        tvSplashTitle.animate().alpha(1f).setStartDelay(180).setDuration(550).start()
        tvSplashSubtitle.animate().alpha(1f).setStartDelay(320).setDuration(550).start()

        if (!isMusicMuted) {
            mediaPlayer?.let { mp ->
                mp.seekTo(0)
                if (!mp.isPlaying) mp.start()
            }
        }

        Handler(Looper.getMainLooper()).postDelayed({
            splashOverlay.animate().alpha(0f).setDuration(450).withEndAction {
                splashOverlay.visibility = View.GONE
                splashOverlay.alpha = 1f
            }.start()
        }, 2800L)
    }

    // =====================================================================
    // TAB 1: PAS FOTO A4 (TERHUBUNG PENUH KE PhotoItemView.kt)
    // =====================================================================
    private fun setupPhotoTab() {
        btnAddPhoto.setOnClickListener { pickPhotoLauncher.launch("image/*") }

        rgSize.setOnCheckedChangeListener(RadioGroup.OnCheckedChangeListener { _, _ ->
            val slot = selectedPhotoSlot ?: return@OnCheckedChangeListener
            val newSize = getSelectedPhotoSizeCm()
            slot.sizeCm = newSize
            slot.view.widthMm = newSize.first * 10f
            slot.view.heightMm = newSize.second * 10f
            layoutPhotoSlotsOnA4()
        })

        btnBgRed.setOnClickListener { applyPhotoBg("#DB1514") }
        btnBgBlue.setOnClickListener { applyPhotoBg("#0B5ED7") }
        btnBgReset.setOnClickListener { applyPhotoBg(null) }

        btnDuplicate.setOnClickListener {
            val slot = selectedPhotoSlot ?: return@setOnClickListener
            addPhotoSlot(slot.originalBitmap, slot.sizeCm, slot.bgColorHex)
        }

        btnAutoGrid.setOnClickListener {
            if (photoSlots.isEmpty()) return@setOnClickListener
            layoutPhotoSlotsOnA4(forceGrid = true)
            Toast.makeText(this, "Tata letak grid otomatis diterapkan", Toast.LENGTH_SHORT).show()
        }

        btnDelete.setOnClickListener {
            val slot = selectedPhotoSlot ?: return@setOnClickListener
            a4Paper.removeView(slot.view)
            photoSlots.remove(slot)
            selectedPhotoSlot = photoSlots.lastOrNull()
            updatePhotoSelectionBorders()
            layoutPhotoSlotsOnA4()
        }

        val sliderListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (isUpdatingPhotoSliders) return
                val slot = selectedPhotoSlot ?: return
                slot.brightness = (seekBrightness.progress - 100) * 2.55f
                slot.contrast = 0.5f + (seekContrast.progress / 50f)
                slot.saturation = seekSaturation.progress / 100f
                tvBrightnessVal.text = (seekBrightness.progress - 100).toString()

                slot.view.brightness = slot.brightness
                slot.view.contrast = slot.contrast
                slot.view.saturation = slot.saturation
                slot.view.applyFilters()
                slot.currentBitmap = slot.view.getCurrentBitmap() ?: slot.originalBitmap
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        seekBrightness.setOnSeekBarChangeListener(sliderListener)
        seekContrast.setOnSeekBarChangeListener(sliderListener)
        seekSaturation.setOnSeekBarChangeListener(sliderListener)

        cbCutGuide.setOnCheckedChangeListener { _, _ ->
            layoutPhotoSlotsOnA4()
        }

        btnPrint.setOnClickListener { exportA4PhotoPdf() }
    }

    private fun getSelectedPhotoSizeCm(): Pair<Float, Float> = when {
        rb2x3.isChecked -> 2f to 3f
        rb4x6.isChecked -> 4f to 6f
        else -> 3f to 4f
    }

    private fun addPhotoFromUri(uri: Uri) {
        val bmp = decodeBitmapFromUri(uri, 1600) ?: return
        addPhotoSlot(bmp, getSelectedPhotoSizeCm(), null)
    }

    private fun addPhotoSlot(bitmap: Bitmap, sizeCm: Pair<Float, Float>, bgHex: String?) {
        val itemView = PhotoItemView(
            context = this,
            originalBitmap = bitmap,
            widthMm = sizeCm.first * 10f,
            heightMm = sizeCm.second * 10f
        )
        val slot = PhotoSlot(
            id = photoIdCounter++,
            view = itemView,
            originalBitmap = bitmap,
            currentBitmap = bitmap,
            sizeCm = sizeCm,
            bgColorHex = bgHex
        )
        itemView.setOnSelectListener {
            selectPhotoSlot(slot)
        }
        photoSlots.add(slot)
        a4Paper.addView(itemView)
        if (bgHex != null) {
            itemView.bgColor = Color.parseColor(bgHex)
            itemView.setBackgroundColor(Color.parseColor(bgHex))
        }
        selectPhotoSlot(slot)
        layoutPhotoSlotsOnA4()
    }

    private fun selectPhotoSlot(slot: PhotoSlot) {
        selectedPhotoSlot = slot
        updatePhotoSelectionBorders()

        isUpdatingPhotoSliders = true
        seekBrightness.progress = ((slot.brightness / 2.55f) + 100f).roundToInt().coerceIn(0, 200)
        seekContrast.progress = ((slot.contrast - 0.5f) * 50f).roundToInt().coerceIn(0, 100)
        seekSaturation.progress = (slot.saturation * 100f).roundToInt().coerceIn(0, 200)
        tvBrightnessVal.text = (seekBrightness.progress - 100).toString()
        isUpdatingPhotoSliders = false

        slot.view.brightness = slot.brightness
        slot.view.contrast = slot.contrast
        slot.view.saturation = slot.saturation
        slot.view.applyFilters()
        slot.currentBitmap = slot.view.getCurrentBitmap() ?: slot.originalBitmap
    }

    private fun updatePhotoSelectionBorders() {
        val selId = selectedPhotoSlot?.id
        for (s in photoSlots) {
            s.view.setSelectedState(s.id == selId)
        }
    }

    private fun applyPhotoBg(hex: String?) {
        val slot = selectedPhotoSlot ?: return
        slot.bgColorHex = hex
        if (hex == null) {
            slot.view.resetBackground()
            slot.view.setBackgroundColor(Color.TRANSPARENT)
        } else {
            val c = Color.parseColor(hex)
            slot.view.bgColor = c
            slot.view.setBackgroundColor(c)
        }
        slot.view.applyFilters()
        slot.currentBitmap = slot.view.getCurrentBitmap() ?: slot.originalBitmap
    }

    private fun layoutPhotoSlotsOnA4(forceGrid: Boolean = false) {
        val paperW = max(a4Paper.width, 240)
        val paperH = max(a4Paper.height, 340)
        val margin = 8
        var curX = margin
        var curY = margin
        var rowHeight = 0

        for (slot in photoSlots) {
            val wPx = ((slot.sizeCm.first / 21.0f) * paperW).roundToInt().coerceAtLeast(36)
            val hPx = ((slot.sizeCm.second / 29.7f) * paperH).roundToInt().coerceAtLeast(48)

            if (curX + wPx + margin > paperW || (forceGrid && curX + wPx + margin > paperW)) {
                curX = margin
                curY += rowHeight + 6
                rowHeight = 0
            }
            val lp = FrameLayout.LayoutParams(wPx, hPx)
            lp.leftMargin = curX
            lp.topMargin = curY
            slot.view.layoutParams = lp
            slot.view.x = curX.toFloat()
            slot.view.y = curY.toFloat()
            slot.view.setBackgroundColor(
                if (slot.bgColorHex != null) Color.parseColor(slot.bgColorHex) else Color.TRANSPARENT
            )
            slot.view.setPadding(
                if (cbCutGuide.isChecked) 1 else 0,
                if (cbCutGuide.isChecked) 1 else 0,
                if (cbCutGuide.isChecked) 1 else 0,
                if (cbCutGuide.isChecked) 1 else 0
            )
            curX += wPx + 6
            rowHeight = max(rowHeight, hPx)
        }
    }

    private fun exportA4PhotoPdf() {
        if (photoSlots.isEmpty()) {
            Toast.makeText(this, "Tambahkan minimal 1 pas foto dulu", Toast.LENGTH_SHORT).show()
            return
        }
        val dpi = when (spinnerDpi.selectedItemPosition) {
            1 -> 450
            2 -> 600
            else -> 300
        }
        val pageW = (21.0f / 2.54f * dpi).roundToInt()
        val pageH = (29.7f / 2.54f * dpi).roundToInt()

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val margin = (0.6f / 2.54f * dpi).roundToInt()
        val gap = (0.25f / 2.54f * dpi).roundToInt()
        var x = margin
        var y = margin
        var rowH = 0

        for (slot in photoSlots) {
            val w = (slot.sizeCm.first / 2.54f * dpi).roundToInt()
            val h = (slot.sizeCm.second / 2.54f * dpi).roundToInt()
            if (x + w + margin > pageW) {
                x = margin
                y += rowH + gap
                rowH = 0
            }
            if (slot.bgColorHex != null) {
                val bgPaint = Paint().apply { color = Color.parseColor(slot.bgColorHex) }
                canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), bgPaint)
            }
            val bmpToDraw = slot.view.getCurrentBitmap() ?: slot.originalBitmap
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bmpToDraw, null, Rect(x, y, x + w, y + h), paint)
            if (cbCutGuide.isChecked) {
                val guide = Paint().apply {
                    color = Color.DKGRAY
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                }
                canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), guide)
            }
            x += w + gap
            rowH = max(rowH, h)
        }
        doc.finishPage(page)
        savePdfDocument(doc, "PasFoto_A4_${System.currentTimeMillis()}.pdf", "photos")
    }

    // =====================================================================
    // TAB 2: UNDANGAN F4 LANDSCAPE 2-IN-1
    // =====================================================================
    private fun setupUndanganTab() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdatingUndanganFields) updateUndanganPreview()
            }
        }
        listOf(
            etUndKeluargaAtas, etUndJudulAcara, etUndPembuka, etUndNamaUtama,
            etUndSubAgenda2, etUndNama2, etUndAgenda3, etUndHari, etUndTanggal,
            etUndJam, etUndTempat1, etUndTempat2, etUndKeluargaBawah
        ).forEach { it.addTextChangedListener(watcher) }

        cbNoSumbangan.setOnCheckedChangeListener { _, _ -> updateUndanganPreview() }

        spinnerTemplateBingkai.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateUndanganPreview()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerKategoriUndangan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyKategoriPreset(position)
                updateUndanganPreview()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnLoadCustomFrame.setOnClickListener { pickCustomFrameLauncher.launch("image/*") }
        btnSaveProjectUndangan.setOnClickListener { saveUndanganProjectJson() }
        btnOpenProjectUndangan.setOnClickListener { openUndanganProjectDialog() }
        btnPrintUndangan.setOnClickListener {
            val bmp = renderUndanganF4Bitmap(2200, 1400)
            val doc = PdfDocument()
            val page = doc.startPage(PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create())
            page.canvas.drawBitmap(bmp, 0f, 0f, null)
            doc.finishPage(page)
            savePdfDocument(doc, "Undangan_F4_${System.currentTimeMillis()}.pdf", "invitations")
        }
    }

    private fun applyKategoriPreset(pos: Int) {
        when (pos) {
            1 -> { // Walimatul Ursy
                boxSplitAgenda2.visibility = View.VISIBLE
                boxSplitAgenda3.visibility = View.GONE
                lblNama1.text = "Mempelai Pria:"
                lblSubAgenda2.text = "Dengan:"
                lblNama2.text = "Mempelai Wanita:"
            }
            2, 3, 4 -> { // Split agenda
                boxSplitAgenda2.visibility = View.VISIBLE
                boxSplitAgenda3.visibility = View.VISIBLE
                lblNama1.text = "Nama Utama:"
                lblSubAgenda2.text = "Keterangan Agenda Ke-2:"
                lblNama2.text = "Nama Agenda Ke-2:"
            }
            else -> {
                boxSplitAgenda2.visibility = View.GONE
                boxSplitAgenda3.visibility = View.GONE
                lblNama1.text = "Nama Utama / Almarhum:"
            }
        }
    }

    private fun updateUndanganPreview() {
        val bmp = renderUndanganF4Bitmap(1400, 900)
        ivPreviewUndangan.setImageBitmap(bmp)
    }

    private fun renderUndanganF4Bitmap(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val halfW = width / 2f
        drawSingleInvitationCard(canvas, RectF(16f, 16f, halfW - 12f, height - 16f))
        drawSingleInvitationCard(canvas, RectF(halfW + 12f, 16f, width - 16f, height - 16f))

        val dash = Paint().apply {
            color = Color.GRAY
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        canvas.drawLine(halfW, 0f, halfW, height.toFloat(), dash)
        return bmp
    }

    private fun drawSingleInvitationCard(canvas: Canvas, rect: RectF) {
        val tplPos = spinnerTemplateBingkai.selectedItemPosition
        val bgBitmap: Bitmap? = when (tplPos) {
            0 -> BitmapFactory.decodeResource(resources, R.drawable.bg_undangan_1)
            1 -> BitmapFactory.decodeResource(resources, R.drawable.bg_undangan_2)
            2 -> BitmapFactory.decodeResource(resources, R.drawable.bg_undangan_3)
            3 -> customFrameBitmap
            else -> BitmapFactory.decodeResource(resources, R.drawable.bg_undangan_1)
        }

        if (bgBitmap != null) {
            canvas.drawBitmap(bgBitmap, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B8860B")
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRect(rect, outer)
        }

        val w = rect.width()
        val h = rect.height()
        val cx = rect.centerX()
        val accentColor = when (tplPos) {
            0 -> Color.parseColor("#111111")
            1 -> Color.parseColor("#1F2937")
            2 -> Color.parseColor("#111111")
            else -> Color.parseColor("#B8860B")
        }

        // Nama Keluarga Atas (Kop Kiri) - hanya untuk Template 1 (area di sebelah tulisan "Keluarga")
        val keluargaAtas = etUndKeluargaAtas.text.toString().trim()
        if (keluargaAtas.isNotEmpty() && tplPos == 0) {
            val kopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = w * 0.028f
                textAlign = Paint.Align.LEFT
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(keluargaAtas, rect.left + w * 0.22f, rect.top + h * 0.095f, kopPaint)
        }

        // Area isi kartu (bagian bawah lipatan)
        var y = when (tplPos) {
            2 -> rect.top + h * 0.435f // Template 3: di bawah kaligrafi Assalamu'alaikum
            1 -> rect.top + h * 0.375f // Template 2: area kosong bawah
            else -> rect.top + h * 0.370f // Template 1: area kosong bawah
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = w * 0.044f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val judul = etUndJudulAcara.text.toString().trim()
        if (judul.isNotEmpty()) {
            canvas.drawText(judul.uppercase(Locale.getDefault()), cx, y, titlePaint)
            y += h * 0.036f
        }

        if (cbNoSumbangan.isChecked) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B71C1C")
                textSize = w * 0.024f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("TIDAK MENERIMA SUMBANGAN", cx, y, badgePaint)
            y += h * 0.034f
        }

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = w * 0.028f
            textAlign = Paint.Align.CENTER
        }
        for (line in etUndPembuka.text.toString().split("\n")) {
            if (line.isNotBlank()) {
                canvas.drawText(line.trim(), cx, y, bodyPaint)
                y += h * 0.031f
            }
        }
        y += h * 0.008f

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = w * 0.041f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(etUndNamaUtama.text.toString().trim(), cx, y, namePaint)
        y += h * 0.038f

        if (boxSplitAgenda2.visibility == View.VISIBLE && etUndNama2.text.isNotBlank()) {
            canvas.drawText(etUndSubAgenda2.text.toString().trim(), cx, y, bodyPaint)
            y += h * 0.030f
            canvas.drawText(etUndNama2.text.toString().trim(), cx, y, namePaint)
            y += h * 0.038f
        }
        if (boxSplitAgenda3.visibility == View.VISIBLE && etUndAgenda3.text.isNotBlank()) {
            canvas.drawText(etUndAgenda3.text.toString().trim(), cx, y, bodyPaint)
            y += h * 0.033f
        }

        // Detail Hari / Tanggal / Jam / Tempat
        val leftLabelX = rect.left + w * 0.18f
        val valueX = rect.left + w * 0.35f
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = w * 0.027f
            textAlign = Paint.Align.LEFT
        }

        if (tplPos == 0) {
            // Template 1 sudah punya label "Hari / Tanggal / Jam / Tempat :" di gambarnya
            val t1ValX = rect.left + w * 0.33f
            canvas.drawText(etUndHari.text.toString(), t1ValX, rect.top + h * 0.580f, detailPaint)
            canvas.drawText(etUndTanggal.text.toString(), t1ValX, rect.top + h * 0.606f, detailPaint)
            canvas.drawText(etUndJam.text.toString(), t1ValX, rect.top + h * 0.631f, detailPaint)
            canvas.drawText(etUndTempat1.text.toString(), t1ValX, rect.top + h * 0.656f, detailPaint)
            if (etUndTempat2.text.isNotBlank()) {
                canvas.drawText(etUndTempat2.text.toString(), t1ValX, rect.top + h * 0.680f, detailPaint)
            }
            y = rect.top + h * 0.760f
        } else {
            y += h * 0.015f
            val rows = listOf(
                "Hari" to etUndHari.text.toString(),
                "Tanggal" to etUndTanggal.text.toString(),
                "Jam" to etUndJam.text.toString(),
                "Tempat" to etUndTempat1.text.toString()
            )
            for ((label, value) in rows) {
                canvas.drawText(label, leftLabelX, y, detailPaint)
                canvas.drawText(": $value", valueX, y, detailPaint)
                y += h * 0.032f
            }
            if (etUndTempat2.text.isNotBlank()) {
                canvas.drawText("  ${etUndTempat2.text}", valueX, y, detailPaint)
                y += h * 0.032f
            }
            y += h * 0.035f
        }

        // Hormat Kami & Keluarga Bawah
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = w * 0.028f
            textAlign = Paint.Align.CENTER
        }
        val footBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = w * 0.030f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Hormat Kami,", cx, y, footPaint)
        y += h * 0.034f
        canvas.drawText(etUndKeluargaBawah.text.toString().trim(), cx, y, footBold)
    }

    private fun saveUndanganProjectJson() {
        val obj = JSONObject().apply {
            put("template", spinnerTemplateBingkai.selectedItemPosition)
            put("kategori", spinnerKategoriUndangan.selectedItemPosition)
            put("keluargaAtas", etUndKeluargaAtas.text.toString())
            put("judul", etUndJudulAcara.text.toString())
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
        val dir = File(getExternalFilesDir(null), "AisyPrinting/projects")
        val file = File(dir, "undangan_${System.currentTimeMillis()}.json")
        file.writeText(obj.toString(2))
        Toast.makeText(this, "Proyek disimpan: ${file.name}", Toast.LENGTH_SHORT).show()
    }

    private fun openUndanganProjectDialog() {
        val dir = File(getExternalFilesDir(null), "AisyPrinting/projects")
        val files = dir.listFiles()?.filter { it.name.startsWith("undangan_") && it.extension == "json" }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) {
            Toast.makeText(this, "Belum ada proyek undangan tersimpan", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Buka Proyek Undangan")
            .setItems(files.map { it.name }.toTypedArray()) { _, idx ->
                val obj = JSONObject(files[idx].readText())
                isUpdatingUndanganFields = true
                spinnerTemplateBingkai.setSelection(obj.optInt("template", 0))
                spinnerKategoriUndangan.setSelection(obj.optInt("kategori", 0))
                etUndKeluargaAtas.setText(obj.optString("keluargaAtas"))
                etUndJudulAcara.setText(obj.optString("judul"))
                cbNoSumbangan.isChecked = obj.optBoolean("noSumbangan", true)
                etUndPembuka.setText(obj.optString("pembuka"))
                etUndNamaUtama.setText(obj.optString("namaUtama"))
                etUndSubAgenda2.setText(obj.optString("subAgenda2"))
                etUndNama2.setText(obj.optString("nama2"))
                etUndAgenda3.setText(obj.optString("agenda3"))
                etUndHari.setText(obj.optString("hari"))
                etUndTanggal.setText(obj.optString("tanggal"))
                etUndJam.setText(obj.optString("jam"))
                etUndTempat1.setText(obj.optString("tempat1"))
                etUndTempat2.setText(obj.optString("tempat2"))
                etUndKeluargaBawah.setText(obj.optString("keluargaBawah"))
                isUpdatingUndanganFields = false
                applyKategoriPreset(obj.optInt("kategori", 0))
                updateUndanganPreview()
            }
            .show()
    }

    // =====================================================================
    // TAB 3: SCAN DOKUMEN ML KIT & EDITOR PDF
    // =====================================================================
    private fun setupScanTab() {
        btnStartMlKitScan.setOnClickListener {
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()
            GmsDocumentScanning.getClient(options).getStartScanIntent(this)
                .addOnSuccessListener { intentSender ->
                    mlKitScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                }
                .addOnFailureListener {
                    pickScanGalleryLauncher.launch("image/*")
                }
        }

        btnImportScanGallery.setOnClickListener { pickScanGalleryLauncher.launch("image/*") }
        btnImportPdfToScan.setOnClickListener { pickPdfToScanLauncher.launch("application/pdf") }

        btnPrevScanPage.setOnClickListener {
            if (currentScanIndex > 0) {
                currentScanIndex--
                refreshScanPreview()
            }
        }
        btnNextScanPage.setOnClickListener {
            if (currentScanIndex < scanPages.lastIndex) {
                currentScanIndex++
                refreshScanPreview()
            }
        }

        spinnerScanFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val page = scanPages.getOrNull(currentScanIndex) ?: return
                page.filterMode = position
                refreshScanPreview()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnScanRotateLeft.setOnClickListener {
            val page = scanPages.getOrNull(currentScanIndex) ?: return@setOnClickListener
            page.rotationDeg = (page.rotationDeg + 270) % 360
            refreshScanPreview()
        }
        btnScanRotateRight.setOnClickListener {
            val page = scanPages.getOrNull(currentScanIndex) ?: return@setOnClickListener
            page.rotationDeg = (page.rotationDeg + 90) % 360
            refreshScanPreview()
        }
        btnMovePageUp.setOnClickListener {
            if (currentScanIndex > 0) {
                val tmp = scanPages[currentScanIndex - 1]
                scanPages[currentScanIndex - 1] = scanPages[currentScanIndex]
                scanPages[currentScanIndex] = tmp
                currentScanIndex--
                refreshScanPreview()
            }
        }
        btnMovePageDown.setOnClickListener {
            if (currentScanIndex in 0 until scanPages.lastIndex) {
                val tmp = scanPages[currentScanIndex + 1]
                scanPages[currentScanIndex + 1] = scanPages[currentScanIndex]
                scanPages[currentScanIndex] = tmp
                currentScanIndex++
                refreshScanPreview()
            }
        }
        btnDeleteScanPage.setOnClickListener {
            if (currentScanIndex in scanPages.indices) {
                scanPages.removeAt(currentScanIndex)
                currentScanIndex = if (scanPages.isEmpty()) -1 else min(currentScanIndex, scanPages.lastIndex)
                refreshScanPreview()
            }
        }

        btnSaveProjectScan.setOnClickListener { saveScanPagesAsPng() }
        btnLoadProjectScan.setOnClickListener { pickScanGalleryLauncher.launch("image/*") }
        btnSplitPdfScan.setOnClickListener { exportSplitScanPdfs() }
        btnPrintScanDoc.setOnClickListener { exportMergedScanPdf() }
    }

    private fun refreshScanPreview() {
        val page = scanPages.getOrNull(currentScanIndex)
        if (page == null) {
            tvScanPageIndicator.text = "Belum ada halaman (0 / 0)"
            ivPreviewScan.setImageDrawable(null)
            return
        }
        tvScanPageIndicator.text = "Halaman ${currentScanIndex + 1} / ${scanPages.size}"
        ivPreviewScan.setImageBitmap(renderScanPageBitmap(page, 1400))
    }

    private fun renderScanPageBitmap(page: ScanPage, maxDim: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(page.rotationDeg.toFloat()) }
        val rotated = Bitmap.createBitmap(
            page.sourceBitmap, 0, 0, page.sourceBitmap.width, page.sourceBitmap.height, matrix, true
        )
        val scale = min(1f, maxDim.toFloat() / max(rotated.width, rotated.height))
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                rotated, (rotated.width * scale).roundToInt(), (rotated.height * scale).roundToInt(), true
            )
        } else rotated

        val out = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (page.filterMode) {
            1 -> paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.25f) })
            2 -> paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            3 -> paint.colorFilter = ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        5f, 5f, 5f, 0f, -220f * 3f,
                        5f, 5f, 5f, 0f, -220f * 3f,
                        5f, 5f, 5f, 0f, -220f * 3f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        return out
    }

    private fun importPdfPages(uri: Uri) {
        val tmp = File(cacheDir, "import_${System.currentTimeMillis()}.pdf")
        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tmp).use { output -> input.copyTo(output) }
        }
        val pfd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        var added = 0
        for (i in 0 until renderer.pageCount) {
            val page = renderer.openPage(i)
            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
            page.close()
            scanPages.add(ScanPage(scanIdCounter++, bmp))
            added++
        }
        renderer.close()
        pfd.close()
        tmp.delete()
        if (added > 0) {
            currentScanIndex = scanPages.size - 1
            refreshScanPreview()
            Toast.makeText(this, "$added halaman PDF diimpor", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveScanPagesAsPng() {
        if (scanPages.isEmpty()) return
        val dir = File(getExternalFilesDir(null), "AisyPrinting/scans")
        scanPages.forEachIndexed { i, page ->
            val bmp = renderScanPageBitmap(page, 1800)
            FileOutputStream(File(dir, "scan_${System.currentTimeMillis()}_${i + 1}.png")).use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        Toast.makeText(this, "${scanPages.size} halaman disimpan ke folder scans", Toast.LENGTH_SHORT).show()
    }

    private fun exportMergedScanPdf() {
        if (scanPages.isEmpty()) return
        val isF4 = spinnerScanPaperSize.selectedItemPosition == 1
        val pageW = 595
        val pageH = if (isF4) 935 else 842
        val doc = PdfDocument()

        scanPages.forEachIndexed { index, scanPage ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create())
            val bmp = renderScanPageBitmap(scanPage, 1600)
            val dst = if (spinnerScanFitMode.selectedItemPosition == 1) {
                Rect(0, 0, pageW, pageH)
            } else {
                val scale = min(pageW.toFloat() / bmp.width, pageH.toFloat() / bmp.height)
                val dw = (bmp.width * scale).roundToInt()
                val dh = (bmp.height * scale).roundToInt()
                val left = (pageW - dw) / 2
                val top = (pageH - dh) / 2
                Rect(left, top, left + dw, top + dh)
            }
            page.canvas.drawBitmap(bmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            doc.finishPage(page)
        }
        savePdfDocument(doc, "Scan_${System.currentTimeMillis()}.pdf", "pdfs")
    }

    private fun exportSplitScanPdfs() {
        if (scanPages.isEmpty()) return
        val isF4 = spinnerScanPaperSize.selectedItemPosition == 1
        val pageW = 595
        val pageH = if (isF4) 935 else 842
        scanPages.forEachIndexed { idx, scanPage ->
            val doc = PdfDocument()
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val bmp = renderScanPageBitmap(scanPage, 1600)
            val scale = min(pageW.toFloat() / bmp.width, pageH.toFloat() / bmp.height)
            val dw = (bmp.width * scale).roundToInt()
            val dh = (bmp.height * scale).roundToInt()
            page.canvas.drawBitmap(
                bmp, null, Rect((pageW - dw) / 2, (pageH - dh) / 2, (pageW + dw) / 2, (pageH + dh) / 2), null
            )
            doc.finishPage(page)
            savePdfDocument(doc, "Split_Hal_${idx + 1}_${System.currentTimeMillis()}.pdf", "pdfs")
        }
    }

    // =====================================================================
    // TAB 4: POLAROID 30x45 CM (25 SLOT 6x9 CM, FOTO 5x7 CM)
    // =====================================================================
    private var sheetZoom = 1f
    private var sheetPanX = 0f
    private var sheetPanY = 0f

    private fun setupPolaroidTab() {
        setupPolaroidSheetPinchZoom()
        btnPick25Polaroid.setOnClickListener { pick25PolaroidLauncher.launch("image/*") }

        btnPolaroidRotateLeft.setOnClickListener {
            val slot = polaroidSlots[selectedPolaroidIndex]
            slot.rotationDeg = (slot.rotationDeg + 270) % 360
            renderPolaroidSheetCanvas()
        }
        btnPolaroidRotateRight.setOnClickListener {
            val slot = polaroidSlots[selectedPolaroidIndex]
            slot.rotationDeg = (slot.rotationDeg + 90) % 360
            renderPolaroidSheetCanvas()
        }
        btnPolaroidResetCrop.setOnClickListener {
            val slot = polaroidSlots[selectedPolaroidIndex]
            slot.zoom = 1f
            slot.panX = 0f
            slot.panY = 0f
            slot.cropRect = RectF(0f, 0f, 1f, 1f)
            renderPolaroidSheetCanvas()
        }
        btnPolaroidClearSlot.setOnClickListener {
            val slot = polaroidSlots[selectedPolaroidIndex]
            slot.originalBitmap = null
            slot.rotationDeg = 0
            slot.zoom = 1f
            slot.panX = 0f
            slot.panY = 0f
            slot.cropRect = RectF(0f, 0f, 1f, 1f)
            renderPolaroidSheetCanvas()
        }
        btnPolaroidCropDialog.setOnClickListener { showPolaroidCropDialog() }

        spinnerPolaroidFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (isUpdatingPolaroidControls) return
                polaroidSlots[selectedPolaroidIndex].filterMode = position
                renderPolaroidSheetCanvas()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (isUpdatingPolaroidControls) return
                val slot = polaroidSlots[selectedPolaroidIndex]
                slot.brightness = (seekPolaroidBrightness.progress - 100) * 2.55f
                slot.contrast = 0.5f + (seekPolaroidContrast.progress / 50f)
                tvPolaroidBrightnessVal.text = (seekPolaroidBrightness.progress - 100).toString()
                tvPolaroidContrastVal.text = (seekPolaroidContrast.progress - 50).toString()
                renderPolaroidSheetCanvas()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        seekPolaroidBrightness.setOnSeekBarChangeListener(listener)
        seekPolaroidContrast.setOnSeekBarChangeListener(listener)

        btnPrintPolaroidPdf.setOnClickListener { exportPolaroid30x45Pdf() }
        selectPolaroidSlot(0)
    }

    private fun selectPolaroidSlot(index: Int) {
        selectedPolaroidIndex = index.coerceIn(0, 24)
        val slot = polaroidSlots[selectedPolaroidIndex]
        tvPolaroidSelectedSlot.text = "Slot: #${selectedPolaroidIndex + 1} (6x9 / 5x7)"

        isUpdatingPolaroidControls = true
        spinnerPolaroidFilter.setSelection(slot.filterMode)
        seekPolaroidBrightness.progress = ((slot.brightness / 2.55f) + 100f).roundToInt().coerceIn(0, 200)
        seekPolaroidContrast.progress = ((slot.contrast - 0.5f) * 50f).roundToInt().coerceIn(0, 100)
        tvPolaroidBrightnessVal.text = (seekPolaroidBrightness.progress - 100).toString()
        tvPolaroidContrastVal.text = (seekPolaroidContrast.progress - 50).toString()
        isUpdatingPolaroidControls = false
    }

    private fun setupPolaroidSheetPinchZoom() {
        val scaleDetector = android.view.ScaleGestureDetector(
            this,
            object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                    sheetZoom = (sheetZoom * detector.scaleFactor).coerceIn(1f, 4f)
                    applyPolaroidSheetTransform()
                    return true
                }
            }
        )
        var lastX = 0f
        var lastY = 0f
        var isDragging = false

        polaroidCanvasContainer.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                    isDragging = sheetZoom > 1.02f
                }
                android.view.MotionEvent.ACTION_POINTER_DOWN -> {
                    isDragging = false
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    if (event.pointerCount == 1 && sheetZoom > 1.02f) {
                        if (!isDragging) {
                            lastX = event.x
                            lastY = event.y
                            isDragging = true
                        }
                        val dx = event.x - lastX
                        val dy = event.y - lastY
                        val maxX = (polaroidSheet30x45.width * (sheetZoom - 1f)) * 0.65f
                        val maxY = (polaroidSheet30x45.height * (sheetZoom - 1f)) * 0.65f
                        sheetPanX = (sheetPanX + dx).coerceIn(-maxX, maxX)
                        sheetPanY = (sheetPanY + dy).coerceIn(-maxY, maxY)
                        lastX = event.x
                        lastY = event.y
                        applyPolaroidSheetTransform()
                    }
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                    if (sheetZoom <= 1.02f) {
                        sheetZoom = 1f
                        sheetPanX = 0f
                        sheetPanY = 0f
                        applyPolaroidSheetTransform()
                    }
                }
            }
            true
        }
    }

    private fun applyPolaroidSheetTransform() {
        polaroidSheet30x45.pivotX = polaroidSheet30x45.width / 2f
        polaroidSheet30x45.pivotY = polaroidSheet30x45.height / 2f
        polaroidSheet30x45.scaleX = sheetZoom
        polaroidSheet30x45.scaleY = sheetZoom
        polaroidSheet30x45.translationX = sheetPanX
        polaroidSheet30x45.translationY = sheetPanY
    }

    private fun getCroppedPolaroidBitmap(slot: PolaroidSlotData): Bitmap? {
        val raw = slot.originalBitmap ?: return null
        val rotated = if (slot.rotationDeg != 0) {
            Bitmap.createBitmap(
                raw, 0, 0, raw.width, raw.height,
                Matrix().apply { postRotate(slot.rotationDeg.toFloat()) }, true
            )
        } else raw

        val r = slot.cropRect
        val left = (r.left * rotated.width).roundToInt().coerceIn(0, rotated.width - 1)
        val top = (r.top * rotated.height).roundToInt().coerceIn(0, rotated.height - 1)
        val right = (r.right * rotated.width).roundToInt().coerceIn(left + 1, rotated.width)
        val bottom = (r.bottom * rotated.height).roundToInt().coerceIn(top + 1, rotated.height)
        return Bitmap.createBitmap(rotated, left, top, right - left, bottom - top)
    }

    private fun renderPolaroidSheetCanvas() {
        polaroidSheet30x45.removeAllViews()
        val sheetW = max(polaroidSheet30x45.width, 240)
        val sheetH = max(polaroidSheet30x45.height, 360)
        val cols = 5
        val rows = 5
        val slotW = sheetW / cols
        val slotH = sheetH / rows

        for (i in 0 until 25) {
            val slot = polaroidSlots[i]
            val r = i / cols
            val c = i % cols

            val card = FrameLayout(this).apply {
                setBackgroundColor(Color.WHITE)
                val border = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    setStroke(
                        if (i == selectedPolaroidIndex) 3 else 1,
                        if (i == selectedPolaroidIndex) Color.parseColor("#D4AF37") else Color.LTGRAY
                    )
                }
                background = border
                setOnClickListener {
                    selectPolaroidSlot(i)
                    renderPolaroidSheetCanvas()
                    showPolaroidSlotActionDialog(i)
                }
                setOnLongClickListener {
                    selectPolaroidSlot(i)
                    renderPolaroidSheetCanvas()
                    showPolaroidCropDialog()
                    true
                }
            }

            val photoIv = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                val padX = (slotW * 0.08f).roundToInt()
                val padTop = (slotH * 0.07f).roundToInt()
                val padBottom = (slotH * 0.18f).roundToInt()
                val lp = FrameLayout.LayoutParams(
                    max(12, slotW - padX * 2),
                    max(16, slotH - padTop - padBottom)
                ).apply {
                    leftMargin = padX
                    topMargin = padTop
                }
                layoutParams = lp
                val cropped = getCroppedPolaroidBitmap(slot)
                if (cropped != null) {
                    setImageBitmap(cropped)
                    colorFilter = ColorMatrixColorFilter(buildPolaroidMatrix(slot))
                } else {
                    setBackgroundColor(Color.parseColor("#ECEFF4"))
                }
            }
            card.addView(photoIv)

            if (slot.originalBitmap == null) {
                val plusBadge = TextView(this).apply {
                    text = "+"
                    setTextColor(Color.parseColor("#374151"))
                    textSize = 18f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = android.view.Gravity.CENTER
                    setBackgroundColor(Color.parseColor("#33FFFFFF"))
                }
                card.addView(
                    plusBadge,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            }

            val lpCard = FrameLayout.LayoutParams(slotW, slotH).apply {
                leftMargin = c * slotW
                topMargin = r * slotH
            }
            slot.slotView = card
            slot.photoView = photoIv
            polaroidSheet30x45.addView(card, lpCard)
        }
        applyPolaroidSheetTransform()
    }

    private fun pickSinglePolaroidPhoto(index: Int) {
        pendingSinglePolaroidIndex = index.coerceIn(0, 24)
        pickSinglePolaroidLauncher.launch("image/*")
    }

    private fun showPolaroidSlotActionDialog(index: Int) {
        val slot = polaroidSlots[index]
        val hasPhoto = slot.originalBitmap != null
        val title = "Slot #${index + 1} (6x9 / 5x7)"

        if (!hasPhoto) {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage("Kolom ini masih kosong. Upload foto langsung?")
                .setPositiveButton("Upload Foto") { _, _ -> pickSinglePolaroidPhoto(index) }
                .setNegativeButton("Batal", null)
                .show()
            return
        }

        val options = arrayOf(
            "Ubah / Ganti Foto",
            "Crop & Geser Foto",
            "Putar 90° Searah Jarum Jam",
            "Reset Crop & Zoom",
            "Kosongkan Slot"
        )
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> pickSinglePolaroidPhoto(index)
                    1 -> showPolaroidCropDialog()
                    2 -> {
                        slot.rotationDeg = (slot.rotationDeg + 90) % 360
                        renderPolaroidSheetCanvas()
                    }
                    3 -> {
                        slot.zoom = 1f
                        slot.panX = 0f
                        slot.panY = 0f
                        slot.cropRect = RectF(0f, 0f, 1f, 1f)
                        renderPolaroidSheetCanvas()
                    }
                    4 -> {
                        slot.originalBitmap = null
                        slot.rotationDeg = 0
                        slot.zoom = 1f
                        slot.panX = 0f
                        slot.panY = 0f
                        slot.cropRect = RectF(0f, 0f, 1f, 1f)
                        renderPolaroidSheetCanvas()
                    }
                }
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showPolaroidCropDialog() {
        val slot = polaroidSlots[selectedPolaroidIndex]
        val raw = slot.originalBitmap
        if (raw == null) {
            Toast.makeText(this, "Slot ini belum memiliki foto", Toast.LENGTH_SHORT).show()
            return
        }

        val rotated = if (slot.rotationDeg != 0) {
            Bitmap.createBitmap(
                raw, 0, 0, raw.width, raw.height,
                Matrix().apply { postRotate(slot.rotationDeg.toFloat()) }, true
            )
        } else raw

        val targetRatio = 5f / 7f // rasio foto polaroid 5x7 cm
        val workingCrop = RectF(slot.cropRect)

        val cropView = object : View(this) {
            private var imgRect = RectF()
            private var activeHandle = -1 // 0=move, 1=TL, 2=TR, 3=BL, 4=BR
            private var lastTouchX = 0f
            private var lastTouchY = 0f
            private val dimPaint = Paint().apply { color = Color.parseColor("#99000000") }
            private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D4AF37")
                style = Paint.Style.STROKE
                strokeWidth = 5f
            }
            private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#AAFFFFFF")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                super.onSizeChanged(w, h, oldw, oldh)
                val pad = 28f
                val availW = max(100f, w - pad * 2)
                val availH = max(100f, h - pad * 2)
                val bmpRatio = rotated.width.toFloat() / rotated.height.toFloat()
                if (bmpRatio > availW / availH) {
                    val drawH = availW / bmpRatio
                    val top = (h - drawH) / 2f
                    imgRect.set(pad, top, w - pad, top + drawH)
                } else {
                    val drawW = availH * bmpRatio
                    val left = (w - drawW) / 2f
                    imgRect.set(left, pad, left + drawW, h - pad)
                }
            }

            private fun getCropScreenRect(): RectF {
                return RectF(
                    imgRect.left + workingCrop.left * imgRect.width(),
                    imgRect.top + workingCrop.top * imgRect.height(),
                    imgRect.left + workingCrop.right * imgRect.width(),
                    imgRect.top + workingCrop.bottom * imgRect.height()
                )
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                canvas.drawColor(Color.parseColor("#14171D"))
                canvas.drawBitmap(rotated, null, imgRect, bmpPaint)

                val cr = getCropScreenRect()
                // Gelapkan area luar crop
                canvas.drawRect(imgRect.left, imgRect.top, imgRect.right, cr.top, dimPaint)
                canvas.drawRect(imgRect.left, cr.bottom, imgRect.right, imgRect.bottom, dimPaint)
                canvas.drawRect(imgRect.left, cr.top, cr.left, cr.bottom, dimPaint)
                canvas.drawRect(cr.right, cr.top, imgRect.right, cr.bottom, dimPaint)

                // Grid 3x3
                for (k in 1..2) {
                    val gx = cr.left + cr.width() * k / 3f
                    val gy = cr.top + cr.height() * k / 3f
                    canvas.drawLine(gx, cr.top, gx, cr.bottom, gridPaint)
                    canvas.drawLine(cr.left, gy, cr.right, gy, gridPaint)
                }
                canvas.drawRect(cr, borderPaint)

                // Handle sudut
                val hs = 18f
                listOf(
                    cr.left to cr.top,
                    cr.right to cr.top,
                    cr.left to cr.bottom,
                    cr.right to cr.bottom
                ).forEach { (hx, hy) ->
                    canvas.drawRect(hx - hs, hy - hs, hx + hs, hy + hs, handlePaint)
                }
            }

            override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
                val cr = getCropScreenRect()
                val hitR = 48f
                when (event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        lastTouchX = event.x
                        lastTouchY = event.y
                        activeHandle = when {
                            kotlin.math.hypot(event.x - cr.left, event.y - cr.top) < hitR -> 1
                            kotlin.math.hypot(event.x - cr.right, event.y - cr.top) < hitR -> 2
                            kotlin.math.hypot(event.x - cr.left, event.y - cr.bottom) < hitR -> 3
                            kotlin.math.hypot(event.x - cr.right, event.y - cr.bottom) < hitR -> 4
                            cr.contains(event.x, event.y) -> 0
                            else -> -1
                        }
                        return activeHandle != -1
                    }
                    android.view.MotionEvent.ACTION_MOVE -> {
                        val dx = (event.x - lastTouchX) / imgRect.width()
                        val dy = (event.y - lastTouchY) / imgRect.height()
                        lastTouchX = event.x
                        lastTouchY = event.y

                        when (activeHandle) {
                            0 -> {
                                val w = workingCrop.width()
                                val h = workingCrop.height()
                                val nl = (workingCrop.left + dx).coerceIn(0f, 1f - w)
                                val nt = (workingCrop.top + dy).coerceIn(0f, 1f - h)
                                workingCrop.set(nl, nt, nl + w, nt + h)
                            }
                            1, 2, 3, 4 -> {
                                val delta = max(dx, dy)
                                val minSize = 0.15f
                                var nl = workingCrop.left
                                var nt = workingCrop.top
                                var nr = workingCrop.right
                                var nb = workingCrop.bottom
                                when (activeHandle) {
                                    1 -> { nl += delta; nt += delta }
                                    2 -> { nr += delta; nt -= delta }
                                    3 -> { nl -= delta; nb += delta }
                                    4 -> { nr += delta; nb += delta }
                                }
                                nl = nl.coerceIn(0f, nr - minSize)
                                nt = nt.coerceIn(0f, nb - minSize)
                                nr = nr.coerceIn(nl + minSize, 1f)
                                nb = nb.coerceIn(nt + minSize, 1f)
                                workingCrop.set(nl, nt, nr, nb)
                            }
                        }
                        invalidate()
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
        }
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnRatio5x7 = Button(this).apply {
            text = "Rasio 5x7"
            setOnClickListener {
                val imgRatio = rotated.width.toFloat() / rotated.height.toFloat()
                if (imgRatio > targetRatio) {
                    val normW = (targetRatio / imgRatio).coerceIn(0.15f, 1f)
                    val offset = (1f - normW) / 2f
                    workingCrop.set(offset, 0f, offset + normW, 1f)
                } else {
                    val normH = (imgRatio / targetRatio).coerceIn(0.15f, 1f)
                    val offset = (1f - normH) / 2f
                    workingCrop.set(0f, offset, 1f, offset + normH)
                }
                cropView.invalidate()
            }
        }
        val btnFull = Button(this).apply {
            text = "Full Foto"
            setOnClickListener {
                workingCrop.set(0f, 0f, 1f, 1f)
                cropView.invalidate()
            }
        }
        btnRow.addView(btnRatio5x7)
        btnRow.addView(btnFull)

        cropView.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            (resources.displayMetrics.heightPixels * 0.55f).roundToInt()
        )
        container.addView(btnRow)
        container.addView(cropView)

        AlertDialog.Builder(this)
            .setTitle("Crop & Geser Slot #${selectedPolaroidIndex + 1} (Tarik sudut / geser kotak)")
            .setView(container)
            .setPositiveButton("Terapkan Crop") { _, _ ->
                slot.cropRect.set(workingCrop)
                renderPolaroidSheetCanvas()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun exportPolaroid30x45Pdf() {
        val dpi = when (spinnerPolaroidDpi.selectedItemPosition) {
            1 -> 450
            2 -> 600
            else -> 300
        }
        val pageW = (30.0f / 2.54f * dpi).roundToInt()
        val pageH = (45.0f / 2.54f * dpi).roundToInt()

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val cols = 5
        val rows = 5
        val slotW = pageW / cols
        val slotH = pageH / rows

        for (i in 0 until 25) {
            val slot = polaroidSlots[i]
            val left = (i % cols) * slotW
            val top = (i / cols) * slotH

            val framePaint = Paint().apply {
                color = Color.LTGRAY
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRect(left.toFloat(), top.toFloat(), (left + slotW).toFloat(), (top + slotH).toFloat(), framePaint)

            val cropped = getCroppedPolaroidBitmap(slot)
            if (cropped != null) {
                val padX = (slotW * 0.08f).roundToInt()
                val padTop = (slotH * 0.07f).roundToInt()
                val padBottom = (slotH * 0.18f).roundToInt()
                val dst = Rect(left + padX, top + padTop, left + slotW - padX, top + slotH - padBottom)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(buildPolaroidMatrix(slot))
                }
                canvas.drawBitmap(cropped, null, dst, paint)
            }
        }
        doc.finishPage(page)
        savePdfDocument(doc, "Polaroid_30x45_${System.currentTimeMillis()}.pdf", "pdfs")
    }

    // =====================================================================
    // TAB 5: SURAT (SURATKU - F4 21x33.5 CM)
    // =====================================================================
    private fun setupSuratTab() {
        suratController = SuratkuTabController(
            activity = this,
            root = layoutTabSurat
        )
    }

    // =====================================================================
    // UTILITAS GAMBAR & PDF
    // =====================================================================
    private fun buildColorMatrix(brightness: Float, contrast: Float, saturation: Float): ColorMatrix {
        val cm = ColorMatrix()
        cm.setSaturation(saturation)
        val t = (1f - contrast) / 2f * 255f + brightness
        val cMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(cMatrix)
        return cm
    }

    private fun buildPolaroidMatrix(slot: PolaroidSlotData): ColorMatrix {
        val base = buildColorMatrix(slot.brightness, slot.contrast, 1f)
        val extra = ColorMatrix()
        when (slot.filterMode) {
            1 -> extra.set(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 8f,
                    0f, 1.02f, 0f, 0f, 2f,
                    0f, 0f, 0.86f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            2 -> extra.setSaturation(0f)
            3 -> extra.setSaturation(1.45f)
        }
        base.postConcat(extra)
        return base
    }

    private fun decodeBitmapFromUri(uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (_: Exception) {
            null
        }
    }

    private fun savePdfDocument(doc: PdfDocument, fileName: String, subDir: String) {
        val localDir = File(getExternalFilesDir(null), "AisyPrinting/$subDir").apply { mkdirs() }
        val localFile = File(localDir, fileName)
        FileOutputStream(localFile).use { doc.writeTo(it) }
        doc.close()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/AisyPrinting")
            }
            contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                contentResolver.openOutputStream(uri)?.use { out ->
                    localFile.inputStream().use { it.copyTo(out) }
                }
            }
        }
        Toast.makeText(this, "PDF tersimpan: $fileName", Toast.LENGTH_LONG).show()
    }
}
