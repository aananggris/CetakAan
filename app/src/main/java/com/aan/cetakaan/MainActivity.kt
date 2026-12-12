<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#0F1115">

    <!-- KONTEN UTAMA APLIKASI -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:orientation="vertical"
        android:padding="10dp">

        <!-- HEADER BRANDING -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingBottom="8dp">

            <ImageView
                android:layout_width="34dp"
                android:layout_height="34dp"
                android:src="@mipmap/ic_launcher"
                android:contentDescription="Logo Aisy Printing" />

            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:orientation="vertical"
                android:paddingStart="10dp">

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="PHOTOLAB AISY PRINTING"
                    android:textColor="#D4AF37"
                    android:textSize="15sp"
                    android:textStyle="bold" />

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Pas Foto A4 • Undangan F4 2-in-1 • Scan PDF"
                    android:textColor="#9AA4B2"
                    android:textSize="11sp" />
            </LinearLayout>
        </LinearLayout>

        <!-- NAVIGASI 3 TAB UTAMA -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="42dp"
            android:layout_marginBottom="8dp"
            android:orientation="horizontal"
            android:weightSum="3">

            <Button
                android:id="@+id/btnTabPhoto"
                android:layout_width="0dp"
                android:layout_height="match_parent"
                android:layout_marginEnd="4dp"
                android:layout_weight="1"
                android:background="@drawable/bg_btn_gold"
                android:text="1. PAS FOTO"
                android:textColor="#111111"
                android:textSize="11sp"
                android:textStyle="bold" />

            <Button
                android:id="@+id/btnTabUndangan"
                android:layout_width="0dp"
                android:layout_height="match_parent"
                android:layout_marginHorizontal="2dp"
                android:layout_weight="1"
                android:background="@drawable/bg_btn_outline_dark"
                android:text="2. UNDANGAN"
                android:textColor="#E9ECEF"
                android:textSize="11sp"
                android:textStyle="bold" />

            <Button
                android:id="@+id/btnTabScan"
                android:layout_width="0dp"
                android:layout_height="match_parent"
                android:layout_marginStart="4dp"
                android:layout_weight="1"
                android:background="@drawable/bg_btn_outline_dark"
                android:text="3. SCAN PDF"
                android:textColor="#E9ECEF"
                android:textSize="11sp"
                android:textStyle="bold" />
        </LinearLayout>

        <!-- =============================================================== -->
        <!-- TAB 1: PAS FOTO (A4)                                            -->
        <!-- =============================================================== -->
        <LinearLayout
            android:id="@+id/layoutTabPhoto"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:orientation="vertical"
            android:visibility="visible">

            <!-- KANVAS KERTAS A4 -->
            <FrameLayout
                android:id="@+id/canvasContainer"
                android:layout_width="match_parent"
                android:layout_height="0dp"
                android:layout_weight="1"
                android:background="#181C23"
                android:padding="6dp">

                <FrameLayout
                    android:id="@+id/a4Paper"
                    android:layout_width="240dp"
                    android:layout_height="340dp"
                    android:layout_gravity="center"
                    android:background="#FFFFFF"
                    android:elevation="4dp" />
            </FrameLayout>

            <!-- PANEL KONTROL PAS FOTO -->
            <ScrollView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:maxHeight="250dp"
                android:paddingTop="6dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:background="#161920"
                    android:orientation="vertical"
                    android:padding="10dp">

                    <!-- PILIH UKURAN & TAMBAH FOTO -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <RadioGroup
                            android:id="@+id/rgSize"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:orientation="horizontal">

                            <RadioButton
                                android:id="@+id/rb2x3"
                                android:layout_width="wrap_content"
                                android:layout_height="wrap_content"
                                android:buttonTint="#D4AF37"
                                android:text="2x3"
                                android:textColor="#FFFFFF"
                                android:textSize="12sp" />

                            <RadioButton
                                android:id="@+id/rb3x4"
                                android:layout_width="wrap_content"
                                android:layout_height="wrap_content"
                                android:layout_marginStart="6dp"
                                android:buttonTint="#D4AF37"
                                android:checked="true"
                                android:text="3x4"
                                android:textColor="#FFFFFF"
                                android:textSize="12sp" />

                            <RadioButton
                                android:id="@+id/rb4x6"
                                android:layout_width="wrap_content"
                                android:layout_height="wrap_content"
                                android:layout_marginStart="6dp"
                                android:buttonTint="#D4AF37"
                                android:text="4x6"
                                android:textColor="#FFFFFF"
                                android:textSize="12sp" />
                        </RadioGroup>

                        <Button
                            android:id="@+id/btnAddPhoto"
                            android:layout_width="wrap_content"
                            android:layout_height="38dp"
                            android:background="@drawable/bg_btn_gold"
                            android:paddingHorizontal="14dp"
                            android:text="+ TAMBAH FOTO"
                            android:textColor="#111111"
                            android:textSize="11sp"
                            android:textStyle="bold" />
                    </LinearLayout>

                    <!-- GANTI BACKGROUND & AKSI GRID -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="6dp"
                        android:orientation="horizontal"
                        android:weightSum="6">

                        <Button
                            android:id="@+id/btnBgRed"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginEnd="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#DB1514"
                            android:padding="0dp"
                            android:text="MERAH"
                            android:textColor="#FFFFFF"
                            android:textSize="10sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/btnBgBlue"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#0B5ED7"
                            android:padding="0dp"
                            android:text="BIRU"
                            android:textColor="#FFFFFF"
                            android:textSize="10sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/btnBgReset"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#343A40"
                            android:padding="0dp"
                            android:text="ASLI"
                            android:textColor="#FFFFFF"
                            android:textSize="10sp" />

                        <Button
                            android:id="@+id/btnDuplicate"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#2B303A"
                            android:padding="0dp"
                            android:text="DUPLIKAT"
                            android:textColor="#D4AF37"
                            android:textSize="9sp" />

                        <Button
                            android:id="@+id/btnAutoGrid"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#2B303A"
                            android:padding="0dp"
                            android:text="GRID"
                            android:textColor="#D4AF37"
                            android:textSize="10sp" />

                        <Button
                            android:id="@+id/btnDelete"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginStart="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#5A1E24"
                            android:padding="0dp"
                            android:text="HAPUS"
                            android:textColor="#FFFFFF"
                            android:textSize="10sp" />
                    </LinearLayout>

                    <!-- SLIDER KECERAHAN / KONTRAS / SATURASI -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="6dp"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <TextView
                            android:layout_width="68dp"
                            android:layout_height="wrap_content"
                            android:text="Cerah:"
                            android:textColor="#CCCCCC"
                            android:textSize="11sp" />

                        <SeekBar
                            android:id="@+id/seekBrightness"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:max="200"
                            android:progress="100" />

                        <TextView
                            android:id="@+id/tvBrightnessVal"
                            android:layout_width="32dp"
                            android:layout_height="wrap_content"
                            android:gravity="end"
                            android:text="0"
                            android:textColor="#D4AF37"
                            android:textSize="11sp" />
                    </LinearLayout>

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <TextView
                            android:layout_width="68dp"
                            android:layout_height="wrap_content"
                            android:text="Kontras:"
                            android:textColor="#CCCCCC"
                            android:textSize="11sp" />

                        <SeekBar
                            android:id="@+id/seekContrast"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:max="100"
                            android:progress="50" />
                    </LinearLayout>

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <TextView
                            android:layout_width="68dp"
                            android:layout_height="wrap_content"
                            android:text="Saturasi:"
                            android:textColor="#CCCCCC"
                            android:textSize="11sp" />

                        <SeekBar
                            android:id="@+id/seekSaturation"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:max="200"
                            android:progress="100" />
                    </LinearLayout>

                    <!-- DPI, GARIS POTONG & TOMBOL CETAK -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="6dp"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <Spinner
                            android:id="@+id/spinnerDpi"
                            android:layout_width="105dp"
                            android:layout_height="36dp"
                            android:background="#252A34" />

                        <CheckBox
                            android:id="@+id/cbCutGuide"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_marginStart="6dp"
                            android:layout_weight="1"
                            android:buttonTint="#D4AF37"
                            android:checked="true"
                            android:text="Garis Potong"
                            android:textColor="#FFFFFF"
                            android:textSize="11sp" />

                        <Button
                            android:id="@+id/btnPrint"
                            android:layout_width="wrap_content"
                            android:layout_height="38dp"
                            android:background="@drawable/bg_btn_gold"
                            android:paddingHorizontal="14dp"
                            android:text="CETAK / PDF"
                            android:textColor="#111111"
                            android:textSize="11sp"
                            android:textStyle="bold" />
                    </LinearLayout>
                </LinearLayout>
            </ScrollView>
        </LinearLayout>

        <!-- =============================================================== -->
        <!-- TAB 2: UNDANGAN F4 LANDSCAPE 2-IN-1                             -->
        <!-- =============================================================== -->
        <LinearLayout
            android:id="@+id/layoutTabUndangan"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:orientation="vertical"
            android:visibility="gone">

            <!-- PRATINJAU ZOOMABLE UNDANGAN F4 -->
            <com.aan.cetakaan.ZoomableImageView
                android:id="@+id/ivPreviewUndangan"
                android:layout_width="match_parent"
                android:layout_height="195dp"
                android:background="#181C23"
                android:scaleType="fitCenter" />

            <!-- FORM EDIT TEKS UNDANGAN + SIMPAN/BUKA PROYEK -->
            <ScrollView
                android:layout_width="match_parent"
                android:layout_height="0dp"
                android:layout_weight="1"
                android:paddingTop="6dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:background="#161920"
                    android:orientation="vertical"
                    android:padding="10dp">

                    <!-- BARIS PROYEK UNDANGAN -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginBottom="6dp"
                        android:orientation="horizontal"
                        android:weightSum="3">

                        <Button
                            android:id="@+id/btnSaveProjectUndangan"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginEnd="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#252A34"
                            android:padding="0dp"
                            android:text="SIMPAN PROYEK"
                            android:textColor="#D4AF37"
                            android:textSize="10sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/btnOpenProjectUndangan"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#252A34"
                            android:padding="0dp"
                            android:text="BUKA PROYEK"
                            android:textColor="#E9ECEF"
                            android:textSize="10sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/btnLoadCustomFrame"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginStart="3dp"
                            android:layout_weight="1"
                            android:backgroundTint="#252A34"
                            android:padding="0dp"
                            android:text="GANTI BINGKAI"
                            android:textColor="#E9ECEF"
                            android:textSize="10sp" />
                    </LinearLayout>

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Pilih Template Bingkai:"
                        android:textColor="#D4AF37"
                        android:textSize="11sp" />

                    <Spinner
                        android:id="@+id/spinnerTemplateBingkai"
                        android:layout_width="match_parent"
                        android:layout_height="38dp"
                        android:layout_marginBottom="6dp"
                        android:background="#252A34" />

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Kategori Acara / Split Agenda:"
                        android:textColor="#D4AF37"
                        android:textSize="11sp" />

                    <Spinner
                        android:id="@+id/spinnerKategoriUndangan"
                        android:layout_width="match_parent"
                        android:layout_height="38dp"
                        android:layout_marginBottom="6dp"
                        android:background="#252A34" />

                    <!-- BOX KELUARGA ATAS (KHUSUS TEMPLATE 1) -->
                    <LinearLayout
                        android:id="@+id/boxKeluargaAtas"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="vertical">

                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Nama Keluarga Atas (Kop Kiri):"
                            android:textColor="#CCCCCC"
                            android:textSize="11sp" />

                        <EditText
                            android:id="@+id/etUndKeluargaAtas"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:backgroundTint="#D4AF37"
                            android:text="Kel. Bpk. H. Ahmad"
                            android:textColor="#FFFFFF"
                            android:textSize="13sp" />
                    </LinearLayout>

                    <!-- BOX JUDUL ACARA -->
                    <LinearLayout
                        android:id="@+id/boxJudulAcara"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="vertical">

                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Judul Acara:"
                            android:textColor="#CCCCCC"
                            android:textSize="11sp" />

                        <EditText
                            android:id="@+id/etUndJudulAcara"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:backgroundTint="#D4AF37"
                            android:text="Tahlil 1000 Hari"
                            android:textColor="#FFFFFF"
                            android:textSize="13sp" />
                    </LinearLayout>

                    <CheckBox
                        android:id="@+id/cbNoSumbangan"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:buttonTint="#D4AF37"
                        android:checked="true"
                        android:text="Tampilkan Tulisan: TIDAK MENERIMA SUMBANGAN"
                        android:textColor="#FFFFFF"
                        android:textSize="12sp" />

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Kalimat Pembuka:"
                        android:textColor="#CCCCCC"
                        android:textSize="11sp" />

                    <EditText
                        android:id="@+id/etUndPembuka"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="#D4AF37"
                        android:inputType="textMultiLine"
                        android:minLines="2"
                        android:text="Dengan memohon Ridho dan Rahmat Allah SWT,
kami mengharap kehadiran Bapak/Saudara untuk
menghadiri acara Tahlil 1000 Hari meninggalnya Almarhum :"
                        android:textColor="#FFFFFF"
                        android:textSize="12sp" />

                    <TextView
                        android:id="@+id/lblNama1"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Nama Utama / Almarhum / Mempelai:"
                        android:textColor="#D4AF37"
                        android:textSize="11sp" />

                    <EditText
                        android:id="@+id/etUndNamaUtama"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="#D4AF37"
                        android:text="Bpk. H. Abdul Karim"
                        android:textColor="#FFFFFF"
                        android:textSize="14sp"
                        android:textStyle="bold" />

                    <!-- SPLIT AGENDA KE-2 -->
                    <LinearLayout
                        android:id="@+id/boxSplitAgenda2"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="vertical"
                        android:visibility="gone">

                        <TextView
                            android:id="@+id/lblSubAgenda2"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Keterangan Agenda Ke-2:"
                            android:textColor="#CCCCCC"
                            android:textSize="11sp" />

                        <EditText
                            android:id="@+id/etUndSubAgenda2"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:backgroundTint="#D4AF37"
                            android:textColor="#FFFFFF"
                            android:textSize="12sp" />

                        <TextView
                            android:id="@+id/lblNama2"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Nama Agenda Ke-2:"
                            android:textColor="#D4AF37"
                            android:textSize="11sp" />

                        <EditText
                            android:id="@+id/etUndNama2"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:backgroundTint="#D4AF37"
                            android:textColor="#FFFFFF"
                            android:textSize="13sp"
                            android:textStyle="bold" />
                    </LinearLayout>

                    <!-- SPLIT AGENDA KE-3 -->
                    <LinearLayout
                        android:id="@+id/boxSplitAgenda3"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="vertical"
                        android:visibility="gone">

                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Keterangan &amp; Nama Agenda Ke-3:"
                            android:textColor="#D4AF37"
                            android:textSize="11sp" />

                        <EditText
                            android:id="@+id/etUndAgenda3"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:backgroundTint="#D4AF37"
                            android:textColor="#FFFFFF"
                            android:textSize="12sp" />
                    </LinearLayout>

                    <!-- HARI, TANGGAL, JAM, TEMPAT -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:weightSum="2">

                        <EditText
                            android:id="@+id/etUndHari"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:backgroundTint="#D4AF37"
                            android:hint="Hari"
                            android:text="Jum'at Malam Sabtu"
                            android:textColor="#FFFFFF"
                            android:textSize="12sp" />

                        <EditText
                            android:id="@+id/etUndTanggal"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:backgroundTint="#D4AF37"
                            android:hint="Tanggal"
                            android:text="18 Desember 2026"
                            android:textColor="#FFFFFF"
                            android:textSize="12sp" />
                    </LinearLayout>

                    <EditText
                        android:id="@+id/etUndJam"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="#D4AF37"
                        android:hint="Jam"
                        android:text="18.30 WIB (Ba'da Maghrib)"
                        android:textColor="#FFFFFF"
                        android:textSize="12sp" />

                    <EditText
                        android:id="@+id/etUndTempat1"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="#D4AF37"
                        android:hint="Tempat Baris 1"
                        android:text="Rumah Bpk. H. Ahmad"
                        android:textColor="#FFFFFF"
                        android:textSize="12sp" />

                    <EditText
                        android:id="@+id/etUndTempat2"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="#D4AF37"
                        android:hint="Tempat Baris 2 (Dusun / Desa)"
                        android:text="Ds. Kedungsari - Banyuanyar"
                        android:textColor="#FFFFFF"
                        android:textSize="12sp" />

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Keluarga Hormat Kami (Bawah):"
                        android:textColor="#CCCCCC"
                        android:textSize="11sp" />

                    <EditText
                        android:id="@+id/etUndKeluargaBawah"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="#D4AF37"
                        android:text="BPK. H. AHMAD / IBU HJ. FATIMAH"
                        android:textColor="#FFFFFF"
                        android:textSize="13sp"
                        android:textStyle="bold" />

                    <Button
                        android:id="@+id/btnPrintUndangan"
                        android:layout_width="match_parent"
                        android:layout_height="42dp"
                        android:layout_marginTop="8dp"
                        android:background="@drawable/bg_btn_gold"
                        android:text="CETAK / SIMPAN PDF F4 (2 UNDANGAN)"
                        android:textColor="#111111"
                        android:textSize="12sp"
                        android:textStyle="bold" />
                </LinearLayout>
            </ScrollView>
        </LinearLayout>

        <!-- =============================================================== -->
        <!-- TAB 3: SCAN DOKUMEN ML KIT & EDITOR PDF LANJUTAN                -->
        <!-- =============================================================== -->
        <LinearLayout
            android:id="@+id/layoutTabScan"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:orientation="vertical"
            android:visibility="gone">

            <!-- HEADER HALAMAN AKTIF & NAVIGASI HALAMAN -->
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:background="#161920"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:padding="6dp">

                <Button
                    android:id="@+id/btnPrevScanPage"
                    android:layout_width="44dp"
                    android:layout_height="34dp"
                    android:backgroundTint="#252A34"
                    android:padding="0dp"
                    android:text="&lt;"
                    android:textColor="#D4AF37"
                    android:textStyle="bold" />

                <TextView
                    android:id="@+id/tvScanPageIndicator"
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:gravity="center"
                    android:text="Belum ada halaman (0 / 0)"
                    android:textColor="#FFFFFF"
                    android:textSize="12sp"
                    android:textStyle="bold" />

                <Button
                    android:id="@+id/btnNextScanPage"
                    android:layout_width="44dp"
                    android:layout_height="34dp"
                    android:backgroundTint="#252A34"
                    android:padding="0dp"
                    android:text="&gt;"
                    android:textColor="#D4AF37"
                    android:textStyle="bold" />
            </LinearLayout>

            <!-- PRATINJAU HALAMAN SCAN ZOOMABLE -->
            <com.aan.cetakaan.ZoomableImageView
                android:id="@+id/ivPreviewScan"
                android:layout_width="match_parent"
                android:layout_height="0dp"
                android:layout_weight="1"
                android:background="#181C23"
                android:scaleType="fitCenter" />

            <!-- PANEL KONTROL SCAN & EDITOR PDF -->
            <ScrollView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:maxHeight="250dp"
                android:paddingTop="6dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:background="#161920"
                    android:orientation="vertical"
                    android:padding="8dp">

                    <!-- TOMBOL SCAN ML KIT & PROYEK -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:weightSum="4">

                        <Button
                            android:id="@+id/btnStartMlKitScan"
                            android:layout_width="0dp"
                            android:layout_height="38dp"
                            android:layout_marginEnd="3dp"
                            android:layout_weight="1.4"
                            android:background="@drawable/bg_btn_gold"
                            android:padding="0dp"
                            android:text="+ SCAN DOKUMEN"
                            android:textColor="#111111"
                            android:textSize="10sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/btnImportScanGallery"
                            android:layout_width="0dp"
                            android:layout_height="38dp"
                            android:layout_marginHorizontal="2dp"
                            android:layout_weight="0.65"
                            android:backgroundTint="#252A34"
                            android:padding="0dp"
                            android:text="GALERI"
                            android:textColor="#FFFFFF"
                            android:textSize="9sp" />

                        <Button
                            android:id="@+id/btnImportPdfToScan"
                            android:layout_width="0dp"
                            android:layout_height="38dp"
                            android:layout_marginHorizontal="2dp"
                            android:layout_weight="0.65"
                            android:backgroundTint="#252A34"
                            android:padding="0dp"
                            android:text="PDF"
                            android:textColor="#FFFFFF"
                            android:textSize="9sp" />

                        <Button
                            android:id="@+id/btnSaveProjectScan"
                            android:layout_width="0dp"
                            android:layout_height="38dp"
                            android:layout_marginHorizontal="3dp"
                            android:layout_weight="0.85"
                            android:backgroundTint="#252A34"
                            android:padding="0dp"
                            android:text="SIMPAN"
                            android:textColor="#D4AF37"
                            android:textSize="10sp" />

                        <Button
                            android:id="@+id/btnLoadProjectScan"
                            android:layout_width="0dp"
                            android:layout_height="38dp"
                            android:layout_marginStart="3dp"
                            android:layout_weight="0.85"
                            android:backgroundTint="#252A34"
                            android:padding="0dp"
                            android:text="BUKA"
                            android:textColor="#E9ECEF"
                            android:textSize="10sp" />
                    </LinearLayout>

                    <!-- UKURAN KERTAS (A4/F4), FILTER & FIT MODE -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="6dp"
                        android:gravity="center_vertical"
                        android:orientation="horizontal"
                        android:weightSum="3">

                        <Spinner
                            android:id="@+id/spinnerScanPaperSize"
                            android:layout_width="0dp"
                            android:layout_height="36dp"
                            android:layout_marginEnd="3dp"
                            android:layout_weight="1"
                            android:background="#252A34" />

                        <Spinner
                            android:id="@+id/spinnerScanFilter"
                            android:layout_width="0dp"
                            android:layout_height="36dp"
                            android:layout_marginHorizontal="3dp"
                            android:layout_weight="1"
                            android:background="#252A34" />

                        <Spinner
                            android:id="@+id/spinnerScanFitMode"
                            android:layout_width="0dp"
                            android:layout_height="36dp"
                            android:layout_marginStart="3dp"
                            android:layout_weight="1"
                            android:background="#252A34" />
                    </LinearLayout>

                    <!-- ROTATE, REORDER HALAMAN & HAPUS -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="6dp"
                        android:orientation="horizontal"
                        android:weightSum="5">

                        <Button
                            android:id="@+id/btnScanRotateLeft"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginEnd="2dp"
                            android:layout_weight="1"
                            android:backgroundTint="#2B303A"
                            android:padding="0dp"
                            android:text="↺ 90°"
                            android:textColor="#FFFFFF"
                            android:textSize="10sp" />

                        <Button
                            android:id="@+id/btnScanRotateRight"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="2dp"
                            android:layout_weight="1"
                            android:backgroundTint="#2B303A"
                            android:padding="0dp"
                            android:text="↻ 90°"
                            android:textColor="#FFFFFF"
                            android:textSize="10sp" />

                        <Button
                            android:id="@+id/btnMovePageUp"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="2dp"
                            android:layout_weight="1"
                            android:backgroundTint="#2B303A"
                            android:padding="0dp"
                            android:text="↑ NAIK"
                            android:textColor="#D4AF37"
                            android:textSize="10sp" />

                        <Button
                            android:id="@+id/btnMovePageDown"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginHorizontal="2dp"
                            android:layout_weight="1"
                            android:backgroundTint="#2B303A"
                            android:padding="0dp"
                            android:text="↓ TURUN"
                            android:textColor="#D4AF37"
                            android:textSize="10sp" />

                        <Button
                            android:id="@+id/btnDeleteScanPage"
                            android:layout_width="0dp"
                            android:layout_height="34dp"
                            android:layout_marginStart="2dp"
                            android:layout_weight="1"
                            android:backgroundTint="#5A1E24"
                            android:padding="0dp"
                            android:text="HAPUS"
                            android:textColor="#FFFFFF"
                            android:textSize="10sp" />
                    </LinearLayout>

                    <!-- SPLIT PDF & CETAK / EKSPOR PDF -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="6dp"
                        android:orientation="horizontal"
                        android:weightSum="2">

                        <Button
                            android:id="@+id/btnSplitPdfScan"
                            android:layout_width="0dp"
                            android:layout_height="40dp"
                            android:layout_marginEnd="4dp"
                            android:layout_weight="1"
                            android:backgroundTint="#2B303A"
                            android:text="SPLIT PDF"
                            android:textColor="#D4AF37"
                            android:textSize="11sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/btnPrintScanDoc"
                            android:layout_width="0dp"
                            android:layout_height="40dp"
                            android:layout_marginStart="4dp"
                            android:layout_weight="1"
                            android:background="@drawable/bg_btn_gold"
                            android:text="CETAK / SIMPAN PDF"
                            android:textColor="#111111"
                            android:textSize="11sp"
                            android:textStyle="bold" />
                    </LinearLayout>
                </LinearLayout>
            </ScrollView>
        </LinearLayout>
    </LinearLayout>

    <!-- OVERLAY INTRO SPLASH LOGO (1 DETIK) -->
    <FrameLayout
        android:id="@+id/splashOverlay"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:background="#0F1115"
        android:clickable="true"
        android:elevation="12dp"
        android:focusable="true">

        <LinearLayout
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center"
            android:gravity="center"
            android:orientation="vertical">

            <ImageView
                android:id="@+id/ivSplashLogo"
                android:layout_width="96dp"
                android:layout_height="96dp"
                android:alpha="0"
                android:contentDescription="Splash Logo"
                android:src="@mipmap/ic_launcher" />

            <TextView
                android:id="@+id/tvSplashTitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="12dp"
                android:alpha="0"
                android:text="AISY PRINTING"
                android:textColor="#D4AF37"
                android:textSize="20sp"
                android:textStyle="bold" />
        </LinearLayout>
    </FrameLayout>

</FrameLayout>
