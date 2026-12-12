package com.aan.cetakaan

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.*
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.*
import androidx.core.content.FileProvider
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : Activity() {

    // --- KOMPONEN NAVIGASI 3 TAB ---
    private lateinit var layoutTabPhoto: LinearLayout
    private lateinit var layoutTabUndangan: LinearLayout
    private lateinit var layoutTabScan: LinearLayout
    private lateinit var btnTabPhoto: Button
    private lateinit var btnTabUndangan: Button
    private lateinit var btnTabScan: Button

    // --- KOMPONEN TAB 1: PAS FOTO ---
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
    private val f4WidthCm = 21.5f
    private val f4HeightCm = 33.0f
    private val f4LandWidthCm = 33.0f
    private val f4LandHeightCm = 21.5f

    private val PICK_IMAGE_CODE = 101
    private val PICK_FRAME_CODE = 102
    private val SCAN_DOC_CODE = 103
    private val PICK_PDF_IMPORT_CODE = 104
    private val PICK_IMAGE_SCAN_CODE = 105

    // --- KOMPONEN TAB 2: UNDANGAN ---
    private lateinit var spinnerTemplateBingkai: Spinner
    private lateinit var spinnerKategoriUndangan: Spinner
    private lateinit var ivPreviewUndangan: ImageView

    private lateinit var boxKeluargaAtas: LinearLayout
    private lateinit var boxJudulAcara: LinearLayout
    private lateinit var boxSplitAgenda2: LinearLayout
    private lateinit var boxSplitAgenda3: LinearLayout

    private lateinit var etUndKeluargaAtas: EditText
    private lateinit var etUndJudulAcara: EditText
    private lateinit var cbNoSumbangan: CheckBox
    private lateinit var etUndPembuka: EditText
    private lateinit var lblNama1: TextView
    private lateinit var etUndNamaUtama: EditText
    private lateinit var lblSubAgenda2: TextView
    private lateinit var etUndSubAgenda2: EditText
    private lateinit var lblNama2: TextView
    private lateinit var etUndNama2: EditText
    private lateinit var etUndAgenda3: EditText

    private lateinit var etUndHari: EditText
    private lateinit var etUndTanggal: EditText
    private lateinit var etUndJam: EditText
    private lateinit var etUndTempat1: EditText
    private lateinit var etUndTempat2: EditText
    private lateinit var etUndKeluargaBawah: EditText

    private var activeTemplateIndex = 0
    private var customUndanganFrame: Bitmap? = null

    // --- KOMPONEN TAB 3: SCAN DOKUMEN & PDF EDITOR ---
    data class ScannedPage(
        val originalBitmap: Bitmap,
        var filterMode: Int = 0, // 0 = Asli, 1 = Bersih (Hapus Abu/Bayangan), 2 = Hitam Putih Tajam
        var rotationDeg: Int = 0, // 0, 90, 180, 270
        var paperMode: Int = 0   // 0 = Fit Kertas (Utuh), 1 = Fill/Crop Penuh
    )

    private val scannedPages = mutableListOf<ScannedPage>()
    private var currentScanIndex = 0

    private lateinit var ivPreviewScan: ImageView
    private lateinit var tvScanPageIndicator: TextView
    private lateinit var spinnerScanPaperSize: Spinner
    private lateinit var spinnerScanFilter: Spinner
    private lateinit var spinnerScanFitMode: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            runOnUiThread {
                showErrorDialog("Crash Terdeteksi:\n${throwable.javaClass.simpleName}: ${throwable.message}")
            }
        }

        try {
            setContentView(R.layout.activity_main)

            // --- ANIMASI INTRO OPENING LOGO ---
            val splashOverlay = findViewById<FrameLayout>(R.id.splashOverlay)
            val ivSplashLogo = findViewById<ImageView>(R.id.ivSplashLogo)
            val tvSplashTitle = findViewById<TextView>(R.id.tvSplashTitle)

            ivSplashLogo.animate()
                .alpha(1f)
                .setDuration(350L)
                .withEndAction {
                    ivSplashLogo.postDelayed({
                        splashOverlay.animate()
                            .alpha(0f)
                            .setDuration(350L)
                            .withEndAction {
                                splashOverlay.visibility = View.GONE
                            }
                            .start()
                    }, 300L)
                }
                .start()

            tvSplashTitle.animate()
                .alpha(1f)
                .setDuration(350L)
                .start()

            // --- INISIALISASI 3 TAB UTAMA ---
            layoutTabPhoto = findViewById(R.id.layoutTabPhoto)
            layoutTabUndangan = findViewById(R.id.layoutTabUndangan)
            layoutTabScan = findViewById(R.id.layoutTabScan)
            btnTabPhoto = findViewById(R.id.btnTabPhoto)
            btnTabUndangan = findViewById(R.id.btnTabUndangan)
            btnTabScan = findViewById(R.id.btnTabScan)

            btnTabPhoto.setOnClickListener { switchActiveTab(0) }
            btnTabUndangan.setOnClickListener {
                switchActiveTab(1)
                updateUndanganPreview()
            }
            btnTabScan.setOnClickListener {
                switchActiveTab(2)
                updateScanPreview()
            }

            initPhotoTab()
            initUndanganTab()
            initScanTab()

        } catch (e: Exception) {
            showErrorDialog("Error Layar Utama:\n${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun switchActiveTab(tabIndex: Int) {
        layoutTabPhoto.visibility = if (tabIndex == 0) View.VISIBLE else View.GONE
        layoutTabUndangan.visibility = if (tabIndex == 1) View.VISIBLE else View.GONE
        layoutTabScan.visibility = if (tabIndex == 2) View.VISIBLE else View.GONE

        val tabs = listOf(btnTabPhoto, btnTabUndangan, btnTabScan)
        tabs.forEachIndexed { idx, btn ->
            if (idx == tabIndex) {
                btn.setBackgroundResource(R.drawable.bg_btn_gold)
                btn.setTextColor(Color.parseColor("#111111"))
            } else {
                btn.setBackgroundResource(R.drawable.bg_btn_outline_dark)
                btn.setTextColor(Color.parseColor("#E9ECEF"))
            }
        }
    }

    // =========================================================================
    // TAB 1: PAS FOTO (A4)
    // =========================================================================
    private fun initPhotoTab() {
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
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
            startActivityForResult(Intent.createChooser(intent, "Pilih Foto"), PICK_IMAGE_CODE)
        }

        findViewById<Button>(R.id.btnDuplicate).setOnClickListener {
            val current = selectedPhoto ?: return@setOnClickListener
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
                current.rawBitmap, current.activeBitmap, current.widthCm, current.heightCm,
                current.brightness, current.contrast, current.saturation, nextX, nextY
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
                "Simpan PDF ke Documents/AisyPrinting/Pas_Foto",
                "Simpan PNG ke Pictures/AisyPrinting/Pas_Foto",
                "Cetak via Layanan Sistem Android (Print Spooler)"
            )
            AlertDialog.Builder(this)
                .setTitle("Pilih Output Pas Foto (A4)")
                .setItems(opsi) { _, which ->
                    val selectedDpiStr = spinnerDpi.selectedItem.toString().split(" ")[0]
                    val dpi = selectedDpiStr.toIntOrNull() ?: 300
                    val bmp = renderHighResA4Bitmap(dpi)
                    when (which) {
                        0 -> sendBitmapAsPdfToBrother(bmp, a4WidthCm, a4HeightCm, "AisyPrinting_PasFoto_A4")
                        1 -> saveSinglePagePdfToFolder(bmp, a4WidthCm, a4HeightCm, "Pas_Foto", "PasFoto_A4_${dpi}DPI")
                        2 -> saveBitmapPngToPictures(bmp, "Pas_Foto", "PasFoto_A4_${dpi}DPI")
                        3 -> printBitmapViaSystem(bmp, PrintAttributes.MediaSize.ISO_A4, "AisyPrinting_PasFoto_A4")
                    }
                }
                .show()
        }
    }

    // =========================================================================
    // TAB 2: UNDANGAN KENDUREN (3 TEMPLATE + SPLIT + SIMPAN/BUKA PROYEK)
    // =========================================================================
    private fun initUndanganTab() {
        spinnerTemplateBingkai = findViewById(R.id.spinnerTemplateBingkai)
        spinnerKategoriUndangan = findViewById(R.id.spinnerKategoriUndangan)
        ivPreviewUndangan = findViewById(R.id.ivPreviewUndangan)

        boxKeluargaAtas = findViewById(R.id.boxKeluargaAtas)
        boxJudulAcara = findViewById(R.id.boxJudulAcara)
        boxSplitAgenda2 = findViewById(R.id.boxSplitAgenda2)
        boxSplitAgenda3 = findViewById(R.id.boxSplitAgenda3)

        etUndKeluargaAtas = findViewById(R.id.etUndKeluargaAtas)
        etUndJudulAcara = findViewById(R.id.etUndJudulAcara)
        cbNoSumbangan = findViewById(R.id.cbNoSumbangan)
        etUndPembuka = findViewById(R.id.etUndPembuka)
        lblNama1 = findViewById(R.id.lblNama1)
        etUndNamaUtama = findViewById(R.id.etUndNamaUtama)
        lblSubAgenda2 = findViewById(R.id.lblSubAgenda2)
        etUndSubAgenda2 = findViewById(R.id.etUndSubAgenda2)
        lblNama2 = findViewById(R.id.lblNama2)
        etUndNama2 = findViewById(R.id.etUndNama2)
        etUndAgenda3 = findViewById(R.id.etUndAgenda3)

        etUndHari = findViewById(R.id.etUndHari)
        etUndTanggal = findViewById(R.id.etUndTanggal)
        etUndJam = findViewById(R.id.etUndJam)
        etUndTempat1 = findViewById(R.id.etUndTempat1)
        etUndTempat2 = findViewById(R.id.etUndTempat2)
        etUndKeluargaBawah = findViewById(R.id.etUndKeluargaBawah)

        val templateOptions = arrayOf(
            "Template 1: Tahlil / Tasyakuran / Maulid",
            "Template 2: Walimatul Ursy (+Split Khitan)",
            "Template 3: Aqiqah / Selapan / Tedhak Siten"
        )
        spinnerTemplateBingkai.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, templateOptions)

        spinnerTemplateBingkai.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                activeTemplateIndex = pos
                customUndanganFrame = null
                (ivPreviewUndangan as? ZoomableImageView)?.resetZoom()
                setupKategoriByTemplate(pos)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerKategoriUndangan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                applyKategoriPreset(activeTemplateIndex, pos)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateUndanganPreview()
            }
        }

        listOf(
            etUndKeluargaAtas, etUndJudulAcara, etUndPembuka, etUndNamaUtama,
            etUndSubAgenda2, etUndNama2, etUndAgenda3,
            etUndHari, etUndTanggal, etUndJam, etUndTempat1, etUndTempat2, etUndKeluargaBawah
        ).forEach { it.addTextChangedListener(watcher) }

        cbNoSumbangan.setOnCheckedChangeListener { _, _ -> updateUndanganPreview() }

        findViewById<Button>(R.id.btnLoadCustomFrame).setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
            startActivityForResult(Intent.createChooser(intent, "Pilih Bingkai Kosong dari Galeri"), PICK_FRAME_CODE)
        }

        findViewById<Button>(R.id.btnSaveProjectUndangan).setOnClickListener {
            showSaveUndanganProjectDialog()
        }

        findViewById<Button>(R.id.btnLoadProjectUndangan).setOnClickListener {
            showLoadProjectDialog(prefixFilter = "UND_")
        }

        findViewById<Button>(R.id.btnPrintUndangan).setOnClickListener {
            val opsi = arrayOf(
                "Langsung Cetak F4 (2 Undangan) via Brother Mobile Connect",
                "Simpan PDF F4 ke Documents/AisyPrinting/Undangan",
                "Simpan PNG F4 ke Pictures/AisyPrinting/Undangan"
            )
            AlertDialog.Builder(this)
                .setTitle("Output Undangan F4 Landscape (2-in-1)")
                .setItems(opsi) { _, which ->
                    val f4Bitmap = renderF4LandscapeDoubleUndangan(dpi = 300)
                    when (which) {
                        0 -> sendBitmapAsPdfToBrother(f4Bitmap, f4LandWidthCm, f4LandHeightCm, "AisyPrinting_Undangan_F4")
                        1 -> saveSinglePagePdfToFolder(f4Bitmap, f4LandWidthCm, f4LandHeightCm, "Undangan", "Undangan_F4")
                        2 -> saveBitmapPngToPictures(f4Bitmap, "Undangan", "Undangan_F4")
                    }
                }
                .show()
        }

        setupKategoriByTemplate(0)
    }

    private fun setupKategoriByTemplate(tplIndex: Int) {
        val listKategori = when (tplIndex) {
            0 -> arrayOf(
                "Tahlil 40 Hari",
                "Tahlil 100 Hari",
                "Tahlil 1000 Hari",
                "Tahlil & Haul",
                "Tahlil 1 Tahun",
                "Tahlil 2 Tahun",
                "Peringatan Maulid Nabi SAW",
                "Tasyakuran / Khotmil Qur'an"
            )
            1 -> arrayOf(
                "Walimatul Ursy (Pernikahan Tunggal)",
                "SPLIT 2 AGENDA: Walimatul Ursy & Walimatul Khitan"
            )
            else -> arrayOf(
                "Tasyakuran Aqiqah (Tunggal)",
                "Tasyakuran Selapan (Tunggal)",
                "Tasyakuran Tedhak Siten (Tunggal)",
                "SPLIT 2 AGENDA: Aqiqah & Selapan",
                "SPLIT 2 AGENDA: Aqiqah & Tedhak Siten",
                "SPLIT 3 AGENDA: Aqiqah, Selapan & Tedhak Siten"
            )
        }
        spinnerKategoriUndangan.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listKategori)
        if (tplIndex == 0) {
            spinnerKategoriUndangan.setSelection(2)
        } else {
            spinnerKategoriUndangan.setSelection(0)
        }
    }

    private fun applyKategoriPreset(tplIndex: Int, katIndex: Int) {
        boxKeluargaAtas.visibility = if (tplIndex == 0) View.VISIBLE else View.GONE
        boxJudulAcara.visibility = if (tplIndex == 1) View.GONE else View.VISIBLE
        boxSplitAgenda2.visibility = View.GONE
        boxSplitAgenda3.visibility = View.GONE

        when (tplIndex) {
            0 -> {
                lblNama1.text = "Nama Almarhum / Keterangan Utama:"
                cbNoSumbangan.isChecked = true
                when (katIndex) {
                    0 -> {
                        etUndJudulAcara.setText("Tahlil 40 Hari")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tahlil 40 Hari meninggalnya Almarhum :")
                    }
                    1 -> {
                        etUndJudulAcara.setText("Tahlil 100 Hari")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tahlil 100 Hari meninggalnya Almarhum :")
                    }
                    2 -> {
                        etUndJudulAcara.setText("Tahlil 1000 Hari")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tahlil 1000 Hari meninggalnya Almarhum :")
                    }
                    3 -> {
                        etUndJudulAcara.setText("Tahlil & Haul")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tahlil & Haul Almarhum :")
                    }
                    4 -> {
                        etUndJudulAcara.setText("Tahlil 1 Tahun")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tahlil 1 Tahun meninggalnya Almarhum :")
                    }
                    5 -> {
                        etUndJudulAcara.setText("Tahlil 2 Tahun")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tahlil 2 Tahun meninggalnya Almarhum :")
                    }
                    6 -> {
                        etUndJudulAcara.setText("Maulid Nabi SAW")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Peringatan Maulid Nabi Muhammad SAW")
                        etUndNamaUtama.setText("SHOLAWAT BERSAMA")
                        cbNoSumbangan.isChecked = false
                    }
                    7 -> {
                        etUndJudulAcara.setText("Tasyakuran")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tasyakuran keluarga kami :")
                        cbNoSumbangan.isChecked = false
                    }
                }
            }

            1 -> {
                lblNama1.text = "Nama Kedua Mempelai:"
                etUndNamaUtama.setText("Ahmad & Siti")
                cbNoSumbangan.isChecked = false
                if (katIndex == 0) {
                    etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Walimatul Ursy putra-putri kami :")
                } else {
                    boxSplitAgenda2.visibility = View.VISIBLE
                    etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Walimatul Ursy putra-putri kami :")
                    lblSubAgenda2.text = "Keterangan Agenda Ke-2 (Walimatul Khitan):"
                    etUndSubAgenda2.setText("Sekaligus Walimatul Khitan putra kami :")
                    lblNama2.text = "Nama Anak yang Dikhitan:"
                    etUndNama2.setText("Ananda Muhammad Rizki")
                }
            }

            2 -> {
                lblNama1.text = "Nama Putra / Putri (Agenda 1):"
                etUndNamaUtama.setText("Ananda Muhammad Al-Fatih")
                cbNoSumbangan.isChecked = false
                when (katIndex) {
                    0 -> {
                        etUndJudulAcara.setText("Walimatul Aqiqah")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tasyakuran Aqiqah putra-putri kami :")
                    }
                    1 -> {
                        etUndJudulAcara.setText("Tasyakuran Selapan")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tasyakuran Selapan putra-putri kami :")
                    }
                    2 -> {
                        etUndJudulAcara.setText("Tedhak Siten")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tasyakuran Tedhak Siten putra-putri kami :")
                    }
                    3 -> {
                        boxSplitAgenda2.visibility = View.VISIBLE
                        etUndJudulAcara.setText("Aqiqah & Selapan")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Aqiqah putra-putri kami :")
                        lblSubAgenda2.text = "Keterangan Agenda Ke-2 (Selapan):"
                        etUndSubAgenda2.setText("Sekaligus Tasyakuran Selapan :")
                        lblNama2.text = "Nama Anak Agenda Ke-2 (atau kosongkan jika anak sama):"
                        etUndNama2.setText("Ananda Muhammad Al-Fatih")
                    }
                    4 -> {
                        boxSplitAgenda2.visibility = View.VISIBLE
                        etUndJudulAcara.setText("Aqiqah & Tedhak Siten")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Aqiqah putra kami :")
                        lblSubAgenda2.text = "Keterangan Agenda Ke-2 (Tedhak Siten):"
                        etUndSubAgenda2.setText("Sekaligus Tedhak Siten putra-putri kami :")
                        lblNama2.text = "Nama Anak Tedhak Siten:"
                        etUndNama2.setText("Ananda Aisyah Azzahra")
                    }
                    5 -> {
                        boxSplitAgenda2.visibility = View.VISIBLE
                        boxSplitAgenda3.visibility = View.VISIBLE
                        etUndJudulAcara.setText("Aqiqah, Selapan & Tedhak Siten")
                        etUndPembuka.setText("Dengan memohon Ridho dan Rahmat Allah SWT,\nkami mengharap kehadiran Bapak/Saudara untuk\nmenghadiri acara Tasyakuran Aqiqah :")
                        lblSubAgenda2.text = "Agenda Ke-2 (Selapan):"
                        etUndSubAgenda2.setText("Sekaligus Selapan :")
                        lblNama2.text = "Nama Anak Selapan:"
                        etUndNama2.setText("Ananda Muhammad Al-Fatih")
                        etUndAgenda3.setText("Serta Tedhak Siten : Ananda Aisyah Azzahra")
                    }
                }
            }
        }
        updateUndanganPreview()
    }

    private fun updateUndanganPreview() {
        val previewBmp = renderF4LandscapeDoubleUndangan(dpi = 120)
        ivPreviewUndangan.setImageBitmap(previewBmp)
    }

    private fun renderSingleUndangan(widthPx: Int, heightPx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val resId = when (activeTemplateIndex) {
            0 -> R.drawable.bg_undangan_1
            1 -> R.drawable.bg_undangan_2
            else -> R.drawable.bg_undangan_3
        }
        val frameBmp = customUndanganFrame ?: try {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            BitmapFactory.decodeResource(resources, resId, opts)
        } catch (_: Exception) {
            null
        }

        if (frameBmp != null) {
            canvas.drawBitmap(frameBmp, null, Rect(0, 0, widthPx, heightPx), Paint(Paint.FILTER_BITMAP_FLAG))
        }

        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val serifItalic = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        val serifBoldItalic = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)

        val pBoldCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = serifBold
            textAlign = Paint.Align.CENTER
        }
        val pItalicCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = serifItalic
            textAlign = Paint.Align.CENTER
        }
        val pBoldItalicCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = serifBoldItalic
            textAlign = Paint.Align.CENTER
        }
        val pBoldItalicLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = serifBoldItalic
            textAlign = Paint.Align.LEFT
        }

        when (activeTemplateIndex) {
            0 -> {
                pBoldCenter.textSize = widthPx * 0.032f
                canvas.drawText(etUndKeluargaAtas.text.toString(), widthPx * 0.275f, heightPx * 0.088f, pBoldCenter)

                pBoldItalicCenter.textSize = widthPx * 0.043f
                canvas.drawText(etUndJudulAcara.text.toString(), widthPx * 0.27f, heightPx * 0.276f, pBoldItalicCenter)

                if (cbNoSumbangan.isChecked) {
                    val pSansBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.BLACK
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                        textSize = widthPx * 0.026f
                    }
                    canvas.drawText("TIDAK MENERIMA SUMBANGAN", widthPx * 0.72f, heightPx * 0.268f, pSansBold)
                }
            }
            1 -> {
                if (cbNoSumbangan.isChecked) {
                    val pSansBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.BLACK
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                        textSize = widthPx * 0.025f
                    }
                    canvas.drawText("TIDAK MENERIMA SUMBANGAN", widthPx * 0.36f, heightPx * 0.272f, pSansBold)
                }
            }
            2 -> {
                pBoldItalicCenter.textSize = widthPx * 0.038f
                canvas.drawText(etUndJudulAcara.text.toString(), widthPx * 0.50f, heightPx * 0.118f, pBoldItalicCenter)

                if (cbNoSumbangan.isChecked) {
                    val pSansBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.BLACK
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                        textSize = widthPx * 0.024f
                    }
                    canvas.drawText("TIDAK MENERIMA SUMBANGAN", widthPx * 0.50f, heightPx * 0.292f, pSansBold)
                }
            }
        }

        val isSplit2 = boxSplitAgenda2.visibility == View.VISIBLE
        val isSplit3 = boxSplitAgenda3.visibility == View.VISIBLE

        val salamY = when (activeTemplateIndex) {
            2 -> heightPx * 0.435f
            1 -> heightPx * 0.395f
            else -> heightPx * 0.386f
        }
        pBoldItalicCenter.textSize = widthPx * 0.028f
        canvas.drawText("Assalamu'alaikum Wr. Wb.", widthPx * 0.50f, salamY, pBoldItalicCenter)

        pItalicCenter.textSize = widthPx * 0.025f
        val pembukaLines = etUndPembuka.text.toString().split("\n")
        var curY = salamY + (heightPx * 0.036f)
        val lineSpacing = heightPx * 0.022f
        for (line in pembukaLines) {
            canvas.drawText(line.trim(), widthPx * 0.50f, curY, pItalicCenter)
            curY += lineSpacing
        }

        val pNamaBookAntiqua = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = serifBoldItalic
            textAlign = Paint.Align.CENTER
            textScaleX = 1.04f
            textSize = when {
                isSplit3 -> widthPx * 0.048f
                isSplit2 -> widthPx * 0.054f
                else -> widthPx * 0.068f
            }
        }
        curY += (heightPx * 0.032f)
        canvas.drawText(etUndNamaUtama.text.toString(), widthPx * 0.50f, curY, pNamaBookAntiqua)

        if (isSplit2) {
            curY += (heightPx * 0.028f)
            pItalicCenter.textSize = widthPx * 0.024f
            canvas.drawText(etUndSubAgenda2.text.toString(), widthPx * 0.50f, curY, pItalicCenter)

            val nama2Str = etUndNama2.text.toString().trim()
            if (nama2Str.isNotEmpty()) {
                curY += (heightPx * 0.036f)
                val pNama2BookAntiqua = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = serifBoldItalic
                    textAlign = Paint.Align.CENTER
                    textScaleX = 1.04f
                    textSize = if (isSplit3) widthPx * 0.044f else widthPx * 0.050f
                }
                canvas.drawText(nama2Str, widthPx * 0.50f, curY, pNama2BookAntiqua)
            }
        }

        if (isSplit3) {
            curY += (heightPx * 0.028f)
            pBoldItalicCenter.textSize = widthPx * 0.027f
            canvas.drawText(etUndAgenda3.text.toString(), widthPx * 0.50f, curY, pBoldItalicCenter)
        }

        val jadwalStartY = if (activeTemplateIndex == 0 && !isSplit2) {
            heightPx * 0.588f
        } else {
            (curY + heightPx * 0.052f).coerceAtLeast(heightPx * 0.625f)
        }

        pItalicCenter.textSize = widthPx * 0.024f
        canvas.drawText("Yang Insya Allah akan dilaksanakan pada :", widthPx * 0.50f, jadwalStartY - (heightPx * 0.026f), pItalicCenter)

        val rowStep = if (activeTemplateIndex == 0 && !isSplit2) heightPx * 0.0225f else heightPx * 0.0265f
        if (activeTemplateIndex == 0) {
            pBoldItalicLeft.textSize = widthPx * 0.027f
            val valX = widthPx * 0.345f
            canvas.drawText(etUndHari.text.toString(), valX, jadwalStartY, pBoldItalicLeft)
            canvas.drawText(etUndTanggal.text.toString(), valX, jadwalStartY + rowStep, pBoldItalicLeft)
            canvas.drawText(etUndJam.text.toString(), valX, jadwalStartY + rowStep * 2, pBoldItalicLeft)
            canvas.drawText(etUndTempat1.text.toString(), valX, jadwalStartY + rowStep * 3, pBoldItalicLeft)
            canvas.drawText(etUndTempat2.text.toString(), valX, jadwalStartY + rowStep * 4, pBoldItalicLeft)
        } else {
            val lblX = widthPx * 0.175f
            val colonX = widthPx * 0.315f
            val valX = widthPx * 0.340f
            pBoldItalicLeft.textSize = widthPx * 0.027f

            val rows = listOf(
                Pair("Hari", etUndHari.text.toString()),
                Pair("Tanggal", etUndTanggal.text.toString()),
                Pair("Jam", etUndJam.text.toString()),
                Pair("Tempat", etUndTempat1.text.toString()),
                Pair("", etUndTempat2.text.toString())
            )
            rows.forEachIndexed { idx, (label, value) ->
                val yPos = jadwalStartY + (rowStep * idx)
                if (label.isNotEmpty()) {
                    canvas.drawText(label, lblX, yPos, pBoldItalicLeft)
                    canvas.drawText(":", colonX, yPos, pBoldItalicLeft)
                }
                canvas.drawText(value, valX, yPos, pBoldItalicLeft)
            }
        }

        val penutupStartY = (jadwalStartY + rowStep * 5.3f).coerceAtMost(heightPx * 0.785f)
        pItalicCenter.textSize = widthPx * 0.0235f
        val penutupLines = listOf(
            "Merupakan suatu kehormatan dan kebahagiaan bagi kami apabila",
            "Bapak / Saudara berkenan hadir untuk memenuhi undangan kami,",
            "dan atas kehadirannya kami mengucapkan banyak terima kasih.",
            "Wassalamu'alaikum Wr. Wb."
        )
        var closeY = penutupStartY
        for (i in penutupLines.indices) {
            val paintToUse = if (i == 3) {
                pBoldItalicCenter.apply { textSize = widthPx * 0.027f }
            } else {
                pItalicCenter
            }
            canvas.drawText(penutupLines[i], widthPx * 0.50f, closeY, paintToUse)
            closeY += (heightPx * 0.023f)
        }

        val hormatY = (closeY + heightPx * 0.026f).coerceIn(heightPx * 0.855f, heightPx * 0.888f)
        pItalicCenter.textSize = widthPx * 0.024f
        canvas.drawText("Hormat Kami,", widthPx * 0.50f, hormatY, pItalicCenter)

        val pKelLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = serifBold
            textAlign = Paint.Align.CENTER
            textSize = widthPx * 0.025f
        }
        canvas.drawText("KELUARGA", widthPx * 0.50f, hormatY + (heightPx * 0.028f), pKelLabel)

        val pKelBawah = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = serifBold
            textAlign = Paint.Align.CENTER
            textSize = widthPx * 0.037f
            isUnderlineText = true
        }
        canvas.drawText(etUndKeluargaBawah.text.toString(), widthPx * 0.50f, hormatY + (heightPx * 0.058f), pKelBawah)

        return bmp
    }

    private fun renderF4LandscapeDoubleUndangan(dpi: Int): Bitmap {
        val f4PxW = ((f4LandWidthCm / 2.54f) * dpi).roundToInt()
        val f4PxH = ((f4LandHeightCm / 2.54f) * dpi).roundToInt()

        val sheet = Bitmap.createBitmap(f4PxW, f4PxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)

        val marginOuter = (0.5f / 2.54f) * dpi
        val centerGap = (0.6f / 2.54f) * dpi
        val singleW = ((f4PxW - (marginOuter * 2) - centerGap) / 2f).roundToInt()
        val singleH = (f4PxH - (marginOuter * 2)).roundToInt()

        val singleUndangan = renderSingleUndangan(singleW, singleH)

        canvas.drawBitmap(singleUndangan, marginOuter, marginOuter, null)
        canvas.drawBitmap(singleUndangan, marginOuter + singleW + centerGap, marginOuter, null)

        val cutPaint = Paint().apply {
            color = Color.GRAY
            style = Paint.Style.STROKE
            strokeWidth = (dpi / 150f).coerceAtLeast(1.5f)
            pathEffect = DashPathEffect(floatArrayOf(15f, 10f), 0f)
        }
        val midX = f4PxW / 2f
        canvas.drawLine(midX, 0f, midX, f4PxH.toFloat(), cutPaint)

        return sheet
    }

    // =========================================================================
    // TAB 3: SCAN DOKUMEN ML KIT & EDITOR PDF LANJUTAN
    // =========================================================================
    private fun initScanTab() {
        ivPreviewScan = findViewById(R.id.ivPreviewScan)
        tvScanPageIndicator = findViewById(R.id.tvScanPageIndicator)
        spinnerScanPaperSize = findViewById(R.id.spinnerScanPaperSize)
        spinnerScanFilter = findViewById(R.id.spinnerScanFilter)
        spinnerScanFitMode = findViewById(R.id.spinnerScanFitMode)

        spinnerScanPaperSize.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            arrayOf("A4 (21 x 29,7 cm)", "F4 / Folio (21,5 x 33 cm)")
        )
        spinnerScanFilter.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            arrayOf("Filter: Asli", "Filter: Bersih (Hapus Abu/Bayangan)", "Filter: Hitam Putih Tajam (Teks/Faktur)")
        )
        spinnerScanFitMode.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            arrayOf("Fit Kertas (Utuh)", "Crop Penuh (Fill Kertas)")
        )

        spinnerScanPaperSize.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                updateScanPreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerScanFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                if (scannedPages.isNotEmpty() && currentScanIndex in scannedPages.indices) {
                    scannedPages[currentScanIndex].filterMode = pos
                    updateScanPreview()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerScanFitMode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                if (scannedPages.isNotEmpty() && currentScanIndex in scannedPages.indices) {
                    scannedPages[currentScanIndex].paperMode = pos
                    updateScanPreview()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 1. Kamera Scan Dokumen ML Kit (SCANNER_MODE_FULL)
        findViewById<Button>(R.id.btnStartMlKitScan).setOnClickListener {
            launchMlKitDocumentScanner()
        }

        // 2. Import Gambar dari Galeri atau File PDF
        findViewById<Button>(R.id.btnImportScanGallery).setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
            startActivityForResult(Intent.createChooser(intent, "Pilih Foto Dokumen"), PICK_IMAGE_SCAN_CODE)
        }

        findViewById<Button>(R.id.btnImportPdfToScan).setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "application/pdf" }
            startActivityForResult(Intent.createChooser(intent, "Pilih File PDF"), PICK_PDF_IMPORT_CODE)
        }

        // 3. Navigasi Halaman & Reorder Pages
        findViewById<Button>(R.id.btnScanPrevPage).setOnClickListener {
            if (currentScanIndex > 0) {
                currentScanIndex--
                syncScanSpinnersToCurrentPage()
                updateScanPreview()
            }
        }
        findViewById<Button>(R.id.btnScanNextPage).setOnClickListener {
            if (currentScanIndex < scannedPages.size - 1) {
                currentScanIndex++
                syncScanSpinnersToCurrentPage()
                updateScanPreview()
            }
        }
        findViewById<Button>(R.id.btnScanMoveUp).setOnClickListener {
            if (scannedPages.size > 1 && currentScanIndex > 0) {
                Collections.swap(scannedPages, currentScanIndex, currentScanIndex - 1)
                currentScanIndex--
                updateScanPreview()
                Toast.makeText(this, "Halaman digeser naik", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<Button>(R.id.btnScanMoveDown).setOnClickListener {
            if (scannedPages.size > 1 && currentScanIndex < scannedPages.size - 1) {
                Collections.swap(scannedPages, currentScanIndex, currentScanIndex + 1)
                currentScanIndex++
                updateScanPreview()
                Toast.makeText(this, "Halaman digeser turun", Toast.LENGTH_SHORT).show()
            }
        }

        // 4. Rotate 90 Kiri / Kanan & Hapus Halaman
        findViewById<Button>(R.id.btnScanRotateLeft).setOnClickListener {
            if (scannedPages.isNotEmpty()) {
                val p = scannedPages[currentScanIndex]
                p.rotationDeg = (p.rotationDeg + 270) % 360
                updateScanPreview()
            }
        }
        findViewById<Button>(R.id.btnScanRotateRight).setOnClickListener {
            if (scannedPages.isNotEmpty()) {
                val p = scannedPages[currentScanIndex]
                p.rotationDeg = (p.rotationDeg + 90) % 360
                updateScanPreview()
            }
        }
        findViewById<Button>(R.id.btnScanDeletePage).setOnClickListener {
            if (scannedPages.isNotEmpty()) {
                scannedPages.removeAt(currentScanIndex)
                if (currentScanIndex >= scannedPages.size) {
                    currentScanIndex = (scannedPages.size - 1).coerceAtLeast(0)
                }
                syncScanSpinnersToCurrentPage()
                updateScanPreview()
                Toast.makeText(this, "Halaman dihapus", Toast.LENGTH_SHORT).show()
            }
        }

        // 5. Split PDF (Rentang Halaman / Pecah Tiap 1 Halaman)
        findViewById<Button>(R.id.btnScanSplitPdf).setOnClickListener {
            if (scannedPages.isEmpty()) {
                Toast.makeText(this, "Belum ada halaman dokumen untuk di-split", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            showSplitPdfDialog()
        }

        // 6. Simpan Proyek & Buka Proyek Scan
        findViewById<Button>(R.id.btnSaveProjectScan).setOnClickListener {
            if (scannedPages.isEmpty()) {
                Toast.makeText(this, "Belum ada dokumen untuk disimpan sebagai proyek", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            showSaveScanProjectDialog()
        }
        findViewById<Button>(R.id.btnLoadProjectScan).setOnClickListener {
            showLoadProjectDialog(prefixFilter = "SCAN_")
        }

        // 7. Cetak & Ekspor PDF / PNG Multi-Halaman
        findViewById<Button>(R.id.btnPrintScanDoc).setOnClickListener {
            if (scannedPages.isEmpty()) {
                Toast.makeText(this, "Belum ada halaman hasil scan", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val opsi = arrayOf(
                "Langsung Cetak Multi-Halaman via Brother Mobile Connect",
                "Simpan PDF ke Documents/AisyPrinting/Dokumen_Scan",
                "Simpan PNG Halaman Ini ke Pictures/AisyPrinting/Dokumen_Scan",
                "Simpan Semua Halaman ke PNG (Pictures/AisyPrinting/Dokumen_Scan)"
            )
            AlertDialog.Builder(this)
                .setTitle("Cetak / Ekspor Dokumen Scan (${scannedPages.size} Hal)")
                .setItems(opsi) { _, which ->
                    val isF4 = spinnerScanPaperSize.selectedItemPosition == 1
                    val wCm = if (isF4) f4WidthCm else a4WidthCm
                    val hCm = if (isF4) f4HeightCm else a4HeightCm
                    val labelPaper = if (isF4) "F4" else "A4"

                    when (which) {
                        0 -> {
                            val pdfFile = generateMultiPageScanPdfFile(0 until scannedPages.size, wCm, hCm, dpi = 220, "Scan_${labelPaper}")
                            if (pdfFile != null) openPdfWithBrother(pdfFile)
                        }
                        1 -> {
                            saveMultiPageScanPdfToDocuments(0 until scannedPages.size, wCm, hCm, dpi = 220, "Scan_${labelPaper}")
                        }
                        2 -> {
                            val bmp = renderScannedPageOnPaper(scannedPages[currentScanIndex], wCm, hCm, dpi = 250)
                            saveBitmapPngToPictures(bmp, "Dokumen_Scan", "Scan_${labelPaper}_Hal${currentScanIndex + 1}")
                        }
                        3 -> {
                            scannedPages.forEachIndexed { idx, page ->
                                val bmp = renderScannedPageOnPaper(page, wCm, hCm, dpi = 250)
                                saveBitmapPngToPictures(bmp, "Dokumen_Scan", "Scan_${labelPaper}_Hal${idx + 1}")
                            }
                            Toast.makeText(this, "${scannedPages.size} halaman PNG tersimpan di Pictures/AisyPrinting/Dokumen_Scan", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                .show()
        }

        updateScanPreview()
    }

    private fun launchMlKitDocumentScanner() {
        try {
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(30)
                .setResultFormats(
                    GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                    GmsDocumentScannerOptions.RESULT_FORMAT_PDF
                )
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()

            val scanner = GmsDocumentScanning.getClient(options)
            scanner.getStartScanIntent(this)
                .addOnSuccessListener { intentSender ->
                    startIntentSenderForResult(intentSender, SCAN_DOC_CODE, null, 0, 0, 0)
                }
                .addOnFailureListener { e ->
                    showErrorDialog("Gagal membuka kamera ML Kit Scanner:\n${e.message}\n\nPastikan Google Play Services aktif.")
                }
        } catch (e: Exception) {
            showErrorDialog("Error ML Kit Scanner: ${e.message}")
        }
    }

    private fun syncScanSpinnersToCurrentPage() {
        if (scannedPages.isEmpty() || currentScanIndex !in scannedPages.indices) return
        val page = scannedPages[currentScanIndex]
        spinnerScanFilter.setSelection(page.filterMode)
        spinnerScanFitMode.setSelection(page.paperMode)
    }

    private fun updateScanPreview() {
        if (scannedPages.isEmpty()) {
            tvScanPageIndicator.text = "Halaman: 0 / 0"
            ivPreviewScan.setImageBitmap(null)
            return
        }
        currentScanIndex = currentScanIndex.coerceIn(0, scannedPages.size - 1)
        tvScanPageIndicator.text = "Halaman: ${currentScanIndex + 1} / ${scannedPages.size}"

        val isF4 = spinnerScanPaperSize.selectedItemPosition == 1
        val wCm = if (isF4) f4WidthCm else a4WidthCm
        val hCm = if (isF4) f4HeightCm else a4HeightCm

        val previewBmp = renderScannedPageOnPaper(scannedPages[currentScanIndex], wCm, hCm, dpi = 110)
        ivPreviewScan.setImageBitmap(previewBmp)
    }

    private fun renderScannedPageOnPaper(page: ScannedPage, paperWCm: Float, paperHCm: Float, dpi: Int): Bitmap {
        val paperPxW = ((paperWCm / 2.54f) * dpi).roundToInt().coerceAtLeast(200)
        val paperPxH = ((paperHCm / 2.54f) * dpi).roundToInt().coerceAtLeast(280)

        // 1. Terapkan Rotasi
        val rotatedBmp = if (page.rotationDeg != 0) {
            val m = Matrix().apply { postRotate(page.rotationDeg.toFloat()) }
            Bitmap.createBitmap(page.originalBitmap, 0, 0, page.originalBitmap.width, page.originalBitmap.height, m, true)
        } else {
            page.originalBitmap
        }

        // 2. Gambar di atas kanvas ukuran presisi A4 / F4
        val sheet = Bitmap.createBitmap(paperPxW, paperPxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when (page.filterMode) {
            1 -> {
                // Mode Bersih: Tingkatkan kontras & kecerahan agar latar abu-abu/bayangan menjadi putih bersih
                val contrast = 1.45f
                val brightness = 38f
                val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
                val cm = ColorMatrix(floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                paint.colorFilter = ColorMatrixColorFilter(cm)
            }
            2 -> {
                // Mode Hitam Putih Tajam (Teks / Faktur / KTP)
                val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
                val contrast = 2.6f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 25f
                val thresholdMatrix = ColorMatrix(floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                grayMatrix.postConcat(thresholdMatrix)
                paint.colorFilter = ColorMatrixColorFilter(grayMatrix)
            }
        }

        val srcW = rotatedBmp.width.toFloat()
        val srcH = rotatedBmp.height.toFloat()
        val marginPx = if (page.paperMode == 0) (0.4f / 2.54f) * dpi else 0f
        val availW = paperPxW - (marginPx * 2f)
        val availH = paperPxH - (marginPx * 2f)

        val scale = if (page.paperMode == 0) {
            minOf(availW / srcW, availH / srcH)
        } else {
            maxOf(paperPxW / srcW, paperPxH / srcH)
        }

        val dstW = srcW * scale
        val dstH = srcH * scale
        val left = (paperPxW - dstW) / 2f
        val top = (paperPxH - dstH) / 2f

        canvas.drawBitmap(rotatedBmp, null, RectF(left, top, left + dstW, top + dstH), paint)
        return sheet
    }

    private fun showSplitPdfDialog() {
        val total = scannedPages.size
        val opsi = arrayOf(
            "Pecah Otomatis Tiap 1 Halaman (Menjadi $total File PDF)",
            "Pisahkan Rentang Halaman Tertentu (Misal: 1-2)"
        )
        AlertDialog.Builder(this)
            .setTitle("Split PDF (Total $total Halaman)")
            .setItems(opsi) { _, which ->
                val isF4 = spinnerScanPaperSize.selectedItemPosition == 1
                val wCm = if (isF4) f4WidthCm else a4WidthCm
                val hCm = if (isF4) f4HeightCm else a4HeightCm
                val labelPaper = if (isF4) "F4" else "A4"

                if (which == 0) {
                    for (i in 0 until total) {
                        saveMultiPageScanPdfToDocuments(i..i, wCm, hCm, dpi = 220, "Split_${labelPaper}_Hal${i + 1}")
                    }
                    Toast.makeText(this, "$total file PDF terpisah berhasil disimpan di Documents/AisyPrinting/Dokumen_Scan", Toast.LENGTH_LONG).show()
                } else {
                    val input = EditText(this).apply {
                        hint = "Contoh: 1-2 (maksimal $total)"
                        setText(if (total >= 2) "1-2" else "1-1")
                    }
                    val box = FrameLayout(this).apply {
                        setPadding(48, 20, 48, 10)
                        addView(input)
                    }
                    AlertDialog.Builder(this)
                        .setTitle("Masukkan Rentang Halaman")
                        .setMessage("Format: Awal-Akhir (Contoh: 1-2 dari total $total halaman)")
                        .setView(box)
                        .setPositiveButton("Split Sekarang") { _, _ ->
                            val raw = input.text.toString().trim()
                            val parts = raw.split("-")
                            val startPage = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 1
                            val endPage = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: startPage
                            val safeStart = startPage.coerceIn(1, total) - 1
                            val safeEnd = endPage.coerceIn(startPage.coerceIn(1, total), total) - 1

                            saveMultiPageScanPdfToDocuments(
                                safeStart..safeEnd, wCm, hCm, dpi = 220,
                                "Split_${labelPaper}_Hal${safeStart + 1}-${safeEnd + 1}"
                            )
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                }
            }
            .show()
    }

    private fun importPdfPagesToScan(uri: Uri) {
        try {
            val pfd = contentResolver.openFileDescriptor(uri, "r") ?: return
            val renderer = PdfRenderer(pfd)
            val count = renderer.pageCount.coerceAtMost(30)
            for (i in 0 until count) {
                val page = renderer.openPage(i)
                val scale = 2.0f
                val bmp = Bitmap.createBitmap(
                    (page.width * scale).roundToInt(),
                    (page.height * scale).roundToInt(),
                    Bitmap.Config.ARGB_8888
                )
                val c = Canvas(bmp)
                c.drawColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                scannedPages.add(ScannedPage(bmp))
            }
            renderer.close()
            pfd.close()
            currentScanIndex = (scannedPages.size - 1).coerceAtLeast(0)
            syncScanSpinnersToCurrentPage()
            updateScanPreview()
            Toast.makeText(this, "$count halaman PDF berhasil dimuat", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            showErrorDialog("Gagal membaca file PDF: ${e.message}")
        }
    }

    // =========================================================================
    // MANAJEMEN PENYIMPANAN FOLDER INTERNAL & PROYEK (Documents/AisyPrinting)
    // =========================================================================
    private fun getProjectStorageDir(): File {
        val baseDir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir
        val projDir = File(baseDir, "AisyPrinting/Project")
        if (!projDir.exists()) projDir.mkdirs()
        return projDir
    }

    private fun showSaveUndanganProjectDialog() {
        val input = EditText(this).apply {
            hint = "Nama proyek (misal: Tahlil_Bpk_Ahmad)"
            setText(etUndNamaUtama.text.toString().replace(" ", "_").take(25))
        }
        val box = FrameLayout(this).apply {
            setPadding(48, 20, 48, 10)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Simpan Proyek Undangan")
            .setMessage("Proyek akan disimpan ke folder AisyPrinting/Project/:")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val rawName = input.text.toString().trim().ifEmpty { "Undangan_${System.currentTimeMillis()}" }
                val safeName = rawName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                try {
                    val json = JSONObject().apply {
                        put("type", "UNDANGAN")
                        put("templateIndex", activeTemplateIndex)
                        put("kategoriIndex", spinnerKategoriUndangan.selectedItemPosition)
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
                    val file = File(getProjectStorageDir(), "UND_${safeName}.json")
                    file.writeText(json.toString())

                    // Duplikasi juga ke Public Documents/AisyPrinting/Project agar terlihat di File Manager HP
                    mirrorProjectJsonToPublicDocuments("UND_${safeName}.json", json.toString())

                    Toast.makeText(this, "Proyek Undangan tersimpan:\nAisyPrinting/Project/UND_${safeName}.json", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    showErrorDialog("Gagal menyimpan proyek: ${e.message}")
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showSaveScanProjectDialog() {
        val input = EditText(this).apply {
            hint = "Nama proyek scan (misal: Berkas_KK_KTP)"
            setText("Dokumen_Scan_${SimpleDateFormat("ddMM_HHmm", Locale.getDefault()).format(Date())}")
        }
        val box = FrameLayout(this).apply {
            setPadding(48, 20, 48, 10)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Simpan Proyek Scan Dokumen")
            .setMessage("Menyimpan ${scannedPages.size} halaman ke AisyPrinting/Project/:")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val rawName = input.text.toString().trim().ifEmpty { "Scan_${System.currentTimeMillis()}" }
                val safeName = rawName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                try {
                    val pagesArr = JSONArray()
                    scannedPages.forEach { page ->
                        val baos = ByteArrayOutputStream()
                        page.originalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                        val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                        val pObj = JSONObject().apply {
                            put("filterMode", page.filterMode)
                            put("rotationDeg", page.rotationDeg)
                            put("paperMode", page.paperMode)
                            put("imgBase64", b64)
                        }
                        pagesArr.put(pObj)
                    }
                    val root = JSONObject().apply {
                        put("type", "SCAN")
                        put("paperSizeIndex", spinnerScanPaperSize.selectedItemPosition)
                        put("pages", pagesArr)
                    }
                    val file = File(getProjectStorageDir(), "SCAN_${safeName}.json")
                    file.writeText(root.toString())
                    Toast.makeText(this, "Proyek Scan tersimpan:\nAisyPrinting/Project/SCAN_${safeName}.json", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    showErrorDialog("Gagal menyimpan proyek scan: ${e.message}")
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showLoadProjectDialog(prefixFilter: String) {
        val dir = getProjectStorageDir()
        val files = dir.listFiles { f -> f.name.startsWith(prefixFilter) && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

        if (files.isEmpty()) {
            Toast.makeText(this, "Belum ada proyek tersimpan di AisyPrinting/Project/", Toast.LENGTH_SHORT).show()
            return
        }

        val names = files.map { it.name.removePrefix(prefixFilter).removeSuffix(".json") }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih Proyek Tersimpan")
            .setItems(names) { _, which ->
                val chosenFile = files[which]
                try {
                    val json = JSONObject(chosenFile.readText())
                    if (prefixFilter == "UND_") {
                        val tplIdx = json.optInt("templateIndex", 0)
                        val katIdx = json.optInt("kategoriIndex", 0)
                        spinnerTemplateBingkai.setSelection(tplIdx)
                        spinnerKategoriUndangan.postDelayed({
                            if (katIdx < spinnerKategoriUndangan.count) {
                                spinnerKategoriUndangan.setSelection(katIdx)
                            }
                            etUndKeluargaAtas.setText(json.optString("keluargaAtas"))
                            etUndJudulAcara.setText(json.optString("judulAcara"))
                            cbNoSumbangan.isChecked = json.optBoolean("noSumbangan", false)
                            etUndPembuka.setText(json.optString("pembuka"))
                            etUndNamaUtama.setText(json.optString("namaUtama"))
                            etUndSubAgenda2.setText(json.optString("subAgenda2"))
                            etUndNama2.setText(json.optString("nama2"))
                            etUndAgenda3.setText(json.optString("agenda3"))
                            etUndHari.setText(json.optString("hari"))
                            etUndTanggal.setText(json.optString("tanggal"))
                            etUndJam.setText(json.optString("jam"))
                            etUndTempat1.setText(json.optString("tempat1"))
                            etUndTempat2.setText(json.optString("tempat2"))
                            etUndKeluargaBawah.setText(json.optString("keluargaBawah"))
                            updateUndanganPreview()
                        }, 150L)
                        Toast.makeText(this, "Proyek Undangan dimuat", Toast.LENGTH_SHORT).show()
                    } else if (prefixFilter == "SCAN_") {
                        scannedPages.clear()
                        spinnerScanPaperSize.setSelection(json.optInt("paperSizeIndex", 0))
                        val pagesArr = json.getJSONArray("pages")
                        for (i in 0 until pagesArr.length()) {
                            val pObj = pagesArr.getJSONObject(i)
                            val bytes = android.util.Base64.decode(pObj.getString("imgBase64"), android.util.Base64.DEFAULT)
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                                scannedPages.add(
                                    ScannedPage(
                                        originalBitmap = bmp,
                                        filterMode = pObj.optInt("filterMode", 0),
                                        rotationDeg = pObj.optInt("rotationDeg", 0),
                                        paperMode = pObj.optInt("paperMode", 0)
                                    )
                                )
                            }
                        }
                        currentScanIndex = 0
                        syncScanSpinnersToCurrentPage()
                        updateScanPreview()
                        Toast.makeText(this, "Proyek Scan (${scannedPages.size} hal) dimuat", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    showErrorDialog("Gagal membuka proyek: ${e.message}")
                }
            }
            .show()
    }

    private fun mirrorProjectJsonToPublicDocuments(fileName: String, content: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/AisyPrinting/Project")
                }
                val uri = contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "AisyPrinting/Project")
                if (!dir.exists()) dir.mkdirs()
                File(dir, fileName).writeText(content)
            }
        } catch (_: Exception) {
        }
    }

    private fun saveSinglePagePdfToFolder(bmp: Bitmap, widthCm: Float, heightCm: Float, subFolder: String, prefixName: String) {
        try {
            val pageWidthPts = ((widthCm / 2.54f) * 72f).roundToInt()
            val pageHeightPts = ((heightCm / 2.54f) * 72f).roundToInt()

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPts, pageHeightPts, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            page.canvas.drawBitmap(bmp, null, Rect(0, 0, pageWidthPts, pageHeightPts), null)
            pdfDocument.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "${prefixName}_$timeStamp.pdf"
            val relPath = "${Environment.DIRECTORY_DOCUMENTS}/AisyPrinting/$subFolder"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                }
                val uri = contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { out -> pdfDocument.writeTo(out) }
                    Toast.makeText(this, "PDF tersimpan di Documents/AisyPrinting/$subFolder:\n$fileName", Toast.LENGTH_LONG).show()
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "AisyPrinting/$subFolder")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out -> pdfDocument.writeTo(out) }
                Toast.makeText(this, "PDF tersimpan di Documents/AisyPrinting/$subFolder:\n$fileName", Toast.LENGTH_LONG).show()
            }
            pdfDocument.close()
        } catch (e: Exception) {
            showErrorDialog("Gagal menyimpan PDF: ${e.message}")
        }
    }

    private fun saveBitmapPngToPictures(bmp: Bitmap, subFolder: String, prefixName: String) {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "${prefixName}_$timeStamp.png"
            val relPath = "${Environment.DIRECTORY_PICTURES}/AisyPrinting/$subFolder"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                }
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    Toast.makeText(this, "PNG tersimpan di Pictures/AisyPrinting/$subFolder:\n$fileName", Toast.LENGTH_LONG).show()
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "AisyPrinting/$subFolder")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Toast.makeText(this, "PNG tersimpan di Pictures/AisyPrinting/$subFolder:\n$fileName", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            showErrorDialog("Gagal menyimpan PNG: ${e.message}")
        }
    }

    private fun generateMultiPageScanPdfFile(
        pageRange: IntRange, widthCm: Float, heightCm: Float, dpi: Int, prefixName: String
    ): File? {
        return try {
            val pageWidthPts = ((widthCm / 2.54f) * 72f).roundToInt()
            val pageHeightPts = ((heightCm / 2.54f) * 72f).roundToInt()
            val pdfDocument = PdfDocument()

            var pageNum = 1
            for (idx in pageRange) {
                if (idx !in scannedPages.indices) continue
                val pageBmp = renderScannedPageOnPaper(scannedPages[idx], widthCm, heightCm, dpi)
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPts, pageHeightPts, pageNum++).create()
                val page = pdfDocument.startPage(pageInfo)
                page.canvas.drawBitmap(pageBmp, null, Rect(0, 0, pageWidthPts, pageHeightPts), null)
                pdfDocument.finishPage(page)
            }

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val pdfFile = File(cacheDir, "${prefixName}_$timeStamp.pdf")
            FileOutputStream(pdfFile).use { out -> pdfDocument.writeTo(out) }
            pdfDocument.close()
            pdfFile
        } catch (e: Exception) {
            showErrorDialog("Gagal membuat PDF multi-halaman: ${e.message}")
            null
        }
    }

    private fun saveMultiPageScanPdfToDocuments(
        pageRange: IntRange, widthCm: Float, heightCm: Float, dpi: Int, prefixName: String
    ) {
        val tempFile = generateMultiPageScanPdfFile(pageRange, widthCm, heightCm, dpi, prefixName) ?: return
        try {
            val fileName = tempFile.name
            val relPath = "${Environment.DIRECTORY_DOCUMENTS}/AisyPrinting/Dokumen_Scan"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                }
                val uri = contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        tempFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    Toast.makeText(this, "PDF tersimpan di Documents/AisyPrinting/Dokumen_Scan:\n$fileName", Toast.LENGTH_LONG).show()
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "AisyPrinting/Dokumen_Scan")
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                tempFile.copyTo(outFile, overwrite = true)
                Toast.makeText(this, "PDF tersimpan di Documents/AisyPrinting/Dokumen_Scan:\n$fileName", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            showErrorDialog("Gagal menyimpan PDF ke Documents: ${e.message}")
        }
    }

    // =========================================================================
    // EKSPOR KE BROTHER MOBILE CONNECT & PRINT SPOOLER
    // =========================================================================
    private fun sendBitmapAsPdfToBrother(bmp: Bitmap, widthCm: Float, heightCm: Float, prefixName: String) {
        try {
            val pageWidthPts = ((widthCm / 2.54f) * 72f).roundToInt()
            val pageHeightPts = ((heightCm / 2.54f) * 72f).roundToInt()

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPts, pageHeightPts, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            page.canvas.drawBitmap(bmp, null, Rect(0, 0, pageWidthPts, pageHeightPts), null)
            pdfDocument.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val pdfFile = File(cacheDir, "${prefixName}_$timeStamp.pdf")
            FileOutputStream(pdfFile).use { out -> pdfDocument.writeTo(out) }
            pdfDocument.close()

            openPdfWithBrother(pdfFile)
        } catch (e: Exception) {
            showErrorDialog("Gagal membuka Brother Mobile Connect:\n${e.message}")
        }
    }

    private fun openPdfWithBrother(pdfFile: File) {
        val pdfUri: Uri = FileProvider.getUriForFile(this, "com.aan.cetakaan.fileprovider", pdfFile)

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
            if (installedBrotherPkg != null) setPackage(installedBrotherPkg)
        }

        try {
            startActivity(viewIntent)
        } catch (_: Exception) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdfUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (installedBrotherPkg != null) setPackage(installedBrotherPkg)
            }
            startActivity(Intent.createChooser(sendIntent, "Buka dengan Brother Mobile Connect"))
        }
    }

    private fun printBitmapViaSystem(bmp: Bitmap, mediaSize: PrintAttributes.MediaSize, jobName: String) {
        try {
            val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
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
                        .setMediaSize(mediaSize)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()

                    val pdfDocument = PrintedPdfDocument(this@MainActivity, attrs)
                    val page = pdfDocument.startPage(0)
                    page.canvas.drawBitmap(bmp, null, Rect(0, 0, page.canvas.width, page.canvas.height), null)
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
                .setMediaSize(mediaSize)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            printManager.print(jobName, printAdapter, printAttributes)
        } catch (e: Exception) {
            showErrorDialog("Error saat mencetak: ${e.message}")
        }
    }

    // =========================================================================
    // FUNGSI BANTU PAS FOTO & ACTIVITY RESULT
    // =========================================================================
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

        val seedCoords = listOf(Pair(2, 2), Pair(w - 3, 2), Pair(w / 2, 2), Pair(2, h / 3), Pair(w - 3, h / 3))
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
            .setMessage("Masukkan total jumlah pas foto ukuran ${sample.widthCm.toInt()}x${sample.heightCm.toInt()} cm:")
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
                sample.rawBitmap, sample.activeBitmap, sample.widthCm, sample.heightCm,
                sample.brightness, sample.contrast, sample.saturation, curX, curY
            )
            curX += itemW + gapPx
            placed++
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return

        when (requestCode) {
            PICK_IMAGE_CODE -> {
                val uri = data.data ?: return
                try {
                    val rawBitmap = loadOptimizedBitmap(uri)
                    if (rawBitmap != null) {
                        showInteractiveCropDialog(rawBitmap, pendingWidthCm, pendingHeightCm)
                    }
                } catch (e: Exception) {
                    showErrorDialog("Gagal memproses foto: ${e.message}")
                }
            }
            PICK_FRAME_CODE -> {
                val uri = data.data ?: return
                try {
                    customUndanganFrame = loadOptimizedBitmap(uri)
                    (ivPreviewUndangan as? ZoomableImageView)?.resetZoom()
                    updateUndanganPreview()
                    Toast.makeText(this, "Bingkai undangan dari galeri diterapkan", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    showErrorDialog("Gagal memuat bingkai: ${e.message}")
                }
            }
            SCAN_DOC_CODE -> {
                val result = GmsDocumentScanningResult.fromActivityResultIntent(data)
                val pages = result?.pages
                if (!pages.isNullOrEmpty()) {
                    for (page in pages) {
                        val bmp = loadOptimizedBitmap(page.imageUri)
                        if (bmp != null) {
                            scannedPages.add(ScannedPage(bmp))
                        }
                    }
                    currentScanIndex = (scannedPages.size - 1).coerceAtLeast(0)
                    syncScanSpinnersToCurrentPage()
                    updateScanPreview()
                    Toast.makeText(this, "${pages.size} halaman berhasil di-scan", Toast.LENGTH_SHORT).show()
                }
            }
            PICK_IMAGE_SCAN_CODE -> {
                val uri = data.data ?: return
                val bmp = loadOptimizedBitmap(uri)
                if (bmp != null) {
                    scannedPages.add(ScannedPage(bmp))
                    currentScanIndex = scannedPages.size - 1
                    syncScanSpinnersToCurrentPage()
                    updateScanPreview()
                }
            }
            PICK_PDF_IMPORT_CODE -> {
                val uri = data.data ?: return
                importPdfPagesToScan(uri)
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
                if (maxSide > 1800) {
                    val scale = 1800f / maxSide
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
        rawBmp: Bitmap, activeBmp: Bitmap, wCm: Float, hCm: Float,
        brightness: Float, contrast: Float, saturation: Float, posX: Float, posY: Float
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

        private val dimPaint = Paint().apply { color = Color.parseColor("#99000000"); style = Paint.Style.FILL }
        private val framePaint = Paint().apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 4f }
        private val gridPaint = Paint().apply { color = Color.parseColor("#88FFFFFF"); style = Paint.Style.STROKE; strokeWidth = 1.5f }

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
                MotionEvent.ACTION_DOWN -> { lastX = event.x; lastY = event.y }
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
