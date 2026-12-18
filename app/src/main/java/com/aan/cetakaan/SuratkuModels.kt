package com.aan.cetakaan



import android.graphics.RectF



enum class KopMode {

    TANPA_KOP,

    KOP_DESA,

    KOP_KUSTOM

}



enum class BlockType {

    HEADER,

    TITLE,

    NUMBER,

    PARAGRAPH,

    PARTY_TABLE,

    PASAL,

    SIGNATURE_GROUP

}



enum class BlockAlign {

    LEFT, CENTER, RIGHT, JUSTIFY

}



data class LetterParty(

    var nama: String = "",

    var nik: String = "",

    var tempatLahir: String = "",

    var tanggalLahir: String = "",

    var jenisKelamin: String = "Laki-laki",

    var pekerjaan: String = "",

    var alamat: String = ""

)



data class LetterBlock(

    val id: String,

    val type: BlockType,

    var title: String = "",

    var content: String = "",

    var align: BlockAlign = BlockAlign.LEFT,

    var fontSizeSp: Float = 11f,

    var isBold: Boolean = false,

    var lineSpacing: Float = 1.25f,

    var keepTogether: Boolean = false

)



data class LetterTemplateItem(

    val id: String,

    val category: String,

    val title: String,

    val needsLegalNote: Boolean = true,

    val defaultPembuka: String,

    val defaultPasal: List<Pair<String, String>>,

    val defaultPenutup: String

)



data class SuratProject(

    val projectId: String = "surat_${System.currentTimeMillis()}",

    var templateId: String = "",

    var projectName: String = "Draft Surat Baru",

    var kopMode: KopMode = KopMode.TANPA_KOP,

    var kopBaris1: String = "PEMERINTAH KABUPATEN PROBOLINGGO",

    var kopBaris2: String = "KECAMATAN MARON",

    var kopBaris3: String = "DESA KEDUNGSARI",

    var kopAlamat: String = "Jl. Raya Kedungsari No. 01, Maron, Probolinggo",

    var nomorSurat: String = "",

    var hariTanggal: String = "Jumat, 18 Desember 2026",

    var tempatPembuatan: String = "Kedungsari",

    var pihak1: LetterParty = LetterParty(),

    var pihak2: LetterParty = LetterParty(),

    var pakaiPihak3: Boolean = false,

    var pihak3: LetterParty = LetterParty(),

    var lokasiObjek: String = "",

    var luasTanah: String = "",

    var nilaiTransaksi: String = "",

    var jangkaWaktu: String = "",

    var sistemPembayaran: String = "",

    var jumlahSaksi: Int = 2, // 2 sampai 7

    var namaSaksi: MutableList<String> = MutableList(7) { "" },

    var pakaiKepalaDesa: Boolean = true,

    var namaKepalaDesa: String = "",

    var marginLeftMm: Float = 20f,

    var marginRightMm: Float = 20f,

    var marginTopMm: Float = 20f,

    var marginBottomMm: Float = 20f,

    var blocks: MutableList<LetterBlock> = mutableListOf(),

    var updatedAt: Long = System.currentTimeMillis()

)

