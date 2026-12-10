# Muse Multi RH Tech

Aplikasi Android alpha untuk membuka beberapa akun Muse dalam profil
WebView yang terpisah, dilengkapi Ruang Kerja dan Tugas yang memakai
proyek Supabase milik pengguna sendiri.

Versi: `2.0.0-alpha.13`  
Package: `id.rhtech.musemulti`

## Fitur

- Daftar akun lokal dengan nama, warna, dan inisial avatar.
- Profil WebView terpisah untuk setiap akun bila perangkat mendukung
  multi-profile WebView.
- Unduhan HTTPS dan `blob:` dari muse.ai ke folder Unduhan.
- Profil Owner untuk panggilan Owner, nama ruang, peserta, dan
  konfigurasi Supabase.
- Penyiapan backend SQL-only: salin SQL dari aplikasi, jalankan satu
  kali di SQL Editor proyek Supabase pengguna, lalu selesaikan
  penyiapan di aplikasi.
- Paket penyiapan agent yang tersimpan terenkripsi di perangkat.
- Ruang Kerja untuk pesan tim dan Tugas untuk pekerjaan beserta
  langkah-langkahnya.
- Tema terang Clean Light dan tema gelap Midnight Orbit dengan gaya
  Sticker Pop.

Satu proyek Supabase berarti satu Ruang Kerja. Aplikasi tidak membawa
URL Supabase, key, token, atau identitas tim bawaan.

## Penyiapan singkat

1. Tambahkan akun pada halaman **Akun** dan nyalakan **Ikut Ruang
   Kerja** untuk peserta.
2. Buka **Profil Owner** dari halaman Akun.
3. Isi panggilan Owner, nama ruang, Project URL Supabase, dan
   publishable/anon key proyek Anda.
4. Salin SQL penyiapan, jalankan di Supabase SQL Editor, lalu tekan
   **Selesaikan penyiapan**.
5. Salin paket setiap agent hanya kepada agent yang bersangkutan.

Panduan lengkap ada di [docs/penyiapan.md](docs/penyiapan.md) dan
catatan keamanan di [docs/keamanan.md](docs/keamanan.md).

## Build

Prasyarat: JDK 17 dan Android SDK platform 34.

```bash
./gradlew assembleDebug
```

APK debug hasil CI memakai sertifikat debug runner. Sertifikat itu
dapat berubah antar-build, sehingga Android dapat menolak update
dari APK alpha sebelumnya. Jangan uninstall sebelum mempertimbangkan
bahwa konfigurasi lokal dan token perangkat akan ikut terhapus.

## Status dan hak cipta

Ini aplikasi tidak resmi dan tidak berafiliasi dengan Muse atau
Supabase. Pengguna bertanggung jawab atas akun, proyek Supabase, dan
data mereka sendiri.

Implementasi aplikasi dan backend SQL dalam repo ini adalah karya
orisinal RH Tech. Tidak ada berkas LICENSE yang disertakan; hak cipta
tetap pada pemiliknya dan publikasi repo tidak memberikan izin
penggunaan ulang di luar yang diizinkan hukum.
