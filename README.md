# MotoPulse

MotoPulse adalah proyek Android untuk pelacakan perjalanan motor, pengingat servis, dan asisten mekanik AI. Aplikasi menggunakan Java, satu Activity dengan Navigation Component, XML Views, ViewBinding, Material Components, dan Room. Section Garage akan menyimpan profil motor dan riwayat servis di perangkat.

## Panduan Pengembangan (Development Setup)

Ikuti langkah-langkah berikut untuk menjalankan project ini di lingkungan lokal Anda:

1. **Konfigurasi API Key**
   Siapkan dan aktifkan API untuk **Gemini** dan **Google Maps** melalui akun [Google Cloud Console](https://console.cloud.google.com/) masing-masing.

2. **Tambahkan API Key ke Project**
   Buka (atau buat jika belum ada) file `local.properties` di root direktori project, lalu masukkan API key Anda menggunakan format berikut:
   ```properties
   MAPS_API_KEY=YOUR_GMAPS_API_KEY
   GEMINI_API_KEY=YOUR_GEMINI_API_KEY
   
## How to Debug

1. Buka direktori proyek di Android Studio. Gunakan JDK 17 atau lebih baru untuk Gradle dan pasang Android SDK Platform 37 melalui SDK Manager.
2. Sinkronkan Gradle, lalu jalankan konfigurasi `app` pada perangkat atau emulator Android 8.0 (API 26) atau lebih baru.
3. Untuk membuat APK debug dari terminal Windows, jalankan `.\gradlew.bat :app:assembleDebug`.

## Tema dan pratinjau

Buka **Garage → Pengaturan** untuk memilih **Otomatis**, **Terang**, atau **Gelap**. Otomatis mengikuti tema perangkat. Pada APK debug, halaman ini juga membuka **Pratinjau Komponen** dalam kedua tema.

## Google Maps

1. Di proyek Google Cloud dengan billing aktif, aktifkan **Maps SDK for Android**.
2. Dari root proyek, jalankan `.\gradlew.bat :app:signingReport`. 
3. Buat API key. Pada **Application restrictions**, pilih **Android apps** dan masukkan package `com.motopulse.app` beserta SHA-1 tersebut. Pada **API restrictions**, pilih **Maps SDK for Android**. Tambahkan pasangan package dan SHA-1 lain bila tim menggunakan sertifikat berbeda.
4. Tambahkan `MAPS_API_KEY=<key Google Maps>` ke `local.properties` di root proyek, lalu build dan instal ulang APK. Gradle meneruskan nilai tersebut ke manifest lewat placeholder. `local.properties` diabaikan Git.

[Setup dan pembatasan API key Google Maps](https://developers.google.com/maps/documentation/android-sdk/get-api-key)

### Uji Tracking di perangkat

1. Jalankan APK debug pada HP Android atau emulator dengan Google Play services. Aktifkan lokasi perangkat. Buat profil motor bila diminta.
2. Pada permintaan pertama, pilih **Jangan izinkan**. Pastikan layar izin tampil. Ketuk **Buka Pengaturan**, izinkan lokasi **presisi** saat aplikasi digunakan, lalu kembali.
3. Periksa status **Mencari sinyal GPS...** dan tombol **Mulai Berkendara** yang redup. Setelah fix presisi, status berubah menjadi **GPS siap**, panah posisi tampil, dan tombol menjadi aktif. Di emulator, masukkan koordinat melalui **Extended controls → Location**.
4. Geser peta, pastikan tombol **Lokasi Saya** berubah menjadi outline. Ketuk untuk kembali ke posisi. Ulangi di tema Terang dan Gelap.
5. Saat berhenti, pegang HP mendatar dan putar perlahan. Peta mengikuti arah di mode Follow. Di mode Free, peta tetap pada sudut kamera pilihan dan panah berputar terhadap peta. Untuk memeriksa GPS bearing, gunakan rute emulator yang melaporkan bearing atau amati perubahan arah setelah bergerak setidaknya 5 km/jam. Lakukan interaksi dengan HP ketika sudah berhenti.

### Uji perekaman dan pemulihan

1. Buka Tracking setelah ada profil motor dan GPS siap. Ketuk **Mulai Berkendara**. Pada Android 13+, pilih izin notifikasi agar kontrol **Jeda** dan **Selesai** tampil di panel notifikasi.
2. Jalankan rute jalan kaki atau simulasi yang menyediakan kecepatan. Rekam sedikitnya lima menit, matikan layar selama bagian bergerak, lalu nyalakan lagi. Periksa polyline, durasi, dan jarak. Untuk simulasi, pastikan provider melaporkan kecepatan di atas 1 km/jam saat bergerak.
3. Berhenti dua menit dengan sesi aktif. Durasi tetap bertambah dan jarak semestinya tetap. Ketuk **Jeda**, lalu pastikan jarak dan durasi sama-sama tetap saat perangkat bergeser. Ketuk **Lanjut** untuk mulai merekam segmen berikutnya.
4. Untuk uji pemulihan, tunggu setidaknya satu checkpoint 10 detik, lalu paksa berhenti aplikasi melalui pengaturan Android. Buka kembali MotoPulse dan pilih **Lanjut** di dialog pemulihan. Periksa bahwa titik sebelum checkpoint kembali terlihat.
5. Ketuk **Selesai Berkendara**. Periksa Ringkasan Trip dan penambahan odometer di Garage. Buka **Riwayat Trip** dari Garage untuk memeriksa pengelompokan tanggal, detail peta, dan konfirmasi penghapusan trip.

## Acuan proyek

- [PRD](docs/PRD.md) untuk perilaku, kriteria penerimaan, dan keputusan teknis.
- [Sistem desain](docs/design/motopulse_design_system.md) dan [mockup HTML](docs/design/html) untuk tampilan.
- [Catatan asumsi](ASSUMPTIONS.md) untuk keputusan yang perlu dicatat pada fase berikutnya.
