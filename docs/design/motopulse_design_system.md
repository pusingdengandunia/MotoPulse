---
name: "MotoPulse"
description: "Sistem desain instrumen kokpit motor gelap, tegas, dan fungsional untuk pengendara harian di Indonesia."
---

## Overview

MotoPulse mengusung estetika **dashboard instrumen sepeda motor modern**: gelap, tegas, informatif, dan bebas dekorasi. Antarmuka dirancang untuk keterbacaan instan di bawah sinar matahari maupun malam hari, serta pengoperasian mudah saat pengendara memakai sarung tangan.

- **Kepribadian:** Presisi mekanis, lugas, dan dapat diandalkan.
- **Target Pengguna:** Pengendara motor harian di Indonesia (contoh: komuter Surabaya dengan Honda Vario 125).
- **Aturan Ketat:** Dilarang menggunakan gradien dekoratif, bayangan berat, efek kaca buram (*backdrop-blur*), atau emoji.

## Colors

Palet warna menggunakan latar belakang arang gelap (`#0F1115`) untuk meredam silau, kartu permukaan (`#1A1D23`) untuk mengelompokkan telemetri, dan satu aksen oranye (`#FF6B1A`) khusus untuk aksi utama serta penanda aktif.

Warna status (`#2ECC71`, `#F5B301`, `#E5484D`) **hanya** digunakan untuk indikator kesehatan komponen mekanis—tidak pernah untuk dekorasi atau elemen navigasi umum.

```yaml
colors:
  background: "#0F1115"
  on-background: "#F0F0F6"
  surface: "#1A1D23"
  on-surface: "#F0F0F6"
  surface-elevated: "#22262E"
  on-surface-elevated: "#F0F0F6"
  surface-muted: "#14171C"
  on-surface-muted: "#AAABB0"
  on-surface-variant: "#9CA0AA"
  primary: "#FF6B1A"
  on-primary: "#0F1115"
  primary-tint: "#2A170F"
  on-primary-tint: "#FF8C58"
  outline: "#2A2E37"
  outline-strong: "#3B404C"
  status-healthy: "#2ECC71"
  on-status-healthy: "#0F1115"
  status-near: "#F5B301"
  on-status-near: "#0F1115"
  status-service: "#E5484D"
  on-status-service: "#181818"
```

## Typography

Sistem tipografi menggunakan satu keluarga huruf saja: **Barlow** (dari Google Fonts), dipilih karena proporsi geometrisnya yang rapat dan keterbacaan angka instrumen yang tajam. Hirarki teks dibatasi secara ketat pada tiga ukuran fungsional (`title`, `body`, `caption`) ditambah ukuran angka besar (`numeral` / `numeral-mobile`) dengan `tabular-nums` khusus untuk kecepatan, jarak tempuh, dan odometer.

Ikon menggunakan **Material Symbols Outlined** secara konsisten di seluruh layar. Dilarang menggunakan emoji.

```yaml
typography:
  numeral:
    fontFamily: "Barlow"
    fontSize: 48px
    fontWeight: 700
    lineHeight: 52px
    letterSpacing: -0.5px
  numeral-mobile:
    fontFamily: "Barlow"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.5px
  title:
    fontFamily: "Barlow"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: -0.2px
  body:
    fontFamily: "Barlow"
    fontSize: 15px
    fontWeight: 500
    lineHeight: 22px
    letterSpacing: 0px
  caption:
    fontFamily: "Barlow"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.4px
```

## Layout & Spacing

Tata letak mengikuti **Fluid Grid** mobile-first dengan skala jarak **8dp (`8px`)** yang ketat dan margin layar **16dp (`16px`)**. Seluruh tombol aksi utama memiliki tinggi minimal **56dp (`56px`)** agar mudah ditekan saat pengendara mengenakan sarung tangan.

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 16px
  lg: 24px
  xl: 32px
  touch-target: 56px
```

## Elevation & Depth

Hierarki visual dibangun melalui kontras permukaan datar (`#0F1115` ke `#1A1D23`) dan **garis pemisah tipis 1dp (`1px`)** menggunakan token `outline` (`#2A2E37`). Tidak menggunakan bayangan jatuh (*drop shadow*) berat maupun efek buram (*blur*).

## Shapes

Seluruh kartu, tombol, kolom input, dan kontainer menggunakan sudut membulat **12dp (`12px`)** secara konsisten di seluruh aplikasi.

```yaml
rounded:
  DEFAULT: 12px
  sm: 12px
  md: 12px
  lg: 12px
  full: 9999px
```

## Motion & Micro-interaction

Transisi bersifat cepat, mekanis, dan tanpa efek memantul. Perubahan status tombol dan tab terjadi dalam `120ms` agar terasa responsif seperti instrumen digital. Tidak ada animasi dekoratif yang berulang.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  panel-switch:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Seluruh teks antarmuka menggunakan **Bahasa Indonesia** yang ringkas, teknis, dan langsung pada inti informasi.

- **Nada:** Informatif, ringkas, dan praktis seperti buku panduan servis bengkel terpercaya.
- **Kapitalisasi:** *Sentence case* untuk pesan dan daftar; *Title Case* untuk judul tab dan nama komponen.
- **Angka & Satuan:** Gunakan pemisah ribuan titik untuk kilometer (`12.480 km`) dan format metrik standar Indonesia (`km/jam`, `km`, `Rp`).
- **Label Aksi:** Gunakan kata kerja spesifik seperti `Mulai Rekam Perjalanan`, `Catat Servis`, `Tanya Mekanik AI`.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **List** → `@components/list.html` — `list-single`, `list-two-line`, `list-leading-icon`, `list-trailing-action`, `list-interactive`, `list-interactive-2`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
