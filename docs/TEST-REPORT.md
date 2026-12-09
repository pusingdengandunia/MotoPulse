# Checklist uji manual Fase 4

Perangkat Realme C55 (RMX3710) · Versi Android 15 · Versi APK 0.1.0 · Tanggal 9 Desember 2026 · Penguji ____

Buat profil motor, catat odometer awal, dan tunggu **GPS siap**. Jalankan uji bergerak di tempat terbuka. Di Android Studio Logcat, pilih MotoPulse dan filter `tag:MotoPulse` dengan level **Debug**.

| Skenario | Hasil yang diharapkan | Hasil | Catatan |
| --- | --- | --- | --- |
| AC-6.1 · Ketuk Mulai pertama kali di Android 13+ | Dialog izin notifikasi muncul saat Mulai. | Lulus | |
| AC-6.1, AC-1.3 · Tolak izin notifikasi | Perekaman tetap mulai, aplikasi stabil, dan Jeda/Selesai tersedia di Tracking. Visibilitas di panel notifikasi mengikuti Android. | Lulus | |
| AC-1.2 · Mulai dengan GPS siap dan bergerak | Tombol menjadi Selesai, rute oranye bertambah, dan metrik kecepatan, jarak, durasi, rata-rata, serta maksimal diperbarui. | Lulus | |
| AC-1.3 · Izinkan notifikasi, mulai trip, lalu rekam minimal lima menit dengan layar mati selama bagian bergerak | Saat layar dinyalakan, rute dan durasi bertambah. Notifikasi perekaman memuat Jeda dan Selesai. | Lulus | Durasi layar mati: ____ menit |
| AC-1.4 · Berhenti dua menit selama trip aktif | Durasi aktif bertambah, jarak tetap. Jika fix buruk atau drift ditolak, Logcat mencatat `gps_drop` beserta alasannya. | Lulus | Jarak sebelum/sesudah berhenti: ____ / ____ m |
| AC-1.5 · Ketuk Jeda dari notifikasi, bergeser, lalu ketuk Lanjut | Jarak dan durasi tetap saat jeda. Setelah lanjut, pencatatan kembali berjalan tanpa menghitung perpindahan selama jeda. | Lulus | |
| AC-1.3 · Keluar dengan Home atau singkirkan kartu dari aplikasi terbaru, lalu buka lagi | Trip aktif tetap berjalan dengan foreground service. | Lulus | |
| AC-1.6 · Setelah log checkpoint, paksa berhenti saat trip aktif lalu buka kembali | Dialog pemulihan muncul. Saat dilanjutkan, checkpoint terakhir kembali dan waktu sejak paksa berhenti tidak dihitung. | Lulus | |
| AC-1.6 · Jeda, paksa berhenti, lalu pulihkan | Trip kembali dalam status dijeda hingga tombol Lanjut ditekan. | Lulus | |
| AC-1.7 · Selesaikan trip dan bandingkan odometer | Ringkasan menampilkan rute dan metrik. Odometer bertambah sekali sebesar jarak trip yang dibulatkan dua desimal. Kartu Analisis Kesehatan berupa placeholder. | Lulus | Odometer sebelum/sesudah: ____ / ____ km; jarak trip: ____ km |
| AC-1.11 · Buka Riwayat dari Garage sebelum dan sesudah ada trip | Kondisi kosong tampil sebelum ada trip. Sesudahnya, trip dikelompokkan per tanggal dengan thumbnail rute. | Lulus | |
| AC-1.11 · Buka detail dan uji Batal lalu Hapus | Detail menampilkan rute dan metrik. Batal mempertahankan trip. Konfirmasi menghapus trip dari riwayat dan odometer tetap. | Lulus | |

## Kesimpulan

Semua skenario Fase 4 lulus di Realme C55. Tidak ada bug terbuka.

## Regresi Pengaturan dan tema (Fase 5)

| Skenario | Hasil yang diharapkan | Hasil | Catatan |
| --- | --- | --- | --- |
| Dari Garage, buka Pengaturan lalu hidupkan dan matikan Mode Saku. | Pengaturan terbuka tanpa crash. Sakelar berubah menjadi oranye saat aktif dan pilihan bertahan setelah layar dibuka ulang. | | |
| Di Pengaturan, ubah tema tiga kali dengan urutan Gelap → Terang → Otomatis. | Setelah setiap perubahan, Pengaturan tetap terlihat dan responsif. Tema berlaku tanpa menutup aplikasi. Mode Otomatis mengikuti kondisi cahaya sesuai jeda sensor. | | |
| Mulai trip dengan GPS siap, buka Garage → Pengaturan dan ubah tema. Kembali ke Tracking dan selesaikan trip yang sama. | Pengaturan tetap responsif. Rute, durasi, dan jarak berlanjut pada trip yang sama. Layanan dan notifikasi tracking tetap berjalan selama perubahan tema jika izin notifikasi diberikan. Tidak ada dialog pemulihan atau trip duplikat. | | |
