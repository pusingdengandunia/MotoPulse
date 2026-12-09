# Prompt Eksekusi Agent MotoPulse (Fase 1 sampai Selesai)

Setiap prompt di bawah berdiri sendiri: tempel satu per fase ke agent, tunggu selesai, uji, baru lanjut. Semua prompt mengacu ke `docs/PRD.md` (PRD final), `docs/DESIGN.md` (token desain dari Stitch), dan `file HTML hasil ekspor Stitch di docs/design/html (satu folder per layar, versi malam dan versi _siang_)`.

## Cara pakai

1. Jalankan **Prompt 0** sekali di awal, lalu jalankan Prompt DESIGN.md (bagian akhir dokumen ini) sebelum Fase 1.
2. Jalankan Fase 1 sampai 9 berurutan. Jangan melompat.
3. Setelah tiap fase: jalankan di Realme C55 atau emulator, bandingkan dengan file HTML Stitch yang dibuka di browser (gelap dan terang), lalu kirim selisih ke agent memakai **Prompt Perbaikan Visual**.
4. Lanjut ke fase berikutnya hanya bila semua AC fase itu lulus.

## Prompt 0: Setup proyek dan aturan

```
Kamu adalah agent pengembang Android untuk aplikasi MotoPulse.

Sumber kebenaran:
- docs/PRD.md untuk perilaku, logika, dan keputusan teknis (Bab 7 terkunci).
- docs/DESIGN.md, docs/design/motopulse_design_system.md, dan file HTML di docs/design/html untuk tampilan.
Bila bertentangan: perilaku mengikuti PRD, visual mengikuti desain.

Aturan:
1. Stack: bahasa Java (bukan Kotlin), UI XML Views dengan ViewBinding, Material Components, MVVM (ViewModel dan LiveData), satu Activity dengan Fragment dan Navigation Component, ExecutorService untuk proses latar (tanpa Coroutines), Room, SharedPreferences untuk pengaturan ringan, Google Maps SDK (SupportMapFragment), Credential Manager untuk Google Sign-In, OkHttp untuk REST Gemini API (tanpa Firebase). minSdk 26. Jetpack Compose tidak dipakai.
2. Semua teks UI Bahasa Indonesia. Semua nama kode Bahasa Inggris.
3. Semua warna, ukuran teks, radius, dan spasi lewat token tema (colors.xml, dimens.xml, styles, themes). Dilarang menulis hex atau angka dp langsung di layout atau kode layar.
4. Semua nilai konfigurasi (interval servis, ambang lux, ambang kecepatan, filter GPS, nama model Gemini) ada di satu file Constants.
5. Jangan menaruh API key atau secret di repositori. Key Maps (manifest placeholder) dan key Gemini (BuildConfig) hanya di local.properties. Jangan memakai Firebase atau google-services.json.
6. Jangan menambah fitur atau elemen UI yang tidak ada di PRD atau desain.
7. Kerjakan hanya fase yang diminta. Catat asumsi di ASSUMPTIONS.md.

Tugas sekarang:
1. Baca seluruh docs/PRD.md dan docs/design/motopulse_design_system.md, lalu buka semua file code.html di docs/design/html. docs/DESIGN.md dibuat pada langkah berikutnya, jangan dibuat sekarang.
2. Buat proyek Android berbahasa Java (package com.motopulse.app) dengan struktur paket: ui, data, domain, service, util.
3. Siapkan .gitignore (local.properties, *.keystore), README.md awal, ASSUMPTIONS.md kosong.
4. Jangan menulis fitur apa pun. Balas dengan ringkasan pemahamanmu: daftar layar, daftar AC per fase, dan pertanyaan bila ada yang ambigu.
```

## Fase 1: Fondasi (tema, komponen dasar, navigasi, database)

```
Kerjakan Fase 1 (Fondasi) sesuai docs/PRD.md Bab 7, 9, 10, dan 12.
Acuan tampilan: docs/DESIGN.md, plus komponen yang terlihat di docs/design/html/tracking_motopulse dan docs/design/html/tracking_siang_motopulse.

Target:
1. Tema XML Material Components terang dan gelap (DayNight, values dan values-night) dengan token warna di colors.xml (colorSurface, colorOnSurface, colorAccent, colorStatusGood, colorStatusWarn, colorStatusCritical), tipografi 3 ukuran (judul, isi, keterangan) plus gaya angka besar, radius 12dp, grid spasi 8dp. Nilai persis dari DESIGN.md.
2. Pilihan tema Otomatis, Terang, Gelap lewat SharedPreferences dan AppCompatDelegate.setDefaultNightMode (belum ada sensor cahaya, Otomatis sementara mengikuti sistem).
3. Komponen dasar yang dipakai ulang (style dan layout include atau custom view): tombol utama (tinggi 56dp), tombol sekunder, kartu, chip status, baris dengan pemisah 1dp, top bar dengan tombol kembali.
4. Bottom navigation 4 tab (Tracking, Kesehatan, Mekanik AI, Garage) dengan empat Fragment kosong berisi judul (Navigation Component, satu Activity). Navigasi lain (Login, Riwayat Trip, Pengaturan, Privasi) berupa rute kosong.
5. Room: entitas Motorcycle, Trip, TrackPoint, ServiceRecord, ComponentState sesuai Bab 9, DAO dasar, dan database.
6. File Constants berisi tabel interval servis dari PRD Bab 5.3 dan konstanta lain yang sudah diketahui.
7. Satu layar pratinjau komponen (hanya build debug) yang menampilkan semua komponen di dua tema.

Batasan: jangan mengerjakan fitur fase lain. Jangan ubah token setelah ini tanpa alasan.

Selesai bila: aplikasi berjalan, navigasi 4 tab berfungsi, tema terang dan gelap tampil sesuai token DESIGN.md, database terbentuk tanpa error.

Setelah selesai: jelaskan cara menjalankan, daftar yang sudah diuji, dan asumsi yang diambil.
```

## Fase 2: Garage

```
Kerjakan Fase 2 (Garage) sesuai docs/PRD.md Bab 5.4 dan 12.
Acuan tampilan: docs/design/html/garage_motopulse dan garage_siang_motopulse (termasuk bottom sheet Catat Servis). Gunakan komponen dan token dari Fase 1.
Target AC: AC-4.1, AC-4.2, AC-4.3, AC-4.4.

Rinci:
1. Formulir profil motor: nama/model, tipe (matic, bebek, sport), odometer awal. Satu motor aktif. Validasi input.
2. Onboarding dan empty state: bila belum ada profil, arahkan ke formulir sebelum bisa memakai Tracking.
3. Layar Garage: kartu profil motor dengan aksi edit (termasuk koreksi odometer manual, AC-1.10), daftar riwayat servis terbaru di atas.
4. Tombol Catat Servis membuka bottom sheet: pilih komponen (bisa lebih dari satu: Oli Mesin, Kampas Rem, V-Belt/Rantai, Ban), tanggal, konfirmasi. Konfirmasi mereset jarak sejak servis komponen tersebut ke 0 dan menyimpan ServiceRecord.
5. Fungsi domain untuk menghitung jarak sejak servis per komponen (odometer sekarang dikurangi odometer pada servis terakhir komponen, atau odometer awal bila belum pernah).
6. Header Garage memuat tombol menuju Riwayat Trip dan Pengaturan (rute masih kosong).
7. Unit test untuk perhitungan jarak sejak servis.

Batasan: tanpa multi-motor, tanpa sinkronisasi cloud.

Selesai bila: profil tersimpan dan bertahan setelah aplikasi ditutup, Catat Servis mereset komponen yang dipilih, tampilan cocok dengan desain di dua tema.

Setelah selesai: ringkas cara uji, AC yang lulus, asumsi.
```

## Fase 3: Peta dan GPS

```
Kerjakan Fase 3 (Peta dan GPS) sesuai docs/PRD.md Bab 4, 5.1, 5.6, dan 12.
Acuan tampilan: docs/design/html/tracking_motopulse, tracking_mencari_gps_motopulse, tracking_peta_digeser_motopulse, izin_lokasi_ditolak_motopulse, dan versi _siang_ masing-masing.
Target AC: AC-1.1, AC-1.8, AC-1.9, AC-6.1, AC-6.2.

Rinci:
1. Integrasi Google Maps SDK for Android lewat SupportMapFragment. API key dibaca dari local.properties (manifest placeholder), tidak masuk repositori. Tulis langkah setup API key dan SHA-1 di README.md.
2. Peta gelap lewat MapStyleOptions (Map Style JSON) yang selaras palet DESIGN.md, peta terang memakai gaya standar.
3. Izin lokasi (fine) diminta kontekstual saat pertama membuka Tracking. Bila ditolak: layar Izin Lokasi Ditolak dengan tombol ke pengaturan aplikasi. Tanpa crash.
4. FusedLocationProviderClient untuk lokasi (belum Foreground Service, itu Fase 4). Tampilkan posisi sebagai panah di peta.
5. State Siap: chip status GPS (Mencari sinyal GPS..., lalu GPS siap), metrik bernilai 0 berwarna redup, tombol Mulai Berkendara nonaktif sampai GPS fix.
6. Tombol Lokasi Saya (lingkaran 52dp, ikon crosshair, kanan bawah di atas tombol utama): mode Follow (terisi oranye) dan Free (abu dengan outline oranye) saat pengguna menggeser peta (deteksi gestur kamera). Menekan tombol mengembalikan kamera dan mengaktifkan Follow. Tombol ada dan terlihat jelas di tema terang maupun gelap (border tipis).
7. Heading ikon dan rotasi peta: SensorManager accelerometer dan magnetometer dengan getRotationMatrix dan getOrientation serta low-pass filter. Bila kecepatan 5 km/jam atau lebih, pakai GPS bearing. Peralihan dihaluskan. Ambang di Constants.
8. Listener sensor didaftarkan hanya saat layar Tracking aktif dan dilepas saat pause.

Batasan: jangan merekam trip, jangan menyimpan titik rute.

Selesai bila: peta tampil dengan posisi pengguna, Lokasi Saya berfungsi dua mode, panah mengikuti arah saat diam (magnetometer) dan saat bergerak (GPS bearing), penolakan izin ditangani.

Setelah selesai: ringkas cara uji (termasuk uji kompas dengan memutar HP), AC yang lulus, asumsi.
```

## Fase 4: Tracker (Foreground Service, trip, odometer, riwayat)

```
Kerjakan Fase 4 (Tracker) sesuai docs/PRD.md Bab 5.1, 6, 9, dan 12.
Acuan tampilan: docs/design/html/tracking_motopulse (state Berkendara), ringkasan_trip_motopulse, riwayat_trip_motopulse, riwayat_trip_kosong_motopulse, detail_trip_motopulse, dan versi _siang_ masing-masing.
Target AC: AC-1.2, AC-1.3, AC-1.4, AC-1.5, AC-1.6, AC-1.7 (bagian simpan dan odometer), AC-1.10, AC-1.11.

Rinci:
1. Foreground Service bertipe location dengan notifikasi persisten (MotoPulse merekam perjalanan) dan tombol Jeda dan Selesai di notifikasi. Tracking tetap jalan saat layar mati. Izin notifikasi Android 13+ diminta saat pertama Mulai.
2. Mulai Berkendara memulai sesi: polyline oranye real-time, metrik (kecepatan, jarak, durasi, rata-rata, maksimal), tombol berubah merah Selesai Berkendara. Layar Tracking state Berkendara sesuai desain.
3. Filter titik GPS (nilai di Constants): buang titik dengan accuracy lebih dari 25 m, abaikan perpindahan di bawah 3 m atau kecepatan di bawah 1 km/jam. Berhenti di lampu merah tidak menambah jarak.
4. Jeda dan Lanjut: jarak dan durasi tidak bertambah saat jeda.
5. Simpan TrackPoint ke Room tiap 10 detik atau 50 titik. Pemulihan: saat aplikasi dibuka dan ada Trip berstatus active atau paused, tampilkan dialog Lanjutkan trip yang belum selesai?
6. Selesai Berkendara: simpan Trip final, tambahkan jarak (km, 2 desimal) ke odometer motor, buka layar Ringkasan Trip (peta pratinjau rute, jarak besar, grid durasi, rata-rata, maksimal, odometer baru). Kartu Analisis Kesehatan berisi placeholder statis, belum memanggil Gemini.
7. Riwayat Trip (dari header Garage): daftar dikelompokkan per tanggal dengan thumbnail rute, empty state, dan Detail Trip (rute penuh, metrik, tombol Hapus Trip dengan konfirmasi).
8. Sederhanakan titik polyline untuk tampilan bila lebih dari 2.000 titik.
9. Unit test untuk filter GPS dan penghitungan jarak.

Batasan: belum ada Pocket Mode, sensor cahaya, atau Gemini.

Selesai bila: trip 5 menit (jalan kaki atau simulasi lokasi) terekam saat layar mati, jarak masuk akal, odometer bertambah, trip bisa dipulihkan setelah aplikasi ditutup paksa, riwayat dan detail tampil sesuai desain.

Setelah selesai: ringkas cara uji (termasuk uji berhenti 2 menit dan layar mati), AC yang lulus, asumsi.
```

## Fase 5: Sensor UX (cahaya, proximity, pengaturan)

```
Kerjakan Fase 5 (Sensor UX) sesuai docs/PRD.md Bab 4, 5.2, dan 12.
Acuan tampilan: docs/design/html/pengaturan_motopulse dan pengaturan_siang_motopulse. Untuk Pocket Mode: overlay hitam penuh.
Target AC: AC-2.1, AC-2.2, AC-2.3, AC-2.4.

Rinci:
1. Light sensor: tema gelap bila lux di bawah 30 selama minimal 3 detik, kembali terang bila lux di atas 120 selama minimal 3 detik (histeresis, semua ambang di Constants). Berlaku untuk UI dan peta. Pilihan Otomatis, Terang, Gelap di Pengaturan sudah ada dari Fase 1: sambungkan Otomatis ke sensor.
2. Proximity sensor: saat tracking aktif dan sensor tertutup minimal 2 detik, tampilkan overlay hitam penuh yang memblokir sentuhan dan meredupkan layar. Hilang saat sensor terbuka. Selama overlay aktif, abaikan light sensor. GPS dan Foreground Service tetap berjalan.
3. Pocket Mode hanya aktif saat tracking berjalan dan bisa dimatikan di Pengaturan.
4. Layar Pengaturan sesuai desain: bagian Tampilan (Tema, segmented control) dan Berkendara (Mode Saku, switch). Bagian Akun dan Tentang dibuat sebagai placeholder sampai Fase 8.
5. Semua listener sensor didaftarkan hanya saat dibutuhkan dan dilepas di onPause atau saat layanan berhenti.

Batasan: jangan menyentuh logika tracker selain menyambung ke status tracking.

Selesai bila: menutup sensor cahaya mengganti tema setelah jeda 3 detik tanpa berkedip, menutup proximity saat tracking memunculkan overlay dan GPS tetap merekam, pengaturan tersimpan.

Setelah selesai: ringkas cara uji simulasi ruangan (menutup sensor cahaya dan proximity), AC yang lulus, asumsi.
```

## Fase 6: Gemini (estimasi kesehatan, dashboard, notifikasi)

```
Kerjakan Fase 6 (Gemini) sesuai docs/PRD.md Bab 5.3, 8, dan 12.
Acuan tampilan: docs/design/html/kesehatan_motopulse, ringkasan_trip_motopulse, dan versi _siang_ masing-masing.
Target AC: AC-3.1, AC-3.2, AC-3.3, AC-3.4, AC-3.5, AC-3.8, AC-3.9.

Rinci:
1. Integrasi Gemini lewat REST: POST ke https://generativelanguage.googleapis.com/v1beta/models/{MODEL}:generateContent dengan header x-goog-api-key, memakai OkHttp di ExecutorService, hasil diposting ke main thread. Body berisi contents, systemInstruction, dan generationConfig (temperature, responseMimeType). Nama model di Constants (pilih dari daftar model di Google AI Studio). API key dibaca dari local.properties lewat BuildConfig (GEMINI_API_KEY) dan tidak pernah di-commit. Risiko key berada di APK diterima untuk tugas ini.
2. Setelah Selesai Berkendara, bangun ringkasan teks teragregasi persis seperti Bab 8.2: model dan tipe motor, odometer, metrik trip, jarak sejak servis dan interval per komponen. Dilarang mengirim koordinat atau data sensor mentah.
3. System instruction dari Bab 8.1. Konfigurasi: temperature 0.2, response MIME type application/json, timeout 10 detik. Skema JSON sesuai Bab 8.3 dengan validasi ketat.
4. Bila JSON tidak valid: ulangi satu kali. Bila tetap gagal, tidak ada internet, atau timeout: fallback lokal (persentase = 100 dikurangi jarak sejak servis dibagi interval dikali 100, dibatasi 0 sampai 100) dan tampilkan pesan ramah dengan tombol Coba Lagi.
5. Simpan hasil ke ComponentState (healthPercent, remainingKm, advice, updatedAt).
6. Dashboard Kesehatan sesuai desain: header motor dan odometer, 4 komponen dengan persentase, progress bar berwarna status (hijau di atas 50, kuning 20 sampai 50, merah di bawah 20), sisa km, banner peringatan bila ada komponen di bawah 20 persen, kartu Saran Mekanik AI (maksimal 3 kalimat). Saran ban menyebut kondisi ban juga bergantung usia dan kedalaman alur.
7. Sambungkan kartu Analisis Kesehatan di Ringkasan Trip dengan state loading, hasil, dan error.
8. Notifikasi lokal Servis segera saat komponen di bawah 20 persen, maksimal sekali per komponen sampai servis dicatat. Channel notifikasi terpisah.
9. Unit test untuk parser JSON, fallback, dan ambang status.

Batasan: chatbot belum dikerjakan.

Selesai bila: setelah trip, dashboard terisi dari Gemini, mode pesawat memunculkan fallback lokal tanpa crash, 5 panggilan dengan input identik menghasilkan persentase dalam selisih 5 poin.

Setelah selesai: ringkas cara uji, AC yang lulus, asumsi, dan hasil uji konsistensi.
```

## Fase 7: Chatbot Mekanik

```
Kerjakan Fase 7 (Chatbot) sesuai docs/PRD.md Bab 5.3 (AC-3.6 sampai AC-3.8), 8.4, dan 12.
Acuan tampilan: docs/design/html/mekanik_ai_motopulse dan mekanik_ai_siang_motopulse.

Rinci:
1. UI chat sesuai desain: bubble pengguna oranye, bubble AI surface gelap, chip konteks di atas (contoh: Vario 125 • 12.480 km • Trip terakhir 18 km), tiga chip pertanyaan saran, input bar dengan tombol kirim.
2. Setiap pesan disisipi konteks otomatis lewat system instruction (Bab 8.4): model motor, tipe, odometer, jarak sejak servis tiap komponen, ringkasan trip terakhir. Kirim ulang maksimal 10 pesan terakhir sebagai riwayat sesi.
3. Guardrail: hanya topik sepeda motor, saran bengkel untuk rem, kelistrikan, dan bahan bakar, disclaimer Saran AI bersifat perkiraan, bukan pengganti pemeriksaan mekanik. Tampilkan disclaimer di layar chat.
4. Indikator loading, penanganan error (tanpa internet, timeout, kuota) dengan pesan ramah dan Coba Lagi.
5. Riwayat chat hanya selama sesi, tidak perlu disimpan permanen.

Batasan: tidak ada input teks selama trip aktif (nonaktifkan atau sembunyikan input saat tracking berjalan).

Selesai bila: pertanyaan Kenapa motor brebet? dijawab dengan merujuk data motor dari konteks, jawaban di bawah 5 detik pada koneksi normal, error tidak menyebabkan crash.

Setelah selesai: ringkas cara uji, AC yang lulus, asumsi.
```

## Fase 8: Autentikasi dan Privasi

```
Kerjakan Fase 8 (Autentikasi) sesuai docs/PRD.md Bab 5.5, 5.6 (AC-6.3), dan 12.
Acuan tampilan: docs/design/html/login_motopulse, pengaturan_motopulse, privasi_dan_data_motopulse, dan versi _siang_ masing-masing.
Target AC: AC-5.1 sampai AC-5.6, AC-6.3.

Rinci:
1. Login tanpa Firebase. Google Sign-In lewat Credential Manager (GetGoogleIdOption dengan OAuth Web Client ID) memakai API callback untuk Java (CredentialManagerCallback), bukan GoogleSignInClient lama. Tulis di README.md langkah setup: OAuth Client ID (Android dan Web) di Google Cloud dan pendaftaran SHA-1 debug dan release.
2. Layar Login sesuai desain: tombol Lanjutkan dengan Google, tautan Lanjut tanpa akun. Sembunyikan form email, kata sandi, tombol Masuk, pembatas atau, dan tautan Daftar yang ada di desain Stitch (login hanya lewat Google dan mode tamu), lalu rapikan jarak vertikal.
3. Tidak ada pendaftaran email. Simpan data akun Google (nama, email, URL foto) di SharedPreferences untuk ditampilkan di Pengaturan.
4. Sesi tersimpan setelah aplikasi ditutup. Mode tamu memberi akses penuh ke semua fitur inti.
5. Pengaturan bagian Akun: avatar, nama, email, tombol Keluar (atau tombol Masuk dengan Google untuk tamu). Data tetap lokal, tidak ada sinkronisasi cloud.
6. Tanpa internet: pengguna login atau tamu tetap bisa membuka data lokal dan memakai tracker.
7. Layar Privasi dan Data (dari Pengaturan) sesuai desain: data di perangkat, data yang dikirim ke AI (hanya ringkasan jarak dan data motor, tanpa koordinat), izin yang digunakan, dan disclaimer AI.
8. Alur awal: Login, lalu onboarding profil motor bila kosong, lalu layar Tracking.

Batasan: jangan menambah Firestore atau sinkronisasi.

Selesai bila: login Google, mode tamu, dan logout berfungsi, sesi bertahan setelah aplikasi ditutup, tidak ada secret di repositori.

Setelah selesai: ringkas cara uji, AC yang lulus, asumsi.
```

## Fase 9: Polesan, pengujian, dan serah terima

```
Kerjakan Fase 9 (Polesan dan uji) sesuai docs/PRD.md Bab 11, 13, 15.

Tugas:
1. Audit paritas tema: bandingkan setiap layar di tema terang dan gelap terhadap docs/design. Pastikan jumlah elemen sama (termasuk tombol Lokasi Saya, chip GPS) dan kontras terjaga di peta terang. Daftar selisih lalu perbaiki.
2. Audit token: cari hex atau angka dp yang ditulis langsung di layar dan pindahkan ke token.
3. Audit state: loading, error, kosong, izin ditolak ada di semua layar yang relevan.
4. Jalankan skenario uji manual Bab 11 satu per satu dan buat tabel hasil (lulus, gagal, catatan) di docs/TEST-REPORT.md.
5. Uji soak: tracking dengan 5 sensor aktif 30 menit tanpa force close. Catat penggunaan baterai per jam.
6. Pastikan tombol minimal 56dp dan tidak ada input teks saat trip berjalan.
7. Periksa keamanan: tidak ada API key atau secret di repositori, key Maps dibatasi package name dan SHA-1, key Gemini hanya di local.properties.
8. Lengkapi README.md (cara build, setup Google Cloud (Maps API key, OAuth Client ID), Gemini API key dari AI Studio, cara menjalankan demo) dan ASSUMPTIONS.md.
9. Build debug APK yang siap didemokan.

Batasan: tidak menambah fitur baru. Hanya perbaikan, pengujian, dan dokumentasi.

Selesai bila: semua AC pada PRD Bab 5 lulus, skenario uji Bab 11 lulus, Definition of Done Bab 15 terpenuhi.

Setelah selesai: berikan daftar AC dengan status, daftar bug yang tersisa, dan checklist demo Kamis 10 Desember 2026.
```

## Prompt Perbaikan Visual (dipakai setelah tiap fase)

```
Bandingkan hasil layar [nama layar] dengan docs/design/html/[nama_layar]_motopulse dan docs/design/html/[nama_layar]_siang_motopulse (buka code.html di browser).
Selisih yang saya temukan:
1. [contoh: angka kecepatan lebih kecil dari desain]
2. [contoh: tombol Lokasi Saya tidak ada di tema terang]
3. [contoh: warna aksen terlalu pucat di tema terang]
Perbaiki hanya selisih ini memakai token dari docs/DESIGN.md. Jangan mengubah logika atau layar lain. Setelah selesai, sebutkan file yang diubah.
```

## Prompt Pemulihan (bila agent melenceng atau sesi baru)

```
Baca ulang docs/PRD.md dan docs/DESIGN.md. Kita sedang di Fase [N]. Periksa kode saat ini terhadap AC fase 1 sampai [N], daftar AC yang sudah lulus, belum, dan menyimpang dari PRD. Jangan mengubah kode dulu. Berikan laporan lalu tunggu instruksi.
```

## Urutan pemangkasan bila waktu mepet

Dari PRD Bab 12: pangkas dulu Login Google (pertahankan mode tamu), lalu detail Riwayat Trip, pemulihan trip tertutup paksa, dan Pengaturan tema manual. **Jangan pernah dipangkas:** Tracker, peta, odometer, Gemini, dan Chatbot.

## Prompt DESIGN.md (jalankan setelah Prompt 0, sebelum Fase 1)

```
Baca docs/design/motopulse_design_system.md dan semua file code.html (CSS dan kelas Tailwind) di docs/design/html, versi malam dan versi _siang_.
Buat docs/DESIGN.md yang berisi:
1. Token warna final tema gelap dan terang (hex) untuk: latar, surface, teks utama, teks sekunder, aksen, status good/warn/critical, pemisah. Nilai tema terang ada di CSS khusus (kelas day-*) pada file _siang_, bukan di config Tailwind. Gunakan nilai persis dari HTML, jangan menebak.
2. Font (Barlow), 3 ukuran teks (px dikonversi ke sp), gaya angka besar (ukuran dan bobot).
3. Radius, tinggi tombol, margin layar, dan skala spasi (px dikonversi ke dp).
4. Daftar komponen berulang (tombol utama, tombol sekunder, kartu komponen kesehatan, chip status GPS, tombol Lokasi Saya, bubble chat, baris daftar, top bar, bottom navigation) beserta ukuran dan warna per tema.
5. Daftar layar yang ditemukan (nama folder) dan elemen di tiap layar.
6. Tabel selisih: elemen yang ada di satu tema tetapi tidak di tema lain pada layar yang sama (contoh: chip di atas layar Tracking berbeda isi antara malam dan siang).
7. Layar atau state di PRD Bab 10 yang belum ada desainnya.
Catatan: HTML adalah referensi web, nantinya diterjemahkan ke layout XML Android (Java), bukan disalin. Ikon Material Symbols dibuat sebagai vector drawable, font Barlow dimasukkan ke res/font.
Jangan menulis kode aplikasi.
```

## Prasyarat sebelum eksekusi

**Struktur folder minimal sebelum Prompt 0** (folder app dibuat oleh agent, jangan dibuat manual):

```
motopulse/
  .gitignore        (local.properties, *.keystore, build/, .idea/)
  README.md
  docs/
    PRD.md
    AGENT-PROMPTS.md
    design/
      motopulse_design_system.md
      html/         (semua folder layar dari zip Stitch, nama folder asli)
```

**Disiapkan sendiri di luar repo:**

| Sebelum | Siapkan |
| --- | --- |
| Prompt 0 | Package name final (default com.motopulse.app), Android Studio, JDK 17, Realme C55 dengan USB debugging |
| Fase 3 (peta) | Project Google Cloud, aktifkan Maps SDK for Android dan billing, buat API key lalu batasi ke package name dan SHA-1 (ambil lewat Gradle signingReport). Isi MAPS\_API\_KEY di local.properties |
| Fase 6 (Gemini) | API key dari Google AI Studio khusus proyek ini. Isi GEMINI\_API\_KEY di local.properties dan pilih nama model dari daftar di AI Studio |
| Fase 8 (login) | OAuth Client ID (Android dan Web) di project Google Cloud yang sama, dengan SHA-1 debug terdaftar. Tidak memakai Firebase |

