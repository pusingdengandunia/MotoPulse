# MotoPulse

MotoPulse adalah proyek Android untuk pelacakan perjalanan motor, pengingat servis, dan asisten mekanik AI. Aplikasi menggunakan Java, satu Activity dengan Navigation Component, XML Views, ViewBinding, Material Components, dan Room. Garage menyimpan profil motor dan riwayat servis di perangkat.

## Build debug

1. Buka direktori proyek di Android Studio. Gunakan JDK 17 atau lebih baru untuk Gradle dan pasang Android SDK Platform 37 melalui SDK Manager.
2. Sinkronkan Gradle, lalu jalankan konfigurasi `app` pada perangkat atau emulator Android 8.0 (API 26) atau lebih baru.
3. Untuk membuat APK debug dari terminal Windows, jalankan `.\gradlew.bat :app:assembleDebug`.

## Tema dan pratinjau

Buka **Garage → Pengaturan** untuk memilih **Otomatis**, **Terang**, atau **Gelap**. Otomatis mengikuti tema perangkat. Pada APK debug, halaman ini juga membuka **Pratinjau Komponen** dalam kedua tema.

## Konfigurasi integrasi

Build awal dapat dijalankan tanpa kredensial. Saat integrasi tersedia, aktifkan Maps SDK for Android dan billing di Google Cloud. Batasi key Maps untuk SDK tersebut serta package `com.motopulse.app` dan SHA-1 sertifikat aplikasi. Buat OAuth Client ID Android dan Web untuk Google Sign-In. Buat key Gemini di Google AI Studio.

Simpan key Maps dan Gemini di `local.properties`. Wiring pada fase integrasi akan meneruskan key Maps lewat manifest placeholder dan key Gemini lewat BuildConfig.

## Acuan proyek

- [PRD](docs/PRD.md) untuk perilaku, kriteria penerimaan, dan keputusan teknis.
- [Sistem desain](docs/design/motopulse_design_system.md) dan [mockup HTML](docs/design/html) untuk tampilan.
- [Catatan asumsi](ASSUMPTIONS.md) untuk keputusan yang perlu dicatat pada fase berikutnya.
