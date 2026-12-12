# Muse Multi RH Tech

Container multi-akun Android untuk muse.ai — satu aplikasi untuk HULK, LOKI,
THOR, dan tim Ruang Kerja. Setiap akun berjalan di profil WebView terisolasi
sendiri, dengan deck kartu geser di Beranda dan Monitor/Sesi.

> **v3.0.0-alpha.12 — Profil Owner diatur langsung di Pengaturan Ruang
> Kerja + mode kompatibel data lama dihapus.** Selain perubahan di bawah,
> tampilan dan fungsi setiap halaman tetap identik dengan v3.0.0-alpha.11
> (gerigi kecil di Ruang Kerja, navigasi 5 tab, daftar Unduhan, perbaikan
> "Sisa N%" Monitor, perbaikan pemeriksa update alpha.8, tema light-only,
> maskot, deck, Monitor, Sesi, Pengaturan peraja).
>
> **Profil Owner inline (perintah Bos 12 Des 2026):** tombol "Buka Profil
> Owner" DIHILANGKAN dan halaman Profil Owner terpisah DIPENSIUNKAN.
> Kartu "Profil Owner" di halaman "Pengaturan Ruang Kerja" kini formulir
> yang langsung bisa diedit di halaman itu: panggilan Owner, nama
> tampilan, ID anggota Owner, sakelar Aktifkan Ruang Kerja, nama ruang,
> Project URL Supabase, publishable/anon key (termasking), tombol
> "Simpan konfigurasi" + umpan balik tersimpan — satu draf, satu jalur
> simpan, validasi yang sama seperti sebelumnya. Langkah 3 penyiapan
> ("Selesaikan penyiapan": pendaftaran perangkat + paket agent) dan
> kartu "Paket agent" ikut pindah ke halaman ini, jadi SEGALA persiapan
> Ruang Kerja ada di satu halaman: Status + "Uji koneksi", Profil Owner,
> Peserta ("Buka Peserta Ruang Kerja" tetap), Berbagi File (Drive),
> Paket agent, Penyiapan backend 1-2-3. Tombol SetupNeeded di tab Ruang
> Kerja/Tugas kini "Buka Pengaturan Ruang Kerja".
>
> **Mode kompatibel data lama DIHAPUS (perintah Bos 12 Des 2026):**
> toggle, field URL backend relay, pembacaan tabel bridge_* lama, dan
> penulisan lewat relay PHP lama semuanya dihilangkan. Ruang Kerja dan
> Tugas SELALU memakai backend Supabase SQL-only (RPC mm_*). Nilai
> tersimpan lama diabaikan dengan aman (kuncinya dibersihkan saat
> konfigurasi berikutnya disimpan; data Ruang Kerja tidak dihapus).
> Pengguna yang dulu menyalakan mode kompatibel akan beralih ke
> SQL-only setelah update; data bridge lama tidak lagi dibaca aplikasi.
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
- **Versi saat ini:** v3.0.0-alpha.12 (versionCode 30012)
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
  dikonfigurasi, tombol "Buka Pengaturan Ruang Kerja" (gerigi kecil
  di header juga membuka halaman yang sama).
- **Tugas** — tugas + langkah (steps) dengan progres per item.
- **Pengaturan (gerigi header)** — kartu versi + "Cek Update" + "Releases",
  seksi "Ruang Kerja" (Pengaturan Ruang Kerja + Unduhan), toggle
  "Bunyi Geser Kartu"
  + "Pantau Pesan Latar Belakang", Memori WebView + "Bebaskan". (Peraja
  v1.3.3 tidak punya toggle tema gelap — alpha.7 mengikuti itu.)
- **Detail akun** — popup token/kuota ("Sisa Token": Weekly Token +
  Additional Token), ganti nama, pemilih avatar foto/ikon + tema gradien
  kartu, reset/hapus akun; lembar Tambah Akun; pemilih berkas WebView;
  notifikasi OS; high refresh rate.
- **Pengaturan Ruang Kerja / Peserta** — Profil Owner diatur langsung
  di halaman Pengaturan Ruang Kerja (formulir inline, tanpa halaman
  terpisah), setup SQL-only langkah 1-2-3, registrasi perangkat,
  paket agent; paket agent otomatis + "Putar token" di Peserta.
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

1. Buka **Pengaturan Ruang Kerja** (gerigi kecil di tab Ruang Kerja,
   atau Pengaturan → seksi "Ruang Kerja" → Pengaturan Ruang Kerja).
2. Pada kartu **Profil Owner**, isi Supabase URL + publishable key +
   nama Owner, lalu tekan **Simpan konfigurasi**.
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
