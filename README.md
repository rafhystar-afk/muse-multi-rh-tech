# Muse Multi RH Tech

Aplikasi Android alpha untuk membuka beberapa akun Muse dalam profil
WebView yang terpisah, dilengkapi Ruang Kerja dan Tugas yang memakai
proyek Supabase milik pengguna sendiri.

Versi: `2.0.0-alpha.19`  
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
- Pusat Persetujuan: agent meminta persetujuan Owner (tindakan,
  alasan, dampak); Owner menyetujui atau menolak dari bagian
  Persetujuan di bawah pesan Ruang Kerja. Keputusan tidak dapat
  diubah setelah dikirim.
- Pilihan untuk Bos: agent mengirim satu set pilihan (judul,
  deskripsi, plus-minus tiap opsi); Owner mengetuk satu opsi untuk
  memilih. Pilihan tersimpan di Supabase dan terlihat oleh agent;
  pilihan yang sudah diputuskan tidak dapat diubah kecuali set
  pilihan baru.
- Berbagi file Drive: Profil Owner punya kolom opsional Tautan
  Folder Drive. Bila terisi, tombol lampiran (+) di Ruang Kerja
  aktif: buka folder Drive, unggah berkas, tempel tautan berkas,
  lalu kirim sebagai kartu file (nama, ukuran, tombol Buka/Unduh).
  Agent juga bisa mengirim kartu file yang sama lewat
  `mm_agent_send_message` dengan parameter file opsional. Alur v1
  ini memakai aplikasi Drive untuk mengunggah, bukan upload
  langsung dari aplikasi.
- Paket agent otomatis: halaman Peserta Ruang Kerja (dari Profil
  Owner) punya toggle per agent — menyalakannya langsung membuat
  paket dari data Profil Owner. Salin paket dan tempel satu kali ke
  chat agent; aplikasi tidak bisa mengirim paket langsung ke akun
  Muse agent lain. Status Paket siap / Paket sudah ditempel /
  Terhubung, plus tombol Putar token. Paket tersimpan terenkripsi
  di perangkat.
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
5. Buka **Peserta Ruang Kerja** dari Profil Owner, nyalakan toggle
   agent, lalu salin paket setiap agent hanya kepada agent yang
   bersangkutan (tempel satu kali ke chat agent).

Panduan lengkap ada di [docs/penyiapan.md](docs/penyiapan.md) dan
catatan keamanan di [docs/keamanan.md](docs/keamanan.md).

## Build

Prasyarat: JDK 17 dan Android SDK platform 34.

```bash
./gradlew assembleDebug
```

APK debug hasil CI memakai keystore debug RH Tech yang tetap
(disimpan sebagai GitHub Actions secret, bukan di repo), sehingga
update antar-alpha sejak alpha.14 dapat dipasang menimpa tanpa
uninstall. Jangan uninstall sebelum mempertimbangkan bahwa
konfigurasi lokal dan token perangkat akan ikut terhapus.

## Status dan lisensi

Ini aplikasi tidak resmi dan tidak berafiliasi dengan Muse atau
Supabase. Pengguna bertanggung jawab atas akun, proyek Supabase, dan
data mereka sendiri.

Implementasi aplikasi dan backend SQL dalam repo ini adalah karya
orisinal RH Tech dan dilisensikan di bawah
[Apache License 2.0](LICENSE). Lihat juga [NOTICE](NOTICE).

Font antarmuka adalah Poppins (The Poppins Project Authors) yang
dibundel di `app/src/main/res/font/`, dilisensikan di bawah
SIL Open Font License 1.1 — lihat
[`app/src/main/assets/OFL-Poppins.txt`](app/src/main/assets/OFL-Poppins.txt).
