# MotoPulse — Acuan desain Android

Acuan visual ini merangkum [sistem desain](design/motopulse_design_system.md) dan 28 mockup HTML dalam 14 pasangan malam dan siang. Gunakan [PRD](PRD.md) untuk perilaku, lingkup, dan urutan fase. Terjemahkan ukuran, komponen, dan hubungan visual ke XML Views dengan Java. SVG peta, data contoh, tautan, dan JavaScript pada mockup berfungsi sebagai ilustrasi web.

## Token warna

Warna malam berasal dari konfigurasi Tailwind. Untuk permukaan dan teks siang, gunakan deklarasi CSS `day-*` yang benar-benar dipakai oleh elemen. Warna aksen isi dan isi status tetap berasal dari kelas Tailwind eksplisit yang dipakai kedua tema. Warna latar dan kartu siang mengikuti `day-ground` dan `day-card` pada mockup, sehingga kanvas berwarna `#F2F3F5` dan kartu berwarna `#FFFFFF`.

| Peran / token | Gelap | Terang | Acuan pada HTML |
| --- | --- | --- | --- |
| Latar · `colorBackground` | `#0F1115` | `#F2F3F5` | `background` / `day-ground` |
| Surface · `colorSurface` | `#1A1D23` | `#FFFFFF` | `surface` / `day-card` |
| Teks utama · `colorOnSurface` | `#F0F0F6` | `#14161A` | `on-surface`, `on-background` / `day-card`, `day-ground` |
| Teks sekunder · `colorOnSurfaceVariant` | `#9CA0AA` | `#4A4F5A` | `on-surface-variant` / `day-muted` |
| Aksen isi · `colorAccent` | `#FF6B1A` | `#FF6B1A` | `bg-primary`, juga isi `day-fab-follow` |
| Teks di atas aksen · `colorOnAccent` | `#0F1115` | `#0F1115` | `text-on-primary` pada tombol utama dan bubble pengguna |
| Aksen teks umum · `colorAccentText` | `#FF6B1A` | `#C84D00` | `text-primary` / `day-accent-text` di Tracking, Garage, Kesehatan, dan Mekanik AI |
| Good · `colorStatusGood` | `#2ECC71` | `#2ECC71` | `bg-status-healthy` pada progress |
| Warn · `colorStatusWarn` | `#F5B301` | `#F5B301` | `bg-status-near` pada progress dan banner |
| Critical · `colorStatusCritical` | `#E5484D` | `#E5484D` | `bg-status-service` pada progress dan badge kritis |
| Teks good | `#2ECC71` | `#157F42` | `text-status-healthy` / `day-status-healthy` |
| Teks warn | `#F5B301` | `#9A6B00` | `text-status-near` / `day-status-near` |
| Teks critical | `#E5484D` | `#C92A30` | `text-status-service` / `day-status-service` |
| Pemisah · `colorDivider` | `#2A2E37` | `#E2E5EA` | `outline` / `day-divider` |
| Garis tepi kartu · `colorOutline` | `#2A2E37` | `#D8DCE3` | `outline` / border `day-card` |
| Garis tepi kuat | `#3B404C` | `#B4BAC6` | `outline-strong` / `day-outline-strong` |
| Surface elevated | `#22262E` | `#EBEEF3` | `surface-elevated` / `day-elevated` |
| Latar jalur progress | `#14171C` | `#E5E8EE` | `surface-muted` / `day-track` |

Variasi yang memiliki peran khusus di mockup

- Teks di atas isi good dan warn memakai `#0F1115`. Teks di atas isi critical memakai `#181818` pada badge dan tombol stop prototipe. Ketiga nilai berlaku di kedua tema.
- Login siang memakai aksen teks `#B84400` dan garis pemisah formulir `#D8DCE3` melalui `day-divider-line`. Pengaturan siang mendefinisikan aksen teks `#A83E00`. Nilai ini khusus untuk layar masing-masing.
- Teks Keluar di Pengaturan memakai `#F25C61` pada malam melalui `danger-text-surface` dan `#C92A30` pada siang melalui `day-danger`.
- Pilihan Catat Servis yang aktif pada malam memakai tint `#2A170F`, teks `#FF8C58`, dan outline `#FF6B1A`. Pada siang pilihan aktif memakai isi aksen dan teks di atas aksen.
- Tombol Lokasi Saya mode Follow siang memiliki ikon putih `#FFFFFF`. Warna putih itu khusus untuk ikon crosshair dan tidak mengubah token teks tombol utama.

## Tipografi

Gunakan Barlow. Angka telemetri memakai lebar digit tetap (`tabular-nums`). Ukuran CSS dibawa secara nominal ke sp dan tetap mengikuti skala font Android. Ikon memakai Material Symbols Outlined.

| Peran | Ukuran HTML → Android | Tinggi baris | Bobot | Letter spacing pada HTML |
| --- | --- | --- | --- | --- |
| Judul · `title` | 20 px → 20 sp | 26 sp | 700 | −0,2 px |
| Isi · `body` | 15 px → 15 sp | 22 sp | 500 | 0 px |
| Keterangan · `caption` | 12 px → 12 sp | 16 sp | 600 | 0,4 px |
| Angka besar · `numeral` | 48 px → 48 sp | 52 sp | 700 | −0,5 px |
| Angka besar ringkas · `numeral-mobile` | 32 px → 32 sp | 36 sp | 700 | −0,5 px |

Tracking memakai varian angka utama 56 sp dan Ringkasan Trip 52 sp, sesuai override inline HTML dengan tinggi baris 1×. Label sekunder yang ditandai tebal pada mockup menggunakan bobot 700 dengan ukuran teks perannya. Format angka dan satuan mengikuti Bahasa Indonesia, misalnya 12.480 km, 18,4 km, dan km/jam.

## Ukuran, bentuk, dan gerak

| Token / ukuran | HTML → Android | Pemakaian |
| --- | --- | --- |
| Grid | 8 px → 8 dp | Kelipatan dasar tata letak |
| `xs` | 4 px → 4 dp | Setengah grid untuk jarak ikon dan label rapat |
| `sm` | 8 px → 8 dp | Gap antar kontrol, ikon dan label |
| `md` | 16 px → 16 dp | Margin layar, padding kartu dan baris |
| `lg` | 24 px → 24 dp | Jarak antarbagian, padding horizontal tombol utama |
| `xl` | 32 px → 32 dp | Jarak besar dan padding vertikal state kosong |
| Sudut standar | 12 px → 12 dp | Kartu, tombol, input, kontainer |
| Target aksi utama | 56 px → 56 dp minimum | Tombol utama, aksi berkendara dan target tab |
| Garis pemisah | 1 px → 1 dp | Pemisah, border kartu dan top bar |
| Bentuk penuh | `rounded-full` | Pil dan lingkaran, mengikuti ukuran komponennya |

Gunakan permukaan datar untuk hierarki. Hindari gradien dekoratif, bayangan berat, blur, dan emoji. Perubahan status referensi 120 ms dengan ease-out. Peralihan panel referensi 180 ms dengan kurva `cubic-bezier(0.2, 0, 0, 1)`.

## Komponen berulang

| Komponen | Ukuran dan susunan | Malam | Siang |
| --- | --- | --- | --- |
| Tombol utama | Tinggi minimum 56 dp, radius 12 dp, padding horizontal 24 dp, gap 8 dp jika ada ikon. Aksi Tracking memakai label judul 20 sp tebal. | Isi `#FF6B1A`, teks `#0F1115`. Saat Mencari GPS, isi surface, outline 1 dp dan teks sekunder. | Isi dan teks aktif sama. Saat Mencari GPS, isi putih, border `#D8DCE3` dan teks `#4A4F5A`. |
| Tombol sekunder | Varian outline pada tombol Google, minimum 56 dp, radius 12 dp, outline 1 dp, padding horizontal 24 dp dan label isi tebal. Aksi Selesai pada Ringkasan adalah varian teks transparan dengan ukuran yang sama. | Outline `#3B404C` pada surface dan teks utama. Varian teks memakai `#9CA0AA`. | Outline `#B4BAC6` pada surface putih dan teks utama. Varian teks memakai `#4A4F5A`. |
| Kartu komponen kesehatan | Empat baris dalam satu kartu radius 12 dp dengan border 1 dp. Padding baris 16 dp, gap 8 dp, persentase 20 sp, progress bulat 8 dp, sisa km dan label status 12 sp. | Kartu `#1A1D23`, pemisah `#2A2E37`, jalur `#14171C`, isi dan teks memakai warna status. | Kartu putih dengan outline `#D8DCE3`, pemisah `#E2E5EA`, jalur `#E5E8EE`. Isi tetap sama, teks memakai varian status terang. |
| Chip status GPS | Status berada pada baris ringkas di kartu telemetri berpadding 16 dp. Keterangan 12 sp. Saat mencari, titik diameter 8 dp dan label dipisahkan gap 4 dp. State Siap berupa label uppercase di sisi kanan. | Saat mencari, titik `#F5B301` dan teks `#9CA0AA`. Saat Siap, teks `#FF6B1A`. | Saat mencari, titik `#F5B301` dan teks `#4A4F5A`. Saat Siap, teks `#C84D00`. |
| Tombol Lokasi Saya | Lingkaran 52 × 52 dp dengan ikon crosshair 24 dp. Rata kanan di atas aksi berkendara. | Follow oranye dengan ikon `#0F1115`. Free memakai surface `#1A1D23` dengan ikon dan outline oranye 2 dp. Saat GPS dicari, surface, garis tepi 1 dp, tinta redup dan opasitas 60%. | Follow oranye dengan ikon putih. Free putih dengan ikon dan outline oranye 2 dp serta garis luar abu `#D8DCE3` 1 dp. Saat GPS dicari, putih dengan border 1 dp, tinta redup dan opasitas 60%. |
| Bubble chat | Pengguna rata kanan dengan lebar maksimum 85%, AI rata kiri maksimum 92%. Keduanya radius 12 dp, padding 16 dp, isi 15 sp dan label pengirim 12 sp. Bubble AI ber-border 1 dp. | Pengguna oranye dengan teks `#0F1115`. AI memakai surface, garis `#2A2E37`, teks utama dan label oranye. | Pengguna sama. AI memakai surface putih, garis `#D8DCE3`, teks utama dan label `#C84D00`. |
| Baris daftar | Di dalam kartu radius 12 dp. Padding 16 dp, jarak horizontal 16 dp, pemisah 1 dp antarbaris. Judul atau nilai 15 sp, metadata 12 sp, ikon atau thumbnail di awal jika ada. | Surface dengan border dan pemisah `#2A2E37`, teks utama dan sekunder. | Surface putih, outline `#D8DCE3`, pemisah `#E2E5EA`, teks utama dan sekunder terang. |
| Top bar dengan Kembali | Padding horizontal 16 dp dan vertikal 8 dp, gap 8 dp, target Kembali 56 × 56 dp minimum, ikon 24 dp, judul 20 sp, pemisah bawah 1 dp. Header tab berprofil memakai padding vertikal 16 dp. | Latar `#0F1115`, ikon dan judul `#F0F0F6`, pemisah `#2A2E37`. | Surface putih, ikon dan judul `#14161A`, pemisah `#E2E5EA`. |
| Bottom navigation | Empat kolom setara, target tiap tab minimum 56 dp, ikon 24 dp, keterangan 12 sp, gap 4 dp, padding vertikal 8 dp, garis atas 1 dp. Urutan Tracking, Kesehatan, Mekanik AI, Garage. | Surface `#1A1D23`, garis `#2A2E37`, ikon dan label aktif `#FF6B1A`, nonaktif `#9CA0AA`. | Surface putih, garis `#E2E5EA` pada Garage/Kesehatan/Mekanik AI dan border `#D8DCE3` pada varian Tracking yang memakai `day-card border-t`. Label aktif `#C84D00`, ikon aktif Tracking `#FF6B1A`, nonaktif `#4A4F5A`. |

## Inventaris layar dan state

| Layar atau state | Mockup | Elemen |
| --- | --- | --- |
| Login | [Malam](design/html/login_motopulse/code.html) · [Siang](design/html/login_siang_motopulse/code.html) | Logo, nama dan tagline, tombol Google, tautan tamu. Mockup juga memuat pemisah «atau», formulir email/kata sandi, tombol Masuk dan tautan Daftar. AC-5.2 menyembunyikan formulir, tombol Masuk, dan tautan Daftar di Android. Pemisah ikut hilang bila hanya tersisa satu metode masuk akun. |
| Tracking · Mencari GPS | [Malam](design/html/tracking_mencari_gps_motopulse/code.html) · [Siang](design/html/tracking_mencari_gps_siang_motopulse/code.html) | Peta tanpa marker posisi, panel status GPS, kendaraan, kecepatan nol, odometer, jarak, durasi, rata-rata, Lokasi Saya dan Mulai nonaktif, serta empat tab. |
| Tracking · Siap / Follow | [Malam](design/html/tracking_motopulse/code.html) · [Siang](design/html/tracking_siang_motopulse/code.html) | Peta layar penuh dengan marker, kartu telemetri dan status «Siap Rekam», kecepatan, odometer, jarak, durasi, rata-rata, Lokasi Saya, Mulai, serta empat tab. |
| Tracking · Peta digeser / Free | [Malam](design/html/tracking_peta_digeser_motopulse/code.html) · [Siang](design/html/tracking_peta_digeser_siang_motopulse/code.html) | Panel yang sama, contoh peta bergeser dari pusat posisi, tombol Lokasi Saya ber-outline, tombol Mulai dan empat tab. Mockup memperagakan pemusatan ulang. |
| Izin Lokasi Ditolak | [Malam](design/html/izin_lokasi_ditolak_motopulse/code.html) · [Siang](design/html/izin_lokasi_ditolak_siang_motopulse/code.html) | Ikon lokasi dicoret dalam lingkaran 72 dp, judul, penjelasan kebutuhan lokasi, dan aksi Buka Pengaturan. |
| Ringkasan Trip | [Malam](design/html/ringkasan_trip_motopulse/code.html) · [Siang](design/html/ringkasan_trip_siang_motopulse/code.html) | Pratinjau rute setinggi 280 dp dalam mockup, label dengan ikon bendera, jarak utama, grid 2 × 2 untuk durasi, rata-rata, maksimal dan odometer baru, kartu Analisis Kesehatan, serta aksi Lihat Kesehatan Komponen dan Selesai. |
| Kesehatan Komponen | [Malam](design/html/kesehatan_motopulse/code.html) · [Siang](design/html/kesehatan_siang_motopulse/code.html) | Header profil dan odometer, banner peringatan, Saran Mekanik AI, empat baris persentase dan sisa km, aksi Catat Servis Baru, serta empat tab. |
| Mekanik AI | [Malam](design/html/mekanik_ai_motopulse/code.html) · [Siang](design/html/mekanik_ai_siang_motopulse/code.html) | Header profil, chip konteks, dua jenis bubble, tiga chip saran, kolom masukan dan tombol Kirim di atas empat tab. |
| Garage | [Malam](design/html/garage_motopulse/code.html) · [Siang](design/html/garage_siang_motopulse/code.html) | Header dengan Riwayat Trip dan Pengaturan, kartu profil dan odometer, aksi edit, Catat Servis, daftar servis, tautan Privasi, bottom sheet pemilihan komponen, dan empat tab. |
| Riwayat Trip · Berisi | [Malam](design/html/riwayat_trip_motopulse/code.html) · [Siang](design/html/riwayat_trip_siang_motopulse/code.html) | Top bar kembali, daftar berkelompok per hari atau tanggal, thumbnail rute 48 dp, jarak, durasi, rata-rata, jam, serta tautan detail. |
| Riwayat Trip · Kosong | [Malam](design/html/riwayat_trip_kosong_motopulse/code.html) · [Siang](design/html/riwayat_trip_kosong_siang_motopulse/code.html) | Top bar kembali, ikon rute dalam lingkaran 72 dp, pesan kosong, serta aksi Mulai Berkendara. |
| Detail Trip | [Malam](design/html/detail_trip_motopulse/code.html) · [Siang](design/html/detail_trip_siang_motopulse/code.html) | Top bar kembali, peta rute setinggi 300 dp dalam mockup, grid 2 × 2 untuk metrik, waktu mulai/selesai, dan aksi Hapus Trip pada mockup. |
| Pengaturan | [Malam](design/html/pengaturan_motopulse/code.html) · [Siang](design/html/pengaturan_siang_motopulse/code.html) | Top bar kembali, pilihan tema, sakelar Mode Saku, contoh akun masuk dan akun tamu, Privasi dan Data, serta versi aplikasi. |
| Privasi dan Data | [Malam](design/html/privasi_dan_data_motopulse/code.html) · [Siang](design/html/privasi_dan_data_siang_motopulse/code.html) | Top bar kembali, bagian data lokal, data yang dikirim ke AI, izin, dan kartu penafian AI. |

## Selisih malam dan siang

| Pasangan | Selisih teramati |
| --- | --- |
| Login | Elemen setara. Tombol Google tetap outline, dengan border kuat versi siang dan warna tautan khusus Login. |
| Tracking · Mencari GPS | Header malam memakai ikon navigasi dan «Surabaya», sedangkan siang memakai ikon matahari dan «Mode Siang». Peta, panel dan kontrol nonaktif mengikuti palet. |
| Tracking · Siap / Follow | Ikon dan label header sama perbedaannya dengan state Mencari GPS. Ikon Lokasi Saya gelap pada malam dan putih pada siang. |
| Tracking · Peta digeser / Free | Header dan peta mengikuti perbedaan Tracking Siap. Tombol Free siang menambah garis luar abu di sekitar border oranye. |
| Izin Lokasi Ditolak | Elemen setara. Lingkaran ikon dan latar mengikuti palet. |
| Ringkasan Trip | Elemen setara. Peta, badge judul, kartu dan separator mengikuti palet. |
| Kesehatan Komponen | Elemen setara. Warna isi progress dan banner sama, sedangkan tinta status pada teks lebih gelap di siang. |
| Mekanik AI | Elemen setara. Bubble pengguna tetap oranye, sedangkan bubble AI, chip, dan input mengikuti surface tiap tema. |
| Garage | Elemen setara. Pilihan komponen aktif di sheet memakai tint dan border oranye pada malam, serta isi oranye solid pada siang. |
| Riwayat Trip · Berisi | Elemen setara. Latar kartu dan thumbnail mengikuti tema. Garis thumbnail siang memakai pemisah siang. |
| Riwayat Trip · Kosong | Elemen setara. Lingkaran ikon dan top bar mengikuti palet. |
| Detail Trip | Elemen setara. Peta dan kartu mengikuti tema. Hapus Trip memakai teks merah status pada malam dan merah `day-danger` pada siang. |
| Pengaturan | Malam menyorot Gelap, siang menyorot Terang. Knob Mode Saku gelap pada malam dan putih pada siang. Tinta aksi Keluar juga berbeda. |
| Privasi dan Data | Elemen setara. Top bar, pemisah, teks sekunder, dan kartu penafian mengikuti palet. |

Perbedaan label `Surabaya` dan `Mode Siang` pada Tracking adalah selisih isi mockup. PRD tidak mewajibkan label berubah menurut tema. Empat tab memiliki fungsi dan urutan yang sama di kedua tema.

## Cakupan desain terhadap PRD

Seluruh tujuan layar pada Bab 10 memiliki padanan HTML. Beberapa state dan kontrol yang diperlukan untuk memenuhi PRD masih perlu dirinci.

| Layar atau state | Cakupan mockup | Kebutuhan dari PRD |
| --- | --- | --- |
| Tracking · Berkendara | Mockup Siap dan Peta Digeser menyimulasikan state dengan badge «MEREKAM», contoh perubahan metrik dan aksi berhenti merah. | Tidak ada mockup tersendiri yang memperlihatkan seluruh state aktif dengan polyline langsung, kecepatan maksimum, serta aksi Jeda/Lanjut. |
| Tracking · Jeda | Belum ada varian visual. | Sediakan aksi Lanjut dan pertahankan jarak saat dijeda. |
| Tracking · Pocket Mode | Sakelar tersedia di Pengaturan. Belum ada varian overlay. | Overlay hitam penuh, layar diredupkan, sentuhan diblokir, tracking tetap berjalan. |
| Pemulihan trip | Belum ada mockup dialog. | Dialog «Lanjutkan trip yang belum selesai?» mengikuti AC-1.6. |
| Garage · Profil pertama dan koreksi | Yang tersedia adalah kartu profil terisi dan ikon Edit. | Form profil untuk nama/model, tipe, odometer awal, serta edit odometer. Kolom pelat dan kota yang terlihat pada contoh kartu tidak menambah field profil wajib. |
| Garage · Catat Servis | Sheet dan empat pilihan komponen tersedia. Prototipe memilih satu komponen dengan tanggal contoh di skrip. | AC-4.2 meminta pilihan beberapa komponen dan tanggal yang dapat dipilih. |
| Ringkasan Trip · Analisis | Mockup memperlihatkan loading dan contoh hasil bersama. | Fase 4 menampilkan placeholder statis. Fase 6 menampilkan loading, hasil, atau error sesuai state. Belum ada mockup khusus placeholder atau error. |
| Mekanik AI · Loading, kegagalan, dan penafian | Mockup menampilkan percakapan contoh. Penafian tersedia di Privasi dan Data. | Chat memerlukan penanganan error dan tombol Coba Lagi, serta penafian sesuai AC-3.7–3.8. Belum ada varian chat untuk keadaan tersebut. |

Mockup siap memakai «Siap Rekam». Label status setelah GPS fix mengikuti «GPS siap» pada AC-1.1. Contoh aksi Hapus Trip di Detail Trip tidak menambah lingkup MVP. Riwayat dibuka dari Garage sesuai PRD, dan tombol Kembali Android mengikuti tumpukan navigasi aktual. Pembagian yang disepakati menempatkan penolakan izin lokasi di Fase 3, permintaan izin notifikasi di Fase 4, halaman Privasi dan Data di Fase 8, dan verifikasi ulang ketiganya di Fase 9.
