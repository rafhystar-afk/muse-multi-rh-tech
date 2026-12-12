# Muse Multi RH Tech

Container multi-akun Android untuk muse.ai — satu aplikasi untuk HULK, LOKI,
THOR, dan tim Ruang Kerja. Setiap akun berjalan di profil WebView terisolasi
sendiri, dengan deck kartu geser di Beranda dan Monitor/Sesi.

> **v3.0.0-alpha.11 — gerigi kecil di Ruang Kerja + halaman Pengaturan
> Ruang Kerja.** Selain perubahan di bawah, tampilan dan fungsi setiap
> halaman tetap identik dengan v3.0.0-alpha.10 (navigasi 5 tab, Ruang Kerja
> & Tugas kembali, daftar Unduhan di dalam aplikasi, perbaikan "Sisa N%"
> Monitor, perbaikan pemeriksa update alpha.8, tema light-only, maskot,
> deck, Monitor, Sesi, Pengaturan peraja).
>
> **Pengaturan Ruang Kerja (perintah Bos 12 Des 2026):** tombol gerigi
> kecil (36dp) di kanan atas halaman Ruang Kerja — terlihat baik saat
> Ruang Kerja sudah terkonfigurasi maupun belum — membuka satu halaman
> "Pengaturan Ruang Kerja" tempat SEGALA persiapan Ruang Kerja dibuat:
> Status (Project URL, status penyiapan, perangkat, backend, terakhir
> tersinkron) + tombol "Uji koneksi"; ringkasan Profil Owner + tombol
> "Buka Profil Owner"; ringkasan Peserta + tombol "Buka Peserta Ruang
> Kerja"; field Tautan Folder Drive (bisa diubah di sini ATAU di Profil
> Owner — satu jalur simpan, satu validasi) + "Simpan tautan" dan "Uji
> folder"; panduan setup SQL (status + "Salin SQL penyiapan" + "Buka SQL
> Editor Supabase" memakai helper yang sama dengan Profil Owner;
> langkah 3 "Selesaikan penyiapan" tetap hanya di Profil Owner).
> Halaman ini juga dibuka dari seksi "Ruang Kerja" di halaman Pengaturan
> (gerigi header) — satu halaman, tiga titik masuk (gerigi Ruang Kerja,
> seksi Pengaturan, tombol "Buka Profil Owner" di SetupNeeded tetap
> langsung ke Profil Owner); Profil Owner/Peserta dibuka DI ATAS hub,
> tombol back kembali ke hub.
>
> **Navigasi (alpha.10, tetap):** pil filter "Baru" diganti tombol
> "Tambah" (lembar Tambah Akun yang sama); tombol "+" di header
> Beranda/Monitor/Sesi diganti ikon gerigi → halaman Pengaturan; menu
> bawah kini 5 tab sama rata TANPA tombol "+" tengah: **Beranda, Monitor,
> Ruang Kerja, Sesi, Tugas**. Label tab selalu satu baris (pelajaran dari
> bug "Sisa N%" alpha.9).
>
> **Halaman tim kembali (dari kode dorman alpha.6):** tab Ruang Kerja
> (chat tim, strip Persetujuan/Pilihan, kartu file Drive, ketuk avatar →
> muse.ai agent itu, @mention) dan tab Tugas (tugas + langkah dengan
> progres per item). Tanpa SQL rerun.
>
> **Unduhan:** unduhan blob dari muse.ai sudah aktif end-to-end sejak
> alpha.2 (hook + bridge + DownloadListener) dan kini TERCATAT — daftar
> "Unduhan" di Pengaturan menampilkan nama, ukuran, tanggal; ketuk untuk
> membuka. Batas tetap: hanya origin muse.ai, maks. 200 MB.

- **Paket:** `id.rhtech.musemulti`
- **Versi saat ini:** v3.0.0-alpha.11 (versionCode 30011)
- **Rilis:** [GitHub Releases](https://github.com/rafhystar-afk/muse-multi-rh-tech/releases)
- **Backend tim:** Supabase (SQL-only, tanpa Edge Function / VPS / relay harian)

## Fitur

- **Beranda** — header maskot trio + "Muse Multi" + status "Online • N ms",
  tombol refresh + gerigi → Pengaturan, pil filter Semua/Aktif + tombol
  "Tambah" (lembar Tambah Akun), deck kartu akun geser (bunyi geser +
  getaran), pita "Sisa N% • Weekly" + "Extra: …" persis peraja (termasuk
  sisa token bila probe menyediakannya), titik/kounter/chevron, grid mini
  akun, lencana pesan belum dibaca.
- **Monitor / Sesi** — latensi besar muse.ai, 3 kolom dot-matrix (RAM HP /
  heap / penyimpanan), grafik kapsul 7 hari, ubin Tab RAM / Pesan Baru /
  Kuota Sync, kartu per akun dengan Sync + "Sisa N%" satu baris,
  "Aktif di RAM • VM UNKNOWN", "Tab Aktif" / "Cookie Tersimpan", Bebaskan,
  Tutup/Reset per akun. Header memakai gerigi → Pengaturan (bukan "+").
- **Ruang Kerja** — chat tim (polling 5 detik), strip Persetujuan/Pilihan,
  kartu file Drive, ketuk avatar pengirim → muse.ai agent itu (tombol
  kembali "Kembali ke Ruang Kerja"), @mention tahan lama; bila belum
  dikonfigurasi, tombol "Buka Profil Owner".
- **Tugas** — tugas + langkah (steps) dengan progres per item.
- **Pengaturan (gerigi header)** — kartu versi + "Cek Update" + "Releases",
  seksi "Ruang Kerja" (Profil Owner + Unduhan), toggle "Bunyi Geser Kartu"
  + "Pantau Pesan Latar Belakang", Memori WebView + "Bebaskan". (Peraja
  v1.3.3 tidak punya toggle tema gelap — alpha.7 mengikuti itu.)
- **Detail akun** — popup token/kuota ("Sisa Token": Weekly Token +
  Additional Token), ganti nama, pemilih avatar foto/ikon + tema gradien
  kartu, reset/hapus akun; lembar Tambah Akun; pemilih berkas WebView;
  notifikasi OS; high refresh rate.
- **Profil Owner / Peserta** — setup SQL-only, registrasi perangkat, mode
  kompatibel; paket agent otomatis + "Putar token" (Profil Owner → Peserta).
- **Unduhan blob** — tautan unduhan `blob:` dari muse.ai ditulis ke folder
  Unduhan (maks. 200 MB, hanya origin muse.ai); unduhan biasa lewat
  DownloadManager seperti peraja. Semua unduhan tercatat di daftar
  "Unduhan" (Pengaturan → seksi Ruang Kerja → Unduhan): nama, ukuran,
  tanggal, ketuk untuk membuka.
- **Auto-update** — memeriksa GitHub Releases repo ini (termasuk prerelease
  alpha), unduh & pasang dari dalam aplikasi. Perbandingan versi memakai
  versi lengkap termasuk akhiran alpha; catatan rilis kosong/null tidak
  ditampilkan sebagai `"null"`.

## Penyiapan Ruang Kerja

1. Buka **Profil Owner** (Pengaturan → seksi "Ruang Kerja" → Profil Owner).
2. Isi Supabase URL + publishable key + nama Owner, simpan.
3. Salin SQL penyiapan (`app/src/main/assets/supabase_setup.sql`), jalankan di
   SQL Editor proyek Supabase, lalu tekan **Selesaikan penyiapan**.
4. Di **Peserta**, aktifkan agent — paketnya disalin dan ditempel sekali ke
   chat agent tersebut. (Aplikasi tidak bisa mendorong paket langsung ke akun
   Muse lain; penempelan satu kali oleh Bos tetap diperlukan.)

Tidak perlu menjalankan ulang SQL untuk update aplikasi biasa.

## Basis kode & lisensi — harap dibaca

- **Basis:** peraja/muse-multi v1.3.3 (MIT, Copyright (c) 2026 peraja) —
  teks MIT dipertahankan utuh di `LICENSE-MIT-PERAJA`. Gambar maskot trio
  (`app/src/main/res/drawable-nodpi/ic_muse_mascots.png`) dipakai dari basis
  peraja ini; bila gambar itu ternyata karya pihak ketiga, risikonya tetap ada.
- **Caveat upstream:** basis peraja adalah turunan dari
  gustitriprayoga/muse-multi yang **masih tanpa lisensi** (GitHub 404).
  MIT peraja hanya jelas berlaku untuk karya peraja sendiri. Klaim
  "tulis-ulang bersih" repo ini **berakhir** pada v3.0.0-alpha.6; v3.0.0-alpha.7
  melanjutkan basis peraja sebagai replika setia, dan risiko lisensi upstream
  tetap ada. Detail lengkap: `NOTICE`.
- **Tambahan RH Tech:** Apache License 2.0 — lihat `LICENSE`.

## Membangun

```bash
./gradlew assembleDebug
```

Build CI (GitHub Actions, `.github/workflows/build.yml`) memakai keystore
debug stabil dari secrets `DEBUG_KEYSTORE_*`. Rilis diterbitkan lewat
`.github/workflows/release.yml` setelah APK terverifikasi.
