package com.aan.cetakaan

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SuratkuTabController(
    private val activity: Activity,
    private val root: LinearLayout
) {
    private data class LetterTemplate(
        val id: String,
        val category: String,
        val title: String,
        val defaultNumberPrefix: String,
        val defaultBody: String,
        val defaultClause: String,
        val legalNote: String
    )

    private data class PartyData(
        var name: String = "",
        var nik: String = "",
        var birthPlace: String = "",
        var birthDate: String = "",
        var gender: String = "Laki-laki",
        var job: String = "",
        var address: String = ""
    )

    private data class LetterProject(
        var title: String = "Surat Perjanjian Sewa Tanah",
        var category: String = "A. Surat Pertanahan",
        var templateId: String = "sewa_tanah",
        var kopMode: Int = 1, // 0=Tanpa kop, 1=Kop Desa, 2=Kop Kustom
        var kopLine1: String = "PEMERINTAH KABUPATEN PROBOLINGGO",
        var kopLine2: String = "KECAMATAN BANYUANYAR - DESA SENTULAN",
        var kopLine3: String = "Jl. Raya Sentulan No. 01, Kode Pos 67275",
        var docNumber: String = "474 / 01 / DS-STL / XII / 2026",
        var place: String = "Sentulan, Probolinggo",
        var dateText: String = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(Date()),
        var party1: PartyData = PartyData("Bapak Ahmad", "3513010101800001", "Probolinggo", "01-01-1980", "Laki-laki", "Petani", "Dsn. Krajan, Desa Sentulan"),
        var party2: PartyData = PartyData("Bapak Budi", "3513010202850002", "Probolinggo", "02-02-1985", "Laki-laki", "Wiraswasta", "Dsn. Barat, Desa Kedungsari"),
        var useParty3: Boolean = false,
        var party3: PartyData = PartyData(),
        var objectLocation: String = "Blok Sawah Lor, Desa Sentulan",
        var agreementValue: String = "Rp 5.000.000 / tahun",
        var durationText: String = "2 tahun",
        var paymentSystem: String = "Tunai di awal perjanjian",
        var witnessCount: Int = 2,
        var witnessNames: MutableList<String> = MutableList(7) { idx -> "Saksi ${idx + 1}" },
        var kadesTitle: String = "Kepala Desa Sentulan",
        var kadesName: String = "........................................",
        var paragraphs: MutableList<String> = mutableListOf(),
        var alignMode: Int = 0, // 0=Kiri, 1=Tengah, 2=Kanan, 3=Rata Kiri-Kanan
        var fontSizeSp: Float = 11f,
        var isBold: Boolean = false,
        var marginPt: Float = 48f,
        var zoomScale: Float = 1f
    )

    private val templates: List<LetterTemplate> = buildTemplates()
    private var project = LetterProject()
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private var isInitialized = false

    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerTemplate: Spinner
    private lateinit var spinnerKopMode: Spinner
    private lateinit var spinnerWitnessCount: Spinner
    private lateinit var etDocNumber: EditText
    private lateinit var etPlace: EditText
    private lateinit var etDate: EditText
    private lateinit var etParty1Name: EditText
    private lateinit var etParty1Nik: EditText
    private lateinit var etParty2Name: EditText
    private lateinit var etParty2Nik: EditText
    private lateinit var cbUseParty3: CheckBox
    private lateinit var etParty3Name: EditText
    private lateinit var etObjectLocation: EditText
    private lateinit var etAgreementValue: EditText
    private lateinit var etKopLine1: EditText
    private lateinit var etKopLine2: EditText
    private lateinit var etKadesName: EditText
    private lateinit var tvDocPreview: TextView
    private lateinit var tvPageInfo: TextView
    private lateinit var tvZoomInfo: TextView
    private lateinit var docPreviewContainer: LinearLayout

    fun onTabShown() {
        if (!isInitialized) {
            buildUi()
            loadTemplate(templates.first())
            isInitialized = true
        } else {
            refreshPreview()
        }
    }

    private fun buildUi() {
        root.removeAllViews()
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.parseColor("#12151B"))
        root.setPadding(12, 12, 12, 16)

        val scroll = ScrollView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }

        val header = TextView(activity).apply {
            text = "SURATKU — Editor Surat Perjanjian & Administrasi (F4 21 × 33,5 cm)"
            setTextColor(Color.parseColor("#F5C84C"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 8)
        }
        content.addView(header)

        // Baris aksi utama
        val actionRow1 = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        val btnSave = makeBtn("Simpan") { saveProjectJson() }
        val btnOpen = makeBtn("Buka") { showSavedProjectsDialog() }
        val btnUndo = makeBtn("Undo") { undo() }
        val btnRedo = makeBtn("Redo") { redo() }
        listOf(btnSave, btnOpen, btnUndo, btnRedo).forEach {
            actionRow1.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(2, 2, 2, 2)
            })
        }
        content.addView(actionRow1)

        val actionRow2 = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        val btnExportPdf = makeBtn("PDF F4") { exportPdfF4() }
        val btnExportPng = makeBtn("PNG F4") { exportPngF4() }
        val btnAddClause = makeBtn("+ Pasal") { addClauseDialog() }
        val btnEditWitness = makeBtn("Saksi") { editWitnessDialog() }
        listOf(btnExportPdf, btnExportPng, btnAddClause, btnEditWitness).forEach {
            actionRow2.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(2, 2, 2, 2)
            })
        }
        content.addView(actionRow2)

        // Kategori & Template
        val categories = templates.map { it.category }.distinct()
        spinnerCategory = Spinner(activity)
        spinnerTemplate = Spinner(activity)
        spinnerKopMode = Spinner(activity)
        spinnerWitnessCount = Spinner(activity)

        bindSpinner(spinnerCategory, categories) { catIdx ->
            val cat = categories[catIdx]
            val filtered = templates.filter { it.category == cat }
            bindSpinner(spinnerTemplate, filtered.map { it.title }) { tIdx ->
                val chosen = filtered.getOrNull(tIdx) ?: return@bindSpinner
                loadTemplate(chosen)
            }
        }
        bindSpinner(spinnerKopMode, listOf("Tanpa Kop", "Kop Desa", "Kop Kustom")) { pos ->
            pushUndo()
            project.kopMode = pos
            refreshPreview()
        }
        bindSpinner(spinnerWitnessCount, listOf("2 Saksi", "3 Saksi", "4 Saksi", "5 Saksi", "6 Saksi", "7 Saksi")) { pos ->
            pushUndo()
            project.witnessCount = pos + 2
            refreshPreview()
        }

        content.addView(makeLabel("Kategori Surat (32 Template Offline)"))
        content.addView(spinnerCategory)
        content.addView(makeLabel("Jenis Template Surat"))
        content.addView(spinnerTemplate)

        val kopWitnessRow = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        kopWitnessRow.addView(spinnerKopMode, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        kopWitnessRow.addView(spinnerWitnessCount, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(kopWitnessRow)

        // Kop & Nomor Surat
        etKopLine1 = makeInput("Kop Baris 1 (Kabupaten / Instansi)", project.kopLine1)
        etKopLine2 = makeInput("Kop Baris 2 (Kecamatan / Desa)", project.kopLine2)
        etDocNumber = makeInput("Nomor Surat", project.docNumber)
        etPlace = makeInput("Tempat Pembuatan", project.place)
        etDate = makeInput("Tanggal Surat", project.dateText)
        content.addView(etKopLine1)
        content.addView(etKopLine2)
        content.addView(etDocNumber)
        content.addView(etPlace)
        content.addView(etDate)

        // Identitas Pihak 1 & 2 & 3
        etParty1Name = makeInput("Nama Pihak Pertama", project.party1.name)
        etParty1Nik = makeInput("NIK Pihak Pertama", project.party1.nik)
        etParty2Name = makeInput("Nama Pihak Kedua", project.party2.name)
        etParty2Nik = makeInput("NIK Pihak Kedua", project.party2.nik)
        cbUseParty3 = CheckBox(activity).apply {
            text = "Aktifkan Pihak Ketiga (Opsional)"
            setTextColor(Color.WHITE)
            isChecked = project.useParty3
            setOnCheckedChangeListener { _, checked ->
                pushUndo()
                project.useParty3 = checked
                etParty3Name.visibility = if (checked) View.VISIBLE else View.GONE
                refreshPreview()
            }
        }
        etParty3Name = makeInput("Nama Pihak Ketiga", project.party3.name).apply {
            visibility = if (project.useParty3) View.VISIBLE else View.GONE
        }
        etObjectLocation = makeInput("Lokasi / Objek Perjanjian", project.objectLocation)
        etAgreementValue = makeInput("Nilai / Harga / Jangka Waktu", project.agreementValue)
        etKadesName = makeInput("Nama Kepala Desa / Lurah", project.kadesName)

        listOf(
            etParty1Name, etParty1Nik, etParty2Name, etParty2Nik,
            cbUseParty3, etParty3Name, etObjectLocation, etAgreementValue, etKadesName
        ).forEach { content.addView(it) }

        val btnApplyForm = makeBtn("Terapkan Data Formulir ke Dokumen") {
            applyFormToProject()
        }
        content.addView(btnApplyForm)

        // Zoom & Navigasi Dokumen
        val zoomRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 4)
        }
        val btnZoomOut = makeBtn("Zoom -") {
            project.zoomScale = (project.zoomScale - 0.15f).coerceIn(0.6f, 1.8f)
            applyZoom()
        }
        val btnZoomReset = makeBtn("100%") {
            project.zoomScale = 1f
            applyZoom()
        }
        val btnZoomIn = makeBtn("Zoom +") {
            project.zoomScale = (project.zoomScale + 0.15f).coerceIn(0.6f, 1.8f)
            applyZoom()
        }
        tvZoomInfo = TextView(activity).apply {
            text = "100%"
            setTextColor(Color.WHITE)
            setPadding(8, 0, 8, 0)
        }
        tvPageInfo = TextView(activity).apply {
            text = "Hal 1"
            setTextColor(Color.parseColor("#F5C84C"))
        }
        zoomRow.addView(btnZoomOut)
        zoomRow.addView(btnZoomReset)
        zoomRow.addView(btnZoomIn)
        zoomRow.addView(tvZoomInfo)
        zoomRow.addView(tvPageInfo)
        content.addView(zoomRow)

        // Dokumen F4 Editable (bukan 1 gambar)
        docPreviewContainer = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(20, 24, 20, 24)
        }
        tvDocPreview = TextView(activity).apply {
            setTextColor(Color.BLACK)
            textSize = 11f
            setTextIsSelectable(true)
            setOnClickListener { showDirectTextEditorDialog() }
        }
        docPreviewContainer.addView(tvDocPreview)
        content.addView(docPreviewContainer)

        scroll.addView(content)
        root.addView(scroll)
    }

    private fun applyFormToProject() {
        pushUndo()
        project.kopLine1 = etKopLine1.text.toString().trim()
        project.kopLine2 = etKopLine2.text.toString().trim()
        project.docNumber = etDocNumber.text.toString().trim()
        project.place = etPlace.text.toString().trim()
        project.dateText = etDate.text.toString().trim()
        project.party1.name = etParty1Name.text.toString().trim()
        project.party1.nik = etParty1Nik.text.toString().trim()
        project.party2.name = etParty2Name.text.toString().trim()
        project.party2.nik = etParty2Nik.text.toString().trim()
        project.party3.name = etParty3Name.text.toString().trim()
        project.objectLocation = etObjectLocation.text.toString().trim()
        project.agreementValue = etAgreementValue.text.toString().trim()
        project.kadesName = etKadesName.text.toString().trim()
        refreshPreview()
        Toast.makeText(activity, "Data formulir diperbarui pada dokumen F4", Toast.LENGTH_SHORT).show()
    }

    private fun loadTemplate(tpl: LetterTemplate) {
        pushUndo()
        project.title = tpl.title.uppercase(Locale.getDefault())
        project.category = tpl.category
        project.templateId = tpl.id
        project.docNumber = "${tpl.defaultNumberPrefix} / XII / 2026"
        project.paragraphs = mutableListOf(
            tpl.defaultBody,
            tpl.defaultClause,
            "Catatan: Format ini merupakan contoh umum administrasi/perjanjian dan perlu disesuaikan dengan ketentuan hukum yang berlaku."
        )
        if (::etDocNumber.isInitialized) {
            etDocNumber.setText(project.docNumber)
        }
        refreshPreview()
    }

    private fun buildDocumentText(): String {
        val sb = StringBuilder()
        if (project.kopMode != 0) {
            sb.appendLine(project.kopLine1.uppercase(Locale.getDefault()))
            sb.appendLine(project.kopLine2.uppercase(Locale.getDefault()))
            if (project.kopMode == 2) sb.appendLine(project.kopLine3)
            sb.appendLine("--------------------------------------------------")
        }
        sb.appendLine(project.title)
        sb.appendLine("Nomor: ${project.docNumber}")
        sb.appendLine()
        sb.appendLine("Pada hari ini, ${project.dateText}, bertempat di ${project.place}, yang bertanda tangan di bawah ini:")
        sb.appendLine("1. Pihak Pertama: ${project.party1.name} (NIK: ${project.party1.nik}, Alamat: ${project.party1.address})")
        sb.appendLine("2. Pihak Kedua  : ${project.party2.name} (NIK: ${project.party2.nik}, Alamat: ${project.party2.address})")
        if (project.useParty3) {
            sb.appendLine("3. Pihak Ketiga : ${project.party3.name} (NIK: ${project.party3.nik}, Alamat: ${project.party3.address})")
        }
        sb.appendLine("Objek/Lokasi: ${project.objectLocation} | Nilai/Ketentuan: ${project.agreementValue}")
        sb.appendLine()
        project.paragraphs.forEachIndexed { i, p ->
            sb.appendLine("Pasal ${i + 1}")
            sb.appendLine(p)
            sb.appendLine()
        }
        sb.appendLine("PARA PIHAK")
        sb.appendLine("Pihak Pertama: ${project.party1.name}    Pihak Kedua: ${project.party2.name}")
        if (project.useParty3) {
            sb.appendLine("Pihak Ketiga: ${project.party3.name}")
        }
        sb.appendLine()
        sb.appendLine("SAKSI-SAKSI (${project.witnessCount} Orang)")
        for (i in 0 until project.witnessCount) {
            val wName = project.witnessNames.getOrElse(i) { "Saksi ${i + 1}" }
            sb.appendLine("${i + 1}. (ttd) ___________________  Nama: $wName")
        }
        sb.appendLine()
        sb.appendLine("Mengetahui,")
        sb.appendLine(project.kadesTitle)
        sb.appendLine("(ttd / stempel)")
        sb.appendLine(project.kadesName)
        return sb.toString()
    }

    private fun refreshPreview() {
        if (!::tvDocPreview.isInitialized) return
        val fullText = buildDocumentText()
        tvDocPreview.text = fullText
        val estPages = (fullText.length / 1900).coerceAtLeast(1)
        tvPageInfo.text = "Hal 1/$estPages (Tap teks untuk edit langsung)"
        applyZoom()
    }

    private fun applyZoom() {
        if (!::docPreviewContainer.isInitialized) return
        docPreviewContainer.scaleX = project.zoomScale
        docPreviewContainer.scaleY = project.zoomScale
        tvZoomInfo.text = "${(project.zoomScale * 100).toInt()}%"
    }

    private fun showDirectTextEditorDialog() {
        val input = EditText(activity).apply {
            setText(tvDocPreview.text.toString())
            minLines = 12
            gravity = Gravity.TOP or Gravity.START
        }
        AlertDialog.Builder(activity)
            .setTitle("Edit Isi Dokumen Langsung")
            .setView(input)
            .setPositiveButton("Simpan Perubahan") { _, _ ->
                pushUndo()
                project.paragraphs = mutableListOf(input.text.toString())
                tvDocPreview.text = input.text.toString()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun addClauseDialog() {
        val input = EditText(activity).apply { hint = "Tulis isi pasal / paragraf baru..." }
        AlertDialog.Builder(activity)
            .setTitle("Tambah Pasal / Paragraf")
            .setView(input)
            .setPositiveButton("Tambah") { _, _ ->
                val txt = input.text.toString().trim()
                if (txt.isNotEmpty()) {
                    pushUndo()
                    project.paragraphs.add(txt)
                    refreshPreview()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun editWitnessDialog() {
        val names = (0 until project.witnessCount).map { project.witnessNames.getOrElse(it) { "Saksi ${it + 1}" } }
        val input = EditText(activity).apply { setText(names.joinToString("\\n")) }
        AlertDialog.Builder(activity)
            .setTitle("Nama Saksi (1 baris = 1 saksi)")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                pushUndo()
                val lines = input.text.toString().split("\\n").map { it.trim() }.filter { it.isNotEmpty() }
                for (i in 0 until 7) {
                    project.witnessNames[i] = lines.getOrElse(i) { "Saksi ${i + 1}" }
                }
                refreshPreview()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun pushUndo() {
        undoStack.addLast(toJson().toString())
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(toJson().toString())
        fromJson(JSONObject(undoStack.removeLast()))
        refreshPreview()
    }

    private fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(toJson().toString())
        fromJson(JSONObject(redoStack.removeLast()))
        refreshPreview()
    }

    private fun saveProjectJson() {
        val dir = File(activity.getExternalFilesDir(null), "AisyPrinting/projects").apply { mkdirs() }
        val file = File(dir, "suratku_${System.currentTimeMillis()}.json")
        file.writeText(toJson().toString(2))
        Toast.makeText(activity, "Proyek tersimpan: ${file.name}", Toast.LENGTH_SHORT).show()
    }

    private fun showSavedProjectsDialog() {
        val dir = File(activity.getExternalFilesDir(null), "AisyPrinting/projects")
        val files = dir.listFiles()?.filter { it.name.startsWith("suratku_") && it.extension == "json" }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) {
            Toast.makeText(activity, "Belum ada proyek SURATKU tersimpan", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(activity)
            .setTitle("Buka Proyek SURATKU")
            .setItems(files.map { it.name }.toTypedArray()) { _, idx ->
                fromJson(JSONObject(files[idx].readText()))
                refreshPreview()
            }
            .show()
    }

    // F4 ukuran asli 21 x 33,5 cm dalam points (1 cm = 28.3465 pt) -> 595 x 950 pt
    private fun exportPdfF4() {
        val pageW = 595
        val pageH = 950
        val doc = PdfDocument()
        val lines = buildDocumentText().split("\\n")
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
        }
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var y = 56f

        for (line in lines) {
            if (y > pageH - 56f) {
                page.canvas.drawText("Hal $pageNum", pageW - 90f, pageH - 24f, paint)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                y = 56f
            }
            page.canvas.drawText(line.take(96), 44f, y, paint)
            y += 17f
        }
        page.canvas.drawText("Hal $pageNum", pageW - 90f, pageH - 24f, paint)
        doc.finishPage(page)

        val fileName = "Suratku_F4_${System.currentTimeMillis()}.pdf"
        val localDir = File(activity.getExternalFilesDir(null), "AisyPrinting/pdfs").apply { mkdirs() }
        val localFile = File(localDir, fileName)
        FileOutputStream(localFile).use { doc.writeTo(it) }
        doc.close()
        copyToDownloads(localFile, fileName, "application/pdf")
        Toast.makeText(activity, "PDF F4 tersimpan: $fileName", Toast.LENGTH_LONG).show()
    }

    private fun exportPngF4() {
        val bmp = android.graphics.Bitmap.createBitmap(1240, 1978, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 22f
        }
        var y = 80f
        for (line in buildDocumentText().split("\\n").take(76)) {
            canvas.drawText(line.take(96), 72f, y, paint)
            y += 25f
        }
        val fileName = "Suratku_F4_${System.currentTimeMillis()}.png"
        val localDir = File(activity.getExternalFilesDir(null), "AisyPrinting/pngs").apply { mkdirs() }
        val localFile = File(localDir, fileName)
        FileOutputStream(localFile).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        copyToDownloads(localFile, fileName, "image/png")
        Toast.makeText(activity, "PNG F4 tersimpan: $fileName", Toast.LENGTH_LONG).show()
    }

    private fun copyToDownloads(src: File, fileName: String, mime: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/AisyPrinting")
            }
            activity.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                activity.contentResolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { it.copyTo(out) }
                }
            }
        }
    }

    private fun toJson(): JSONObject = JSONObject().apply {
        put("title", project.title)
        put("category", project.category)
        put("templateId", project.templateId)
        put("kopMode", project.kopMode)
        put("kopLine1", project.kopLine1)
        put("kopLine2", project.kopLine2)
        put("docNumber", project.docNumber)
        put("place", project.place)
        put("dateText", project.dateText)
        put("party1Name", project.party1.name)
        put("party1Nik", project.party1.nik)
        put("party2Name", project.party2.name)
        put("party2Nik", project.party2.nik)
        put("useParty3", project.useParty3)
        put("party3Name", project.party3.name)
        put("objectLocation", project.objectLocation)
        put("agreementValue", project.agreementValue)
        put("witnessCount", project.witnessCount)
        put("kadesName", project.kadesName)
        put("paragraphs", JSONArray(project.paragraphs))
        put("witnessNames", JSONArray(project.witnessNames))
    }

    private fun fromJson(obj: JSONObject) {
        project.title = obj.optString("title", project.title)
        project.category = obj.optString("category", project.category)
        project.templateId = obj.optString("templateId", project.templateId)
        project.kopMode = obj.optInt("kopMode", 1)
        project.kopLine1 = obj.optString("kopLine1", project.kopLine1)
        project.kopLine2 = obj.optString("kopLine2", project.kopLine2)
        project.docNumber = obj.optString("docNumber", project.docNumber)
        project.place = obj.optString("place", project.place)
        project.dateText = obj.optString("dateText", project.dateText)
        project.party1.name = obj.optString("party1Name", project.party1.name)
        project.party1.nik = obj.optString("party1Nik", project.party1.nik)
        project.party2.name = obj.optString("party2Name", project.party2.name)
        project.party2.nik = obj.optString("party2Nik", project.party2.nik)
        project.useParty3 = obj.optBoolean("useParty3", false)
        project.party3.name = obj.optString("party3Name", "")
        project.objectLocation = obj.optString("objectLocation", project.objectLocation)
        project.agreementValue = obj.optString("agreementValue", project.agreementValue)
        project.witnessCount = obj.optInt("witnessCount", 2).coerceIn(2, 7)
        project.kadesName = obj.optString("kadesName", project.kadesName)
        val arr = obj.optJSONArray("paragraphs")
        if (arr != null) {
            project.paragraphs = MutableList(arr.length()) { arr.optString(it) }
        }
        val wArr = obj.optJSONArray("witnessNames")
        if (wArr != null) {
            for (i in 0 until minOf(7, wArr.length())) {
                project.witnessNames[i] = wArr.optString(i)
            }
        }
    }

    private fun makeBtn(text: String, onClick: () -> Unit): Button = Button(activity).apply {
        this.text = text
        textSize = 11f
        setBackgroundColor(Color.parseColor("#252B36"))
        setTextColor(Color.WHITE)
        setOnClickListener { onClick() }
    }

    private fun makeLabel(text: String): TextView = TextView(activity).apply {
        this.text = text
        setTextColor(Color.parseColor("#CBD5E1"))
        textSize = 11f
        setPadding(0, 6, 0, 2)
    }

    private fun makeInput(hint: String, initial: String): EditText = EditText(activity).apply {
        this.hint = hint
        setText(initial)
        setTextColor(Color.WHITE)
        setHintTextColor(Color.parseColor("#64748B"))
        setBackgroundColor(Color.parseColor("#1B202A"))
        textSize = 12f
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        setPadding(12, 10, 12, 10)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 3, 0, 3) }
    }

    private fun bindSpinner(spinner: Spinner, items: List<String>, onSelect: (Int) -> Unit) {
        val adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinner.adapter = adapter
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                onSelect(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun buildTemplates(): List<LetterTemplate> {
        val list = mutableListOf<LetterTemplate>()
        val defs = listOf(
            // A. Surat Pertanahan (10)
            Triple("A. Surat Pertanahan", "Surat Perjanjian Sewa Tanah", "474/ST"),
            Triple("A. Surat Pertanahan", "Surat Perjanjian Gadai Tanah", "474/GT"),
            Triple("A. Surat Pertanahan", "Surat Perjanjian Jual Beli Tanah", "474/JBT"),
            Triple("A. Surat Pertanahan", "Surat Perjanjian Penggarapan Tanah", "474/PGT"),
            Triple("A. Surat Pertanahan", "Surat Perjanjian Sewa Lahan", "474/SL"),
            Triple("A. Surat Pertanahan", "Surat Perjanjian Sewa Lahan Pertanian", "474/SLP"),
            Triple("A. Surat Pertanahan", "Surat Perjanjian Bagi Hasil Pertanian", "474/BHP"),
            Triple("A. Surat Pertanahan", "Surat Perjanjian Pengelolaan Lahan", "474/PLL"),
            Triple("A. Surat Pertanahan", "Surat Pernyataan Penguasaan Tanah", "474/PPT"),
            Triple("A. Surat Pertanahan", "Surat Kesepakatan Batas Tanah", "474/KBT"),
            // B. Surat Pinjaman dan Utang Piutang (6)
            Triple("B. Pinjaman & Utang Piutang", "Surat Perjanjian Pinjaman Uang", "470/PPU"),
            Triple("B. Pinjaman & Utang Piutang", "Surat Perjanjian Utang Piutang", "470/PUP"),
            Triple("B. Pinjaman & Utang Piutang", "Surat Pengakuan Utang", "470/SPU"),
            Triple("B. Pinjaman & Utang Piutang", "Surat Perjanjian Pembayaran Cicilan", "470/PPC"),
            Triple("B. Pinjaman & Utang Piutang", "Surat Pernyataan Kesanggupan Membayar", "470/PKM"),
            Triple("B. Pinjaman & Utang Piutang", "Surat Kesepakatan Pelunasan Utang", "470/KPU"),
            // C. Surat Gadai dan Sewa Barang (5)
            Triple("C. Gadai & Sewa Barang", "Surat Perjanjian Gadai Kendaraan", "475/PGK"),
            Triple("C. Gadai & Sewa Barang", "Surat Perjanjian Gadai Barang", "475/PGB"),
            Triple("C. Gadai & Sewa Barang", "Surat Perjanjian Sewa Kendaraan", "475/PSK"),
            Triple("C. Gadai & Sewa Barang", "Surat Perjanjian Sewa Barang", "475/PSB"),
            Triple("C. Gadai & Sewa Barang", "Surat Perjanjian Penitipan Barang", "475/PPB"),
            // D. Surat Kerja Sama (5)
            Triple("D. Kerja Sama", "Surat Perjanjian Kerja Sama Usaha", "476/PKU"),
            Triple("D. Kerja Sama", "Surat Perjanjian Bagi Hasil Usaha", "476/PBH"),
            Triple("D. Kerja Sama", "Surat Perjanjian Kemitraan", "476/PKM"),
            Triple("D. Kerja Sama", "Surat Perjanjian Kerja Sama Pertanian", "476/PKP"),
            Triple("D. Kerja Sama", "Surat Perjanjian Pengelolaan Usaha", "476/PPU"),
            // E. Surat Umum dan Administrasi (8)
            Triple("E. Umum & Administrasi", "Surat Kesepakatan Bersama", "478/SKB"),
            Triple("E. Umum & Administrasi", "Surat Pernyataan", "478/SP"),
            Triple("E. Umum & Administrasi", "Surat Kuasa", "478/SK"),
            Triple("E. Umum & Administrasi", "Surat Serah Terima Barang", "478/STB"),
            Triple("E. Umum & Administrasi", "Surat Perjanjian Damai", "478/SPD"),
            Triple("E. Umum & Administrasi", "Surat Pernyataan Tanggung Jawab", "478/SPTJ"),
            Triple("E. Umum & Administrasi", "Surat Pernyataan Kesanggupan", "478/SPK"),
            Triple("E. Umum & Administrasi", "Surat Perjanjian Lain-lain", "478/SPL")
        )
        defs.forEachIndexed { idx, (cat, title, prefix) ->
            list.add(
                LetterTemplate(
                    id = "tpl_$idx",
                    category = cat,
                    title = title,
                    defaultNumberPrefix = prefix,
                    defaultBody = "Para pihak sepakat melaksanakan $title secara sukarela, jujur, dan penuh tanggung jawab sesuai data yang tercantum.",
                    defaultClause = "Apabila terjadi perselisihan di kemudian hari, para pihak sepakat menyelesaikannya secara musyawarah mufakat dengan disaksikan para saksi.",
                    legalNote = "Format contoh umum offline."
                )
            )
        }
        return list
    }
}
