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
