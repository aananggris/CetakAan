package com.aan.cetakaan



object SuratkuTemplateEngine {



    val categories = listOf(

        "A. Surat Pertanahan",

        "B. Surat Pinjaman & Utang Piutang",

        "C. Surat Gadai & Sewa Barang",

        "D. Surat Kerja Sama",

        "E. Surat Umum & Administrasi"

    )



    val allTemplates: List<LetterTemplateItem> = listOf(

        // --- A. PERTANAHAN ---

        tpl("tanah_sewa", "A. Surat Pertanahan", "Surat Perjanjian Sewa Tanah",

            "Pada hari ini, {{HARI_TGL}}, bertempat di {{TEMPAT}}, kami yang bertanda tangan di bawah ini bersepakat mengadakan perjanjian sewa tanah sebagai berikut:",

            listOf(

                "Pasal 1 - Objek Sewa" to "Pihak Pertama menyewakan sebidang tanah seluas {{LUAS}} yang terletak di {{LOKASI}} kepada Pihak Kedua.",

                "Pasal 2 - Jangka Waktu & Harga" to "Sewa berlaku selama {{WAKTU}} dengan nilai sewa sebesar {{NILAI}} yang dibayarkan dengan sistem {{BAYAR}}.",

                "Pasal 3 - Hak & Kewajiban" to "Pihak Kedua wajib menjaga kondisi tanah dan tidak mengalihsewakan tanpa izin tertulis Pihak Pertama."

            ),

            "Demikian surat perjanjian ini dibuat dengan sadar dan tanpa paksaan untuk digunakan sebagaimana mestinya."

        ),

        tpl("tanah_gadai", "A. Surat Pertanahan", "Surat Perjanjian Gadai Tanah",

            "Pada hari ini, {{HARI_TGL}}, bertempat di {{TEMPAT}}, para pihak sepakat mengadakan perjanjian gadai tanah:",

            listOf(

                "Pasal 1 - Objek & Nilai Gadai" to "Pihak Pertama menggadaikan tanah seluas {{LUAS}} di {{LOKASI}} kepada Pihak Kedua dengan nilai gadai {{NILAI}}.",

                "Pasal 2 - Penebusan" to "Tanah dapat ditebus kembali setelah jangka waktu {{WAKTU}} sesuai kesepakatan pembayaran {{BAYAR}}."

            ),

            "Apabila terjadi perselisihan akan diselesaikan secara musyawarah kekeluargaan."

        ),

        tpl("tanah_jual_beli", "A. Surat Pertanahan", "Surat Perjanjian Jual Beli Tanah",

            "Pada hari ini, {{HARI_TGL}}, di {{TEMPAT}}, telah dilakukan kesepakatan jual beli tanah antara para pihak:",

            listOf(

                "Pasal 1 - Objek Jual Beli" to "Pihak Pertama menjual tanah seluas {{LUAS}} yang berlokasi di {{LOKASI}} kepada Pihak Kedua.",

                "Pasal 2 - Harga & Pembayaran" to "Harga disepakati sebesar {{NILAI}} dengan metode {{BAYAR}}."

            ),

            "Catatan: Untuk peralihan hak resmi, wajib dilanjutkan pembuatan AJB di hadapan PPAT/Notaris setempat."

        ),

        tpl("tanah_garap", "A. Surat Pertanahan", "Surat Perjanjian Penggarapan Tanah",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pihak menyepakati penggarapan tanah:",

            listOf("Pasal 1 - Lahan Garapan" to "Pihak Pertama menyerahkan lahan seluas {{LUAS}} di {{LOKASI}} untuk digarap oleh Pihak Kedua selama {{WAKTU}}.",

                   "Pasal 2 - Hasil & Kewajiban" to "Pengaturan hasil dan biaya mengikuti kesepakatan: {{BAYAR}}."),

            "Surat ini dibuat rangkap secukupnya dan ditandatangani para pihak serta saksi."

        ),

        tpl("tanah_sewa_lahan", "A. Surat Pertanahan", "Surat Perjanjian Sewa Lahan",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, dibuat perjanjian sewa lahan:",

            listOf("Pasal 1 - Objek" to "Lahan seluas {{LUAS}} di {{LOKASI}} disewakan selama {{WAKTU}} dengan harga {{NILAI}}."),

            "Demikian surat perjanjian sewa lahan ini dibuat."

        ),

        tpl("tanah_pertanian", "A. Surat Pertanahan", "Surat Perjanjian Sewa Lahan Pertanian",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati sewa lahan pertanian:",

            listOf("Pasal 1 - Penggunaan" to "Lahan pertanian seluas {{LUAS}} di {{LOKASI}} digunakan untuk budidaya pertanian selama {{WAKTU}} dengan biaya {{NILAI}}."),

            "Penyewa wajib mengembalikan lahan dalam keadaan baik setelah masa sewa berakhir."

        ),

        tpl("tanah_bagi_hasil", "A. Surat Pertanahan", "Surat Perjanjian Bagi Hasil Pertanian",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pihak sepakat melakukan bagi hasil pertanian:",

            listOf("Pasal 1 - Pembagian" to "Lahan seluas {{LUAS}} di {{LOKASI}} dikelola bersama selama {{WAKTU}} dengan sistem bagi hasil {{BAYAR}}."),

            "Perhitungan hasil panen dilakukan secara terbuka bersama para saksi."

        ),

        tpl("tanah_pengelolaan", "A. Surat Pertanahan", "Surat Perjanjian Pengelolaan Lahan",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, dibuat kesepakatan pengelolaan lahan:",

            listOf("Pasal 1 - Ruang Lingkup" to "Pengelolaan lahan di {{LOKASI}} (luas {{LUAS}}) dilaksanakan selama {{WAKTU}} dengan ketentuan {{BAYAR}}."),

            "Demikian perjanjian ini disepakati bersama."

        ),

        tpl("tanah_penguasaan", "A. Surat Pertanahan", "Surat Pernyataan Penguasaan Tanah",

            "Yang bertanda tangan di bawah ini menyatakan dengan sebenarnya penguasaan fisik atas tanah:",

            listOf("Keterangan Tanah" to "Tanah seluas {{LUAS}} terletak di {{LOKASI}} dikuasai secara sah dan tidak dalam sengketa."),

            "Surat pernyataan ini dibuat dengan penuh tanggung jawab sesuai keadaan sebenarnya."

        ),

        tpl("tanah_batas", "A. Surat Pertanahan", "Surat Kesepakatan Batas Tanah",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pemilik tanah yang berbatasan sepakat menetapkan batas:",

            listOf("Pasal 1 - Batas" to "Batas tanah di {{LOKASI}} (luas {{LUAS}}) ditetapkan bersama dan disaksikan para saksi serta perangkat desa."),

            "Kesepakatan ini mengikat kedua belah pihak."

        ),



        // --- B. PINJAMAN & UTANG PIUTANG ---

        tpl("utang_pinjaman", "B. Surat Pinjaman & Utang Piutang", "Surat Perjanjian Pinjaman Uang",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, telah terjadi perjanjian pinjaman uang:",

            listOf(

                "Pasal 1 - Jumlah Pinjaman" to "Pihak Pertama meminjamkan uang sebesar {{NILAI}} kepada Pihak Kedua.",

                "Pasal 2 - Pengembalian" to "Pinjaman wajib dikembalikan dalam waktu {{WAKTU}} dengan cara {{BAYAR}}."

            ),

            "Demikian surat perjanjian pinjaman uang ini dibuat untuk menjadi pegangan bersama."

        ),

        tpl("utang_piutang", "B. Surat Pinjaman & Utang Piutang", "Surat Perjanjian Utang Piutang",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pihak membuat perjanjian utang piutang:",

            listOf("Pasal 1 - Pokok Utang" to "Total utang sebesar {{NILAI}}, jatuh tempo {{WAKTU}}, dibayar melalui {{BAYAR}}."),

            "Apabila ada keterlambatan, para pihak menyelesaikan secara musyawarah."

        ),

        tpl("utang_pengakuan", "B. Surat Pinjaman & Utang Piutang", "Surat Pengakuan Utang",

            "Saya yang bertanda tangan di bawah ini mengakui memiliki tanggungan utang:",

            listOf("Rincian Utang" to "Sebesar {{NILAI}} kepada Pihak Pertama, akan dilunasi dalam {{WAKTU}} dengan cara {{BAYAR}}."),

            "Surat pengakuan ini saya buat tanpa tekanan dari pihak mana pun."

        ),

        tpl("utang_cicilan", "B. Surat Pinjaman & Utang Piutang", "Surat Perjanjian Pembayaran Cicilan",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati skema pembayaran cicilan:",

            listOf("Pasal 1 - Skema Cicilan" to "Total kewajiban {{NILAI}} dicicil selama {{WAKTU}} dengan ketentuan {{BAYAR}}."),

            "Setiap pembayaran wajib disertai bukti kuitansi tertulis."

        ),

        tpl("utang_kesanggupan", "B. Surat Pinjaman & Utang Piutang", "Surat Pernyataan Kesanggupan Membayar",

            "Dengan ini Pihak Pertama menyatakan sanggup melunasi kewajiban:",

            listOf("Komitmen Bayar" to "Jumlah {{NILAI}}, paling lambat {{WAKTU}}, metode pembayaran {{BAYAR}}."),

            "Apabila tidak menepati, bersedia menyelesaikan sesuai aturan yang berlaku."

        ),

        tpl("utang_pelunasan", "B. Surat Pinjaman & Utang Piutang", "Surat Kesepakatan Pelunasan Utang",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pihak sepakat menyelesaikan pelunasan utang:",

            listOf("Pasal 1 - Pelunasan" to "Pelunasan sebesar {{NILAI}} diselesaikan pada {{WAKTU}} melalui {{BAYAR}}."),

            "Setelah lunas, kedua pihak menyatakan tidak ada lagi tuntutan."

        ),



        // --- C. GADAI & SEWA BARANG ---

        tpl("barang_gadai_kendaraan", "C. Surat Gadai & Sewa Barang", "Surat Perjanjian Gadai Kendaraan",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, dibuat perjanjian gadai kendaraan:",

            listOf("Pasal 1 - Objek & Nilai" to "Kendaraan ({{LOKASI}}) digadaikan dengan nilai {{NILAI}} untuk jangka waktu {{WAKTU}}. Penebusan: {{BAYAR}}."),

            "Pihak Kedua wajib merawat kendaraan selama masa gadai."

        ),

        tpl("barang_gadai", "C. Surat Gadai & Sewa Barang", "Surat Perjanjian Gadai Barang",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati gadai barang:",

            listOf("Pasal 1 - Barang" to "Barang berupa {{LOKASI}} digadaikan senilai {{NILAI}} selama {{WAKTU}} ({{BAYAR}})."),

            "Demikian perjanjian gadai barang ini dibuat."

        ),

        tpl("barang_sewa_kendaraan", "C. Surat Gadai & Sewa Barang", "Surat Perjanjian Sewa Kendaraan",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati sewa kendaraan:",

            listOf("Pasal 1 - Ketentuan Sewa" to "Kendaraan {{LOKASI}} disewa selama {{WAKTU}} dengan tarif {{NILAI}}, pembayaran {{BAYAR}}."),

            "Kerusakan akibat kelalaian penyewa menjadi tanggung jawab penyewa."

        ),

        tpl("barang_sewa", "C. Surat Gadai & Sewa Barang", "Surat Perjanjian Sewa Barang",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati sewa barang:",

            listOf("Pasal 1 - Objek Sewa" to "Barang {{LOKASI}} disewakan selama {{WAKTU}} dengan biaya {{NILAI}} ({{BAYAR}})."),

            "Demikian surat ini dibuat."

        ),

        tpl("barang_titip", "C. Surat Gadai & Sewa Barang", "Surat Perjanjian Penitipan Barang",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, dilakukan penitipan barang:",

            listOf("Pasal 1 - Barang Titipan" to "Barang {{LOKASI}} dititipkan selama {{WAKTU}} dengan ketentuan {{BAYAR}}."),

            "Pengambilan barang hanya oleh pemilik atau kuasa tertulis."

        ),



        // --- D. KERJA SAMA ---

        tpl("kerja_usaha", "D. Surat Kerja Sama", "Surat Perjanjian Kerja Sama Usaha",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pihak sepakat menjalankan kerja sama usaha:",

            listOf("Pasal 1 - Modal & Usaha" to "Usaha di {{LOKASI}} dengan nilai/modal {{NILAI}}, berjalan selama {{WAKTU}}, pembagian {{BAYAR}}."),

            "Laporan keuangan dibuat transparan secara berkala."

        ),

        tpl("kerja_bagi_hasil", "D. Surat Kerja Sama", "Surat Perjanjian Bagi Hasil Usaha",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati bagi hasil usaha:",

            listOf("Pasal 1 - Pembagian" to "Bagi hasil usaha {{LOKASI}} dengan modal {{NILAI}} selama {{WAKTU}} diatur sebagai berikut: {{BAYAR}}."),

            "Demikian perjanjian ini dibuat."

        ),

        tpl("kerja_kemitraan", "D. Surat Kerja Sama", "Surat Perjanjian Kemitraan",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati kemitraan:",

            listOf("Pasal 1 - Kemitraan" to "Ruang lingkup kemitraan di {{LOKASI}}, jangka waktu {{WAKTU}}, nilai {{NILAI}} ({{BAYAR}})."),

            "Kedua pihak menjaga nama baik dan kepercayaan."

        ),

        tpl("kerja_pertanian", "D. Surat Kerja Sama", "Surat Perjanjian Kerja Sama Pertanian",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati kerja sama pertanian:",

            listOf("Pasal 1 - Lahan & Hasil" to "Lahan {{LOKASI}} ({{LUAS}}), durasi {{WAKTU}}, skema {{BAYAR}}."),

            "Demikian surat kerja sama pertanian ini dibuat."

        ),

        tpl("kerja_pengelolaan", "D. Surat Kerja Sama", "Surat Perjanjian Pengelolaan Usaha",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, disepakati pengelolaan usaha:",

            listOf("Pasal 1 - Tugas" to "Pengelolaan usaha {{LOKASI}} selama {{WAKTU}} dengan imbalan/pembagian {{BAYAR}}."),

            "Demikian perjanjian ini disepakati."

        ),



        // --- E. UMUM & ADMINISTRASI ---

        tpl("umum_kesepakatan", "E. Surat Umum & Administrasi", "Surat Kesepakatan Bersama",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pihak membuat kesepakatan bersama:",

            listOf("Isi Kesepakatan" to "Objek: {{LOKASI}}. Jangka waktu: {{WAKTU}}. Ketentuan: {{BAYAR}}."),

            "Kesepakatan ini wajib dipatuhi bersama."

        ),

        tpl("umum_pernyataan", "E. Surat Umum & Administrasi", "Surat Pernyataan",

            "Saya yang bertanda tangan di bawah ini menyatakan dengan sebenar-benarnya bahwa:",

            listOf("Isi Pernyataan" to "{{LOKASI}} — {{BAYAR}}"),

            "Apabila pernyataan ini tidak benar, saya bersedia menerima konsekuensi sesuai aturan yang berlaku."

        ),

        tpl("umum_kuasa", "E. Surat Umum & Administrasi", "Surat Kuasa",

            "Yang bertanda tangan di bawah ini (Pihak Pertama) memberikan kuasa penuh kepada Pihak Kedua untuk:",

            listOf("Keperluan Kuasa" to "Mengurus {{LOKASI}} sesuai ketentuan {{BAYAR}} hingga {{WAKTU}}."),

            "Surat kuasa ini berlaku sejak ditandatangani hingga urusan selesai."

        ),

        tpl("umum_serah_terima", "E. Surat Umum & Administrasi", "Surat Serah Terima Barang",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, telah dilakukan serah terima barang/dokumen:",

            listOf("Daftar Serah Terima" to "Objek: {{LOKASI}}, nilai/jumlah: {{NILAI}}, keterangan: {{BAYAR}}."),

            "Sejak ditandatangani, tanggung jawab beralih kepada penerima."

        ),

        tpl("umum_damai", "E. Surat Umum & Administrasi", "Surat Perjanjian Damai",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, kedua pihak sepakat berdamai secara kekeluargaan:",

            listOf("Kesepakatan Damai" to "Pokok masalah: {{LOKASI}}. Penyelesaian: {{BAYAR}}."),

            "Kedua pihak berjanji tidak mempermasalahkan kembali di kemudian hari."

        ),

        tpl("umum_tanggung_jawab", "E. Surat Umum & Administrasi", "Surat Pernyataan Tanggung Jawab",

            "Saya menyatakan bertanggung jawab penuh atas hal berikut:",

            listOf("Uraian" to "{{LOKASI}} — {{BAYAR}}"),

            "Demikian surat pernyataan tanggung jawab ini dibuat."

        ),

        tpl("umum_kesanggupan", "E. Surat Umum & Administrasi", "Surat Pernyataan Kesanggupan",

            "Saya menyatakan sanggup melaksanakan kewajiban:",

            listOf("Uraian" to "{{LOKASI}}, jangka waktu {{WAKTU}}, ketentuan {{BAYAR}}."),

            "Demikian untuk digunakan sebagaimana mestinya."

        ),

        tpl("umum_lain", "E. Surat Umum & Administrasi", "Surat Perjanjian Lain-lain",

            "Pada {{HARI_TGL}} di {{TEMPAT}}, para pihak sepakat membuat perjanjian:",

            listOf("Pasal 1" to "{{LOKASI}} — Nilai: {{NILAI}}, Waktu: {{WAKTU}}, Ketentuan: {{BAYAR}}."),

            "Demikian surat perjanjian ini dibuat."

        )

    )



    private fun tpl(

        id: String,

        cat: String,

        title: String,

        pembuka: String,

        pasal: List<Pair<String, String>>,

        penutup: String

    ) = LetterTemplateItem(id, cat, title, true, pembuka, pasal, penutup)



    fun buildBlocksFromProject(project: SuratProject): MutableList<LetterBlock> {

        val template = allTemplates.find { it.id == project.templateId } ?: allTemplates.first()

        fun fill(text: String): String = text

            .replace("{{HARI_TGL}}", project.hariTanggal.ifBlank { "......................." })

            .replace("{{TEMPAT}}", project.tempatPembuatan.ifBlank { "......................." })

            .replace("{{LOKASI}}", project.lokasiObjek.ifBlank { "......................." })

            .replace("{{LUAS}}", project.luasTanah.ifBlank { "........ m2" })

            .replace("{{NILAI}}", project.nilaiTransaksi.ifBlank { "Rp ..................." })

            .replace("{{WAKTU}}", project.jangkaWaktu.ifBlank { "........ bulan/tahun" })

            .replace("{{BAYAR}}", project.sistemPembayaran.ifBlank { "Tunai / Bertahap" })



        val list = mutableListOf<LetterBlock>()



        if (project.kopMode != KopMode.TANPA_KOP) {

            list.add(

                LetterBlock(

                    id = "kop",

                    type = BlockType.HEADER,

                    title = listOf(project.kopBaris1, project.kopBaris2, project.kopBaris3).filter { it.isNotBlank() }.joinToString("\n"),

                    content = project.kopAlamat,

                    align = BlockAlign.CENTER,

                    fontSizeSp = 12f,

                    isBold = true,

                    keepTogether = true

                )

            )

        }



        list.add(

            LetterBlock(

                id = "judul",

                type = BlockType.TITLE,

                content = template.title.uppercase(),

                align = BlockAlign.CENTER,

                fontSizeSp = 13f,

                isBold = true,

                keepTogether = true

            )

        )



        if (project.nomorSurat.isNotBlank()) {

            list.add(

                LetterBlock(

                    id = "nomor",

                    type = BlockType.NUMBER,

                    content = "Nomor: ${project.nomorSurat}",

                    align = BlockAlign.CENTER,

                    fontSizeSp = 10.5f,

                    keepTogether = true

                )

            )

        }



        list.add(

            LetterBlock(

                id = "pembuka",

                type = BlockType.PARAGRAPH,

                content = fill(template.defaultPembuka),

                align = BlockAlign.JUSTIFY

            )

        )



        list.add(

            LetterBlock(

                id = "pihak1",

                type = BlockType.PARTY_TABLE,

                title = "PIHAK PERTAMA",

                content = formatParty(project.pihak1),

                keepTogether = true

            )

        )



        list.add(

            LetterBlock(

                id = "pihak2",

                type = BlockType.PARTY_TABLE,

                title = "PIHAK KEDUA",

                content = formatParty(project.pihak2),

                keepTogether = true

            )

        )



        if (project.pakaiPihak3) {

            list.add(

                LetterBlock(

                    id = "pihak3",

                    type = BlockType.PARTY_TABLE,

                    title = "PIHAK KETIGA",

                    content = formatParty(project.pihak3),

                    keepTogether = true

                )

            )

        }



        template.defaultPasal.forEachIndexed { idx, (judul, isi) ->

            list.add(

                LetterBlock(

                    id = "pasal_${idx + 1}",

                    type = BlockType.PASAL,

                    title = judul,

                    content = fill(isi),

                    align = BlockAlign.JUSTIFY,

                    keepTogether = false

                )

            )

        }



        list.add(

            LetterBlock(

                id = "penutup",

                type = BlockType.PARAGRAPH,

                content = fill(template.defaultPenutup),

                align = BlockAlign.JUSTIFY

            )

        )



        // Blok tanda tangan wajib keepTogether = true agar tidak terpotong di antara halaman PDF

        list.add(

            LetterBlock(

                id = "ttd_group",

                type = BlockType.SIGNATURE_GROUP,

                title = "TANDA TANGAN & SAKSI",

                content = "${project.tempatPembuatan}, ${project.hariTanggal}",

                keepTogether = true

            )

        )



        return list

    }



    private fun formatParty(p: LetterParty): String = buildString {

        appendLine("Nama Lengkap       : ${p.nama.ifBlank { "..................................." }}")

        appendLine("NIK                : ${p.nik.ifBlank { "..................................." }}")

        appendLine("Tempat/Tgl Lahir   : ${p.tempatLahir.ifBlank { ".........." }}, ${p.tanggalLahir.ifBlank { ".........." }}")

        appendLine("Pekerjaan          : ${p.pekerjaan.ifBlank { "..................................." }}")

        append("Alamat             : ${p.alamat.ifBlank { "..................................." }}")

    }

}
