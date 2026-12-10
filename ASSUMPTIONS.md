# Asumsi MotoPulse

## Fase 2 — Garage

- Room baru memuat tabel profil dan catatan servis karena fondasi Room belum tersedia saat fase dimulai. Navigasi dan token yang diperlukan Garage ditambahkan dari DESIGN.md. Pada akhir Fase 2, Pengaturan dan Riwayat Trip masih berupa rute judul dan tema Garage mengikuti sistem Android.
- Odometer awal menjadi acuan tetap untuk komponen yang belum punya catatan servis. Edit profil mengoreksi odometer saat ini. Jika koreksi berada di bawah acuan suatu komponen, jarak sejak servis ditampilkan sebagai nol.
- Odometer menerima angka nonnegatif dengan maksimal dua angka desimal. Form menerima koma atau titik desimal tanpa pemisah ribuan.
- Tanggal servis menggunakan kalender lokal. Catatan baru boleh bertanggal hari ini atau lampau, selama tanggalnya setidaknya sama dengan catatan terbaru setiap komponen yang dipilih. Pada tanggal yang sama, catatan yang dimasukkan belakangan menjadi acuan. Seluruh pilihan disimpan sekaligus pada odometer saat konfirmasi.
- Tampilan profil menggunakan field di PRD. Pelat dan kota dari data contoh mockup tidak menjadi field.
- Barlow diminta dari penyedia font Google Play services. Android menggunakan font sistem bila penyedia atau font tidak tersedia.

## Audit penutupan Fase 1

- Pengaturan Tema memakai Otomatis sebagai default dan mengikuti tema sistem. Pilihan Terang dan Gelap disimpan lokal. Tema pratinjau menggunakan konteks terpisah sehingga dapat ditampilkan bersamaan tanpa mengubah preferensi.
- Unit waktu trip, titik dan pembaruan kesehatan adalah epoch milidetik. Durasi trip memakai detik, jarak trip dan sisa servis memakai km, akurasi memakai meter, dan kecepatan titik memakai m/s sesuai unit lokasi Android. Waktu selesai trip boleh kosong agar sesi aktif dapat direpresentasikan.
- Basis data versi 1 yang dipakai Garage dipertahankan melalui migrasi aditif ke versi 2. Catatan servis tetap memakai tanggal kalender dalam epoch day.
- Konstanta target sampling GPS memakai rentang 1–2 detik dari PRD. Nama model Flash stabil dipatok ke `gemini-3.8-flash` saat audit. Integrasi GPS, sensor dan Gemini tetap dijadwalkan pada fase masing-masing.
- Perbedaan Garage yang disengaja mencakup pilihan multi-komponen dan tanggal servis, profil berdasarkan field PRD, serta penempatan tautan Privasi pada fase yang disepakati. Ringkasan motor di header dapat dipotong pada layar sempit agar kedua tombol navigasi tetap dapat digunakan.

## Fase 3 — Peta dan GPS

- Tracking meminta izin presisi setelah profil motor tersedia. Lokasi perkiraan masuk ke layar penjelasan izin. Setelah penolakan, pengguna memberikan izin lewat pengaturan aplikasi.
- Fix pratinjau menerima akurasi sampai 25 m dan kedaluwarsa setelah 10 detik. Angka perjalanan tetap nol pada state Siap. Tombol Mulai menunjukkan kesiapan GPS, dan aksi perekaman dijadwalkan untuk Fase 4.
- Compass memakai orientasi bidang layar dan menambahkan deklinasi magnetik berdasarkan fix untuk menyesuaikan utara peta. Jika sumber heading yang diperlukan tidak tersedia, arah terakhir dipertahankan. Bila kecepatan belum tersedia, heading mengambil jalur kecepatan rendah.
- Kamera mengikuti posisi dan heading pada mode Follow. Pada mode Free, kamera mengikuti gestur pengguna dan panah tetap diperbarui. Posisi dan heading hanya disimpan dalam memori layar.
- JSON warna peta gelap memakai palet desain dan warna air dari mockup gelap. Judul panel menampilkan nama motor aktual dari Garage.

## Fase 4 — Tracker

- Durasi aktif memakai jam monotonic, termasuk waktu berhenti selama trip tetap aktif. Jeda dan jeda akibat proses mati tidak dihitung. Pemulihan mengembalikan checkpoint terakhir dan mempertahankan status Jeda bila checkpoint terakhir dijeda.
- Mode aktif memulai foreground service saat layar Tracking terlihat. Android 13+ tetap bisa merekam jika izin notifikasi ditolak, dengan akses ke kontrol dari layar Tracking dan visibilitas notifikasi mengikuti Android.
- Jarak dihitung antara titik bergerak yang diterima dalam segmen yang sama. Saat provider belum memiliki kecepatan, estimasi memakai dua sampel presisi berurutan. Kecepatan nol yang dilaporkan provider tetap diperlakukan sebagai berhenti.
- Room bermigrasi dari versi 2 ke 3 untuk menyimpan nomor segmen, sehingga polyline tidak menghubungkan titik sebelum dan setelah jeda atau pemulihan. Titik asli disimpan, dan rendering mengambil maksimal 2.000 titik.
- Penghapusan detail menghapus trip dan titik rute terkait. Odometer kendaraan tetap merepresentasikan jarak yang telah ditempuh. Kartu Analisis Kesehatan pada Ringkasan Trip memakai placeholder statis.

## Fase 6 — Gemini

- Endpoint daftar model Gemini mengonfirmasi `gemini-3.8-flash` sebagai Flash teks stabil dengan versi bernomor tertinggi yang tersedia untuk key proyek pada 9 Desember 2026. Nama eksplisit dipertahankan di Constants agar hasil dapat diuji ulang.
- Perkiraan lokal membulatkan persentase ke integer terdekat dan membatasi sisa jarak ke minimum nol. Saran kondisi ban tetap tampil saat fallback.
- Hasil analisis per trip disimpan lokal agar Ringkasan Trip bertahan setelah rotasi atau proses ditutup. Pencatatan servis mereset estimasi dan batas notifikasi komponen yang dipilih. Notifikasi yang diblokir Android tidak ditandai sudah terkirim.
- Gemini 3.8 Flash memakai tingkat penalaran `low` untuk mengurangi latensi dalam batas 10 detik per panggilan.

## Fase 7 — Chatbot

- Riwayat berada di ViewModel Activity selama sesi, termasuk saat berpindah tab atau rotasi. Permintaan mengirim paling banyak 10 pesan terakhir termasuk pertanyaan terbaru. Awal riwayat yang terpotong dimulai dari pesan pengguna.
- Chat terkunci selama trip dimulai, aktif, dijeda, atau belum dipulihkan. Tanpa profil atau trip selesai, konteks menyebut data yang belum tersedia.
- Chat memakai keluaran teks biasa. Instruksi membatasi topik ke sepeda motor dan meminta rujukan ke bengkel resmi untuk masalah berisiko. Aplikasi menambahkan rujukan untuk istilah terkait yang dikenali. Chat memakai REST, model, dan batas 10 detik dari klien Fase 6.

## Fase 5 — Sensor UX

- Mode Saku aktif secara default dan hanya berjalan di Activity yang sedang tampil ketika status trip aktif. Jeda trip, menonaktifkan sakelar, atau meninggalkan Activity segera memulihkan tampilan sebelumnya.
- Tema Otomatis mengikuti sistem saat proses baru dimulai sampai ada pembacaan stabil. Keputusan sensor terakhir bertahan di memori selama proses hidup, termasuk ketika tema membuat Activity dan peta dibuat ulang.
- Selama proximity tertutup pada trip aktif, sensor cahaya dihentikan sejak penundaan Mode Saku dimulai agar penutupan saku tidak memicu tema. Hitungan cahaya dimulai lagi setelah sensor terbuka.
- Perangkat tanpa sensor cahaya memakai tema sistem untuk pilihan Otomatis. Perangkat tanpa sensor proximity melewati Mode Saku. Posisi dan peredupan layar tetap bergantung pada respons perangkat.

## Ikon launcher

- Nilai hex langsung diizinkan khusus pada resource ikon launcher karena ikon ini berdiri sendiri dari tema aplikasi. Larangan hex langsung di layout dan kode layar tetap berlaku.

## Sesi tamu dan privasi

- Login Google ditunda sebagai pengembangan lanjutan. Mode tamu adalah satu-satunya mode. Pilihan disimpan di perangkat dan profil motor yang sudah ada tetap digunakan.
