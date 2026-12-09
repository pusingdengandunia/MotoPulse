# PRD Final: MotoPulse (MVP Android)

**Aplikasi Riding Tracker dengan Pengingat Perawatan dan Asisten Mekanik AI Berbasis Sensor Smartphone**

| Atribut | Keterangan |
| --- | --- |
| Produk | MotoPulse (MVP Android) |
| Versi dokumen | 1.0 (final, siap dieksekusi agent) |
| Penyusun / Tim | \[isi nama penyusun / tim\] |
| Target pengumpulan | Kamis, 10 Desember 2026 |
| Perangkat acuan | Android kelas menengah (Realme C55), minSdk 26 |
| Teknologi inti | GNSS, Accelerometer, Magnetometer, Light, Proximity, Google Maps SDK for Android, Gemini API (API key langsung), Google Sign-In |

## 0. Instruksi untuk Agent Eksekutor

Dokumen ini adalah satu-satunya sumber kebenaran. Ikuti aturan berikut:

1. Semua keputusan teknis sudah dikunci di Bab 7. Jangan mengganti library, arsitektur, atau provider tanpa alasan tertulis.
2. Kerjakan sesuai urutan fase di Bab 12. Setiap fase harus bisa di-build dan dijalankan sebelum lanjut.
3. Fitur di luar Bab 3 (In-Scope) dilarang ditambahkan.
4. Semua teks UI dalam Bahasa Indonesia. Semua nama kode (class, fungsi, variabel) dalam Bahasa Inggris.
5. Semua nilai konfigurasi (interval servis, ambang lux, ambang kecepatan, nama model Gemini) ditaruh di satu file konstanta, bukan ditulis tersebar.
6. Jangan menaruh API key (termasuk Google Maps) atau secret di repositori. Batasi (restrict) API key Maps ke package name dan SHA-1 aplikasi. API key Gemini disimpan di local.properties dan dibaca lewat BuildConfig. Gunakan `local.properties` yang masuk `.gitignore`.
7. Tandai tiap acceptance criteria (AC) sebagai lulus hanya setelah diuji di perangkat atau emulator.
8. Bila ada ketidakjelasan, pilih opsi paling sederhana yang memenuhi AC dan catat asumsinya di `ASSUMPTIONS.md`.

## 1. Konteks dan Latar Belakang

### 1.1 Masalah

Pengendara sepeda motor harian sering lupa kapan harus mengganti oli mesin, kampas rem, V-belt/rantai, dan ban. Pencatatan manual di buku servis sering terabaikan, sedangkan solusi berbasis perangkat keras tambahan (modul OBD-II) tidak kompatibel dengan banyak motor di Indonesia dan memerlukan biaya ekstra.

### 1.2 Tujuan Produk

- Menyediakan riding tracker yang memanfaatkan sensor bawaan smartphone tanpa perangkat keras eksternal.
- Menghitung jarak tempuh otomatis melalui GPS dan menggabungkannya dengan riwayat servis untuk mengestimasi kesehatan komponen menggunakan Gemini AI.
- Menyediakan asisten mekanik interaktif berbasis AI yang memahami konteks data motor dan perjalanan terakhir pengguna.
- Menyediakan login akun Google dengan mode tamu.

### 1.3 Kesesuaian dengan Ketentuan Tugas (Final Project)

| Kriteria | Dipenuhi oleh | Bab |
| --- | --- | --- |
| Implementasi Maps | Google Maps SDK for Android, live tracking, polyline rute, tombol Lokasi Saya, rotasi peta, tema siang/malam | 5.1, 5.2 |
| Implementasi GPS | GNSS untuk rute, jarak, durasi, kecepatan, odometer | 5.1 |
| Pemanfaatan AI | Gemini API untuk estimasi kesehatan komponen pasca-trip dan chatbot mekanik dengan injeksi konteks | 5.3 |

## 2. Target Pengguna

Pengendara harian (matic, bebek, sport) yang memakai smartphone Android dan membutuhkan pengingat perawatan praktis serta konsultasi mekanik cepat.

**Persona acuan:** Budi, 28 tahun, pengemudi ojek online di Surabaya, motor matic 125 cc, berkendara 60 sampai 100 km per hari, menaruh HP di holder atau saku jaket.

## 3. Ruang Lingkup

### In-Scope (wajib di MVP)

- Login Google (Credential Manager, tanpa Firebase) dengan mode tamu.
- Pelacakan rute GPS (live tracking, polyline) dan odometer digital.
- Tombol Lokasi Saya dengan mode Follow dan Free.
- Kompas dan rotasi peta (Accelerometer + Magnetometer + GPS bearing).
- Tema peta siang/malam otomatis (Light sensor).
- Pocket Riding Mode (Proximity sensor).
- Estimasi kesehatan komponen pasca-trip via Gemini API.
- Chatbot AI Mekanik dengan injeksi konteks.
- Profil motor (Garage), riwayat servis manual, riwayat trip.
- Pengingat servis lewat notifikasi lokal.

### Out-of-Scope (fase lanjutan)

- Sinkronisasi cloud data per akun (Firestore). Data tetap lokal.
- Perangkat keras eksternal (OBD-II, Bluetooth ECU).
- Lean angle presisi (butuh gyroscope), deteksi harsh braking atau jalan berlubang.
- Navigasi turn-by-turn dan live traffic.
- Fitur sosial, komunitas, leaderboard.
- Multi-motor (MVP hanya satu motor aktif).

## 4. Pemetaan 5 Sensor

| Sensor | Fitur | Perilaku wajib |
| --- | --- | --- |
| GNSS | Live tracker, odometer | Update lokasi tiap 1 sampai 2 detik saat tracking. Terapkan filter akurasi (Bab 5.1). |
| Accelerometer | Kompas | Dipakai bersama Magnetometer lewat `SensorManager.getRotationMatrix` dan `getOrientation`, dengan low-pass filter. |
| Magnetometer | Kompas | Heading saat motor diam atau berkecepatan di bawah 5 km/jam. |
| Light | Tema siang/malam | Dengan histeresis dan jeda (Bab 5.2). |
| Proximity | Pocket Mode | Hanya aktif saat tracking berjalan (Bab 5.2). |

Catatan: Accelerometer dan Magnetometer adalah fusi sensor untuk satu fitur kompas. Saat kecepatan 5 km/jam atau lebih, heading memakai **GPS bearing**, bukan magnetometer, karena magnetometer terganggu logam rangka dan mesin motor.

## 5. Kebutuhan Fungsional

### 5.1 Riding Tracker dan Peta

**User story:** Sebagai pengendara, saya ingin aplikasi merekam rute dan jarak saya sehingga odometer motor saya selalu terpantau.

**Acceptance criteria:**

- AC-1.1: Layar Tracking menampilkan Google Maps dengan posisi pengguna (panah) sebelum tombol Mulai ditekan (state Siap). Chip status GPS menampilkan "Mencari sinyal GPS..." lalu "GPS siap". Tombol Mulai nonaktif sampai GPS fix didapat.
- AC-1.2: Menekan **Mulai Berkendara** memulai sesi: polyline oranye digambar real-time, metrik (kecepatan, jarak, durasi, kecepatan rata-rata, kecepatan maksimal) berjalan, tombol berubah menjadi merah **Selesai Berkendara**.
- AC-1.3: Tracking berjalan di **Foreground Service** dengan notifikasi persisten ("MotoPulse merekam perjalanan") sehingga tetap jalan saat layar mati atau aplikasi di latar belakang.
- AC-1.4: **Filter titik GPS**: abaikan titik dengan accuracy lebih dari 25 m. Abaikan perpindahan di bawah 3 m atau saat kecepatan di bawah 1 km/jam, agar jarak tidak membengkak saat berhenti di lampu merah.
- AC-1.5: Tombol **Jeda** dan **Lanjut** tersedia. Jarak tidak bertambah saat jeda.
- AC-1.6: Titik rute disimpan ke database tiap 10 detik atau 50 titik, sehingga bila aplikasi tertutup paksa, trip dapat dipulihkan dengan dialog "Lanjutkan trip yang belum selesai?".
- AC-1.7: Menekan **Selesai Berkendara** menyimpan trip, menambahkan jarak (km, dibulatkan 2 desimal) ke odometer virtual, lalu memicu analisis kesehatan (Bab 5.3) dan menampilkan layar Ringkasan Trip. Pemicu analisis ke Gemini diaktifkan di Fase 6; sebelum itu (Fase 4) kartu analisis memakai placeholder.
- AC-1.8: **Tombol Lokasi Saya** (lingkaran 52dp, ikon crosshair) di kanan bawah, di atas tombol aksi utama. Mode **Follow** (default saat tracking): kamera mengikuti posisi. Bila pengguna menggeser peta, masuk mode **Free** dan tombol berubah menjadi abu dengan outline oranye. Menekan tombol mengembalikan kamera ke posisi pengguna dan mengaktifkan Follow. Bila izin lokasi belum ada, tombol meminta izin.
- AC-1.9: Heading ikon motor dan rotasi peta: GPS bearing bila kecepatan 5 km/jam atau lebih, magnetometer bila di bawahnya. Peralihan dihaluskan (interpolasi) agar tidak melompat.
- AC-1.10: Pengguna dapat mengoreksi odometer manual di Garage (nilai bisa diedit).
- AC-1.11: Layar **Riwayat Trip** menampilkan daftar trip (tanggal, jarak, durasi) dan detail trip dengan rute di peta. Layar ini dibuka dari ikon riwayat (history) di header Garage.

### 5.2 Smart Sensor UX

**User story:** Sebagai pengendara, saya ingin layar tidak kepencet saat masuk saku dan peta tidak menyilaukan saat malam.

- AC-2.1: **Light Sensor** mengganti tema gelap bila lux di bawah 30 selama minimal 3 detik, dan kembali ke terang bila lux di atas 120 selama minimal 3 detik (histeresis, nilai di konstanta). Tema gelap berlaku untuk peta (Map Style JSON lewat MapStyleOptions) dan UI. Pengguna dapat memilih Otomatis, Terang, atau Gelap di pengaturan.
- AC-2.2: **Proximity Sensor**: saat tracking aktif dan sensor tertutup selama minimal 2 detik, tampilkan overlay hitam penuh yang memblokir sentuhan dan meredupkan layar. Overlay hilang saat sensor terbuka. Light sensor diabaikan selama Pocket Mode aktif (agar tema tidak berubah karena gelap di saku). GPS dan Foreground Service tetap berjalan.
- AC-2.3: Pocket Mode hanya aktif saat tracking berjalan. Pengguna dapat menonaktifkannya di pengaturan.
- AC-2.4: Seluruh listener sensor didaftarkan hanya saat dibutuhkan dan dilepas di `onPause` atau saat layanan berhenti, demi menghemat baterai.

### 5.3 Kesehatan Komponen dan Gemini AI

**User story:** Sebagai pengendara, saya ingin tahu estimasi sisa umur komponen motor dan bisa bertanya ke asisten AI.

**Komponen dipantau:** Oli Mesin, Kampas Rem, V-Belt/Rantai, Ban.

**Interval acuan** (nilai default umum, disimpan di konstanta dan dikirim ke prompt):

| Komponen | Matic | Bebek | Sport |
| --- | --- | --- | --- |
| Oli Mesin | 2.500 km | 2.500 km | 3.000 km |
| Kampas Rem | 15.000 km | 15.000 km | 12.000 km |
| V-Belt (matic) / Rantai (bebek, sport) | 20.000 km | 20.000 km | 20.000 km |
| Ban | 25.000 km | 25.000 km | 20.000 km |

- AC-3.1: Setiap Selesai Berkendara, aplikasi mengirim **ringkasan teks teragregasi** ke Gemini: model dan tipe motor, odometer, jarak sejak servis terakhir per komponen, interval acuan per komponen, jarak trip, serta metrik trip (rata-rata dan maksimal kecepatan, durasi). **Tidak pernah** mengirim koordinat atau data sensor mentah.
- AC-3.2: Gemini diminta membalas **JSON saja** dengan skema pada Bab 8. Aplikasi memvalidasi JSON. Bila tidak valid, ulangi satu kali. Bila tetap gagal atau tidak ada internet, gunakan **fallback lokal**: persentase = 100 dikurangi (jarak sejak servis dibagi interval dikali 100), dibatasi 0 sampai 100.
- AC-3.3: Konfigurasi panggilan: temperature 0.2, response MIME type JSON, timeout 10 detik.
- AC-3.4: Dashboard Kesehatan menampilkan 4 komponen dengan persentase, progress bar berwarna status (hijau di atas 50 persen, kuning 20 sampai 50 persen, merah di bawah 20 persen), sisa km, dan banner peringatan bila ada komponen di bawah 20 persen.
- AC-3.5: Kartu **Saran Mekanik AI** menampilkan ringkasan dan saran dari Gemini (maksimal 3 kalimat). Untuk ban, saran menyebut bahwa kondisi ban juga bergantung pada usia dan kedalaman alur, bukan jarak saja.
- AC-3.6: **Chatbot Mekanik**: setiap pesan pengguna otomatis disisipi konteks (model motor, tipe, odometer, jarak sejak servis tiap komponen, ringkasan trip terakhir) lewat system instruction. Riwayat chat sesi berjalan dikirim ulang tiap permintaan (maksimal 10 pesan terakhir). Chip konteks di atas chat menampilkan ringkasan data yang dipakai.
- AC-3.7: Guardrail chatbot: hanya menjawab topik motor dan perawatannya. Untuk perbaikan berisiko (rem, kelistrikan, bahan bakar) selalu menyarankan bengkel resmi. Tampilkan disclaimer: "Saran AI bersifat perkiraan, bukan pengganti pemeriksaan mekanik."
- AC-3.8: Error handling: tidak ada internet, timeout, atau kuota habis menghasilkan pesan ramah dan tombol Coba Lagi. Aplikasi tidak crash.
- AC-3.9: Notifikasi lokal "Servis segera" muncul saat komponen turun di bawah 20 persen (maksimal sekali per komponen sampai servis dicatat). Mendukung izin notifikasi Android 13+.

### 5.4 Garage

- AC-4.1: Pengguna mengisi profil motor: nama/model, tipe (matic, bebek, sport), odometer awal. Hanya satu motor aktif.
- AC-4.2: Tombol **Catat Servis** membuka bottom sheet pilihan komponen (bisa lebih dari satu) dan tanggal. Konfirmasi mereset jarak sejak servis komponen tersebut ke 0 dan menyimpan entri riwayat servis (tanggal, komponen, odometer).
- AC-4.3: Daftar riwayat servis ditampilkan terurut terbaru.
- AC-4.4: Onboarding dan empty state: bila belum ada profil motor, arahkan pengguna ke formulir profil sebelum bisa memulai tracking.

### 5.5 Autentikasi

**User story:** Sebagai pengendara, saya ingin masuk dengan akun Google agar nama dan foto profil saya tampil di aplikasi.

- AC-5.1: Layar Login: tombol "Lanjutkan dengan Google" (Credential Manager) dan tautan "Lanjut tanpa akun".
- AC-5.2: Login hanya lewat Google dan mode tamu. Form email/password, tombol Masuk, dan tautan Daftar pada desain Stitch disembunyikan di aplikasi (selisih desain yang disengaja).
- AC-5.3: Sesi tersimpan saat aplikasi ditutup dan dibuka kembali. Pengguna dapat logout dari halaman Pengaturan.
- AC-5.4: Mode tamu memberi akses penuh ke semua fitur inti. Login hanya menampilkan nama dan foto profil.
- AC-5.5: Tanpa internet, pengguna yang sudah login atau mode tamu tetap bisa membuka data lokal dan memakai tracker.
- AC-5.6: Data tetap disimpan lokal. Sinkronisasi cloud adalah fase lanjutan.

### 5.6 Izin dan Privasi

- AC-6.1: Izin diminta kontekstual: lokasi (fine) saat pertama membuka Tracking, notifikasi (Android 13+) saat pertama Mulai, lokasi latar belakang tidak diminta bila Foreground Service dengan tipe location cukup.
- AC-6.2: Bila izin ditolak, tampilkan penjelasan dan tombol menuju pengaturan aplikasi. Aplikasi tidak crash.
- AC-6.3: Halaman Tentang/Privasi menyatakan: data yang dikirim ke Gemini hanya ringkasan jarak dan data motor, tanpa koordinat lokasi; data profil, trip, dan servis disimpan di perangkat.

## 6. Kebutuhan Non-Fungsional

- **Stabilitas:** tidak ada force close saat 5 sensor aktif bersamaan selama minimal 30 menit uji.
- **Latensi AI:** respons Gemini di bawah 5 detik pada koneksi normal, dengan indikator loading selama menunggu.
- **Baterai:** tracking 1 jam dengan layar mati maksimal sekitar 10 persen baterai (target uji, dicatat hasilnya).
- **Akurasi jarak:** selisih jarak GPS dengan odometer fisik motor di bawah 5 persen pada rute uji minimal 5 km.
- **Offline:** tracker, Garage, riwayat, dan fallback kesehatan lokal berfungsi tanpa internet. Hanya chatbot dan analisis Gemini yang butuh internet.
- **Keselamatan:** selama trip aktif, UI hanya menampilkan informasi minimal dan tombol besar (minimal 56dp). Tidak ada input teks selama trip berjalan.
- **Performa:** rendering polyline tetap lancar pada rute hingga 5.000 titik (sederhanakan titik untuk tampilan bila perlu).

## 7. Keputusan Teknis (Terkunci)

| Aspek | Keputusan |
| --- | --- |
| Bahasa dan UI | Java, XML Views dengan ViewBinding, Material Components |
| Arsitektur | MVVM (ViewModel + LiveData), ExecutorService untuk proses latar, satu Activity dengan Fragment dan Navigation Component |
| Peta | Google Maps SDK for Android (SupportMapFragment/MapView), memerlukan API key dan billing account aktif di Google Cloud. Tema gelap lewat Map Style JSON (MapStyleOptions) |
| Lokasi | FusedLocationProviderClient di dalam Foreground Service bertipe location |
| Sensor | SensorManager (accelerometer, magnetometer, light, proximity) |
| Database | Room (SQLite). SharedPreferences hanya untuk pengaturan ringan (tema, Pocket Mode), tidak untuk data trip |
| AI | Gemini API langsung dengan API key dari Google AI Studio, memakai REST (OkHttp atau HttpURLConnection) di ExecutorService. Nama model di konstanta, default model Flash terbaru yang tersedia |
| Auth | Google Sign-In lewat Credential Manager (API callback untuk Java) dengan OAuth Client ID dari project Google Cloud, tanpa Firebase. Data akun disimpan lokal |
| Notifikasi | NotificationManager, channel terpisah untuk tracking dan pengingat servis |
| minSdk / targetSdk | 26 / versi stabil terbaru |
| Keamanan key | API key Gemini berada di APK (disimpan di local.properties, dibaca lewat BuildConfig). Risiko diterima untuk keperluan tugas, lihat Bab 14. `local.properties` masuk `.gitignore` |

## 8. Spesifikasi Gemini

### 8.1 System instruction (estimasi kesehatan)

> Kamu adalah asisten perawatan sepeda motor. Berdasarkan data berikut, hitung persentase kesehatan setiap komponen memakai rumus: kesehatan = 100 dikurangi (jarak sejak servis dibagi interval dikali 100), dibatasi 0 sampai 100. Gunakan interval yang diberikan. Balas HANYA dengan JSON valid sesuai skema, tanpa teks lain, tanpa markdown.

### 8.2 Input (contoh isi pesan pengguna)

```
Motor: Honda Vario 125 (matic)
Odometer: 12480 km
Trip ini: 18.4 km, durasi 42 menit, rata-rata 26 km/jam, maks 61 km/jam
Oli Mesin: 1850 km sejak servis, interval 2500 km
Kampas Rem: 6200 km sejak servis, interval 15000 km
V-Belt: 9100 km sejak servis, interval 20000 km
Ban: 9100 km sejak servis, interval 25000 km
```

### 8.3 Skema output JSON

```
{
  "components": [
    {
      "name": "Oli Mesin",
      "health_percent": 26,
      "remaining_km": 650,
      "status": "warning",
      "advice": "string singkat"
    }
  ],
  "summary": "maksimal 3 kalimat"
}
```

Aturan: `name` salah satu dari Oli Mesin, Kampas Rem, V-Belt/Rantai, Ban. `status` salah satu dari `good`, `warning`, `critical`. `health_percent` integer 0 sampai 100.

### 8.4 System instruction (chatbot)

> Kamu adalah Mekanik MotoPulse, asisten perawatan sepeda motor berbahasa Indonesia. Gunakan konteks data motor yang diberikan. Jawab singkat dan praktis. Hanya bahas topik sepeda motor. Untuk masalah rem, kelistrikan, atau bahan bakar, sarankan pemeriksaan di bengkel. Jangan mengarang data yang tidak ada di konteks.

## 9. Model Data (Room)

| Entitas | Field utama |
| --- | --- |
| Motorcycle | id, name, type, baseOdometerKm, currentOdometerKm |
| Trip | id, startTime, endTime, distanceKm, durationSec, avgSpeedKmh, maxSpeedKmh, status (active, paused, finished) |
| TrackPoint | id, tripId, lat, lng, accuracy, speed, bearing, timestamp |
| ServiceRecord | id, date, component, odometerKm |
| ComponentState | component, kmSinceService, healthPercent, remainingKm, advice, updatedAt |
| ChatMessage (opsional, sesi) | role, text, timestamp |

Jarak sejak servis per komponen dihitung dari odometer saat ini dikurangi odometer pada servis terakhir komponen tersebut (atau odometer awal bila belum pernah dicatat).

## 10. Desain UI/UX

**Arah visual:** dashboard motor, gelap, tegas, informatif.

- **Warna:** latar #0F1115, surface #1A1D23, aksen oranye #FF6B1A. Mode terang: latar #FFFFFF, surface #F2F3F5, teks #14161A, aksen sama. Warna status hanya untuk kesehatan komponen: hijau #2ECC71, kuning #F5B301, merah #E5484D. Tanpa gradien dekoratif.
- **Token warna:** definisikan sekali (`colorSurface`, `colorOnSurface`, `colorAccent`, `colorStatusGood/Warn/Critical`) dan pakai di semua layar untuk tema terang dan gelap.
- **Tipografi:** satu keluarga font (Barlow atau Inter), tiga ukuran (judul, isi, keterangan). Angka kecepatan, jarak, dan odometer besar dan tebal.
- **Layout:** grid 8dp, margin layar 16dp, radius 12dp konsisten, garis pemisah 1dp, tanpa bayangan berat. Tombol minimal 56dp.
- **Ikon:** satu set (Material Symbols). Tanpa emoji.
- **Navigasi:** bottom navigation 4 tab: Tracking, Kesehatan, Mekanik AI, Garage. Layar Login di luar navigasi utama. Riwayat Trip dan Pengaturan diakses dari Garage.
- **Layar wajib:** Login, Tracking (state Siap, Mencari GPS, Berkendara, Pocket Mode), Ringkasan Trip, Kesehatan Komponen, Chatbot, Garage (profil, riwayat servis, Catat Servis), Riwayat Trip, Pengaturan (tema, Pocket Mode), Tentang/Privasi.
- **Paritas tema:** setiap elemen di mode gelap harus ada di mode terang, termasuk tombol Lokasi Saya. Tombol putih di peta terang wajib punya border tipis agar kontras.
- **Data contoh realistis** untuk pengujian: Honda Vario 125, odometer 12.480 km, pengguna di Surabaya.

## 11. Metrik Keberhasilan dan Rencana Pengujian

| Metrik | Target | Cara uji |
| --- | --- | --- |
| Trip Tracking Completion | Rute terekam, jarak dihitung, odometer terbarui tanpa crash | 3 trip uji (dalam ruangan simulasi, jalan kaki, berkendara) |
| Akurasi jarak | Selisih di bawah 5 persen dari odometer fisik | Rute uji minimal 5 km |
| Kepatuhan format AI | 100 persen respons lulus validasi JSON (setelah maksimal 1 ulang) | 20 panggilan uji |
| Konsistensi estimasi | Input sama menghasilkan persentase dalam selisih 5 poin | 5 panggilan dengan input identik |
| Stabilitas | Tidak ada force close, 5 sensor aktif 30 menit | Uji soak di Realme C55 |
| Latensi AI | Di bawah 5 detik | Stopwatch pada koneksi normal |
| Baterai | Sekitar 10 persen per jam (dicatat) | Tracking 1 jam layar mati |

**Skenario uji manual wajib:**

1. Izin lokasi ditolak lalu diberikan.
2. Kehilangan sinyal GPS di tengah trip (terowongan atau dalam ruangan).
3. Aplikasi ditutup paksa saat trip aktif lalu dipulihkan.
4. Berhenti 2 menit di lampu merah: jarak tidak bertambah.
5. Tutup sensor cahaya: tema berpindah ke gelap setelah jeda. Buka: kembali terang.
6. Tutup proximity saat tracking: overlay muncul dan sentuhan terblokir. Tracking tetap jalan.
7. Putar perangkat dalam ruangan untuk uji kompas (kecepatan di bawah 5 km/jam memakai magnetometer).
8. Mode pesawat: tracker jalan, analisis AI memakai fallback lokal, chatbot menampilkan pesan error.
9. Geser peta saat tracking lalu tekan Lokasi Saya: kamera kembali dan Follow aktif.
10. Login Google, mode tamu, logout.

**Catatan demo:** untuk demonstrasi di ruangan, sediakan mode simulasi lokasi (opsional, hanya build debug) karena GPS sering tidak mendapat sinyal di dalam ruangan.

## 12. Urutan Eksekusi (Fase untuk Agent)

| Fase | Isi | Selesai bila |
| --- | --- | --- |
| 1. Fondasi | Proyek Java + XML Views, tema terang/gelap dengan token, navigasi 4 tab, Room dan entitas, file konstanta | Aplikasi berjalan, navigasi dan tema berfungsi |
| 2. Garage | Profil motor, Catat Servis, riwayat servis, onboarding | AC-4.1 sampai AC-4.4 lulus |
| 3. Peta dan GPS | Google Maps SDK (SupportMapFragment), API key, izin lokasi, state Siap, Lokasi Saya, kompas dan heading | AC-1.1, AC-1.8, AC-1.9, AC-6.1 (izin lokasi), AC-6.2 lulus |
| 4. Tracker | Foreground Service, filter titik, polyline, jeda/lanjut, simpan trip, pemulihan, odometer, Riwayat Trip | AC-1.2 sampai AC-1.11 dan AC-6.1 (izin notifikasi) lulus; pemicu analisis AC-1.7 memakai placeholder |
| 5. Sensor UX | Light dengan histeresis, Proximity Pocket Mode, pengaturan tema | AC-2.1 sampai AC-2.4 lulus |
| 6. Gemini | Estimasi kesehatan (JSON, fallback lokal), Dashboard Kesehatan, notifikasi servis | AC-3.1 sampai AC-3.5, AC-3.8, AC-3.9 lulus |
| 7. Chatbot | UI chat, injeksi konteks, guardrail, error handling | AC-3.6 sampai AC-3.8 lulus |
| 8. Autentikasi | Google Sign-In (Credential Manager), mode tamu, logout | AC-5.1 sampai AC-5.6 dan AC-6.3 (halaman Privasi) lulus |
| 9. Polesan dan uji | Paritas tema, halaman Privasi, uji skenario Bab 11, perbaikan bug | Semua skenario uji lulus di Realme C55 |

Bila waktu mepet, **urutan pemangkasan** (dari yang pertama dipangkas): Login Google (pertahankan mode tamu), Riwayat Trip detail, pemulihan trip tertutup paksa, Pengaturan tema manual. **Jangan pernah dipangkas:** Tracker, peta, odometer, Gemini, Chatbot.

## 13. Risiko dan Mitigasi

| Risiko | Dampak | Mitigasi |
| --- | --- | --- |
| Proses dimatikan sistem (ColorOS agresif) | Rute terputus | Foreground Service, notifikasi persisten, petunjuk menonaktifkan optimasi baterai untuk aplikasi |
| Drift GPS saat diam | Odometer membengkak | Filter akurasi dan jarak minimum (AC-1.4) |
| Estimasi Gemini tidak konsisten | Angka berubah-ubah | Temperature rendah, JSON terstruktur, interval dalam prompt, fallback lokal |
| Kompas tidak akurat di motor | Arah salah | GPS bearing saat bergerak |
| Light sensor berkedip (terowongan) | Tema berkedip | Histeresis dan jeda 3 detik |
| Kuota atau error API | Fitur AI gagal | Penanganan error, fallback lokal, tombol Coba Lagi |
| OAuth Client ID atau SHA-1 belum didaftarkan di Google Cloud | Google Sign-In gagal | Buat OAuth Client ID (Android dan Web) dan daftarkan SHA-1 debug dan release di awal fase 8 |
| Waktu tersisa pendek | Fitur tidak selesai | Urutan fase dan urutan pemangkasan (Bab 12) |

## 14. Asumsi dan Dependensi

- Pengguna memiliki Android 8.0 (API 26) atau lebih baru dan koneksi internet untuk fitur AI dan login.
- Project Google Cloud mengaktifkan Maps SDK for Android (billing aktif, API key dibatasi) dan OAuth Client ID untuk Google Sign-In. API key Gemini dibuat di Google AI Studio khusus untuk proyek ini. Risiko diterima: API key Gemini berada di dalam APK dan dapat dibongkar. Mitigasi: key khusus proyek, tidak pernah di-commit, APK tidak dibagikan, key dihapus atau diputar setelah penilaian.
- Odometer virtual dapat berbeda dari odometer fisik; pengguna dapat mengoreksinya manual.
- Interval servis adalah nilai acuan umum, bukan rekomendasi pabrikan untuk model tertentu. Pengguna diminta mengacu pada buku servis motornya.
- Keselamatan: aplikasi tidak dimaksudkan untuk dioperasikan secara aktif saat motor berjalan. Interaksi dilakukan saat berhenti.

## 15. Definition of Done

- Semua AC pada Bab 5 lulus dan tercatat.
- Aplikasi berjalan stabil di Realme C55 selama uji soak 30 menit.
- Skenario uji Bab 11 lulus.
- Tidak ada API key atau secret di repositori.
- Terdapat `README.md` (cara build, setup Google Cloud, dan API key) dan `ASSUMPTIONS.md`.
- Demo siap pada Kamis, 10 Desember 2026.

## Riwayat Revisi

| Versi | Tanggal | Perubahan |
| --- | --- | --- |
| 1.0 | 7 Desember 2026 | PRD final: perbaikan judul dan klaim, penambahan autentikasi, tombol Lokasi Saya, foreground service, filter GPS, spesifikasi Gemini, rencana uji, fase eksekusi |
