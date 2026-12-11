# Muse Multi RH Tech

Container multi-akun Android untuk muse.ai — satu aplikasi untuk HULK, LOKI,
THOR, dan tim Ruang Kerja. Setiap akun berjalan di profil WebView terisolasi
sendiri, dengan deck kartu geser di Beranda, Monitor/Sesi, dan halaman tim
(Ruang Kerja + Tugas) yang terhubung ke Supabase.

- **Paket:** `id.rhtech.musemulti`
- **Versi saat ini:** v3.0.0-alpha.6 (versionCode 30006)
- **Rilis:** [GitHub Releases](https://github.com/rafhystar-afk/muse-multi-rh-tech/releases)
- **Backend:** Supabase (SQL-only, tanpa Edge Function / VPS / relay harian)

## Fitur

- **Beranda** — deck kartu akun geser (bunyi geser + getaran), pil filter
  Semua/Aktif/Baru, status "Online • N ms", grid mini akun.
- **Ruang Kerja** — chat tim (polling 5 detik), strip Persetujuan/Pilihan yang
  bisa dilipat di atas composer, kartu file Drive, ketuk avatar pengirim untuk
  membuka muse.ai agent itu, @mention dengan tahan lama.
- **Tugas** — tugas + langkah dengan progres per item.
- **Monitor / Sesi** — latensi muse.ai, grafik aktivitas 7 hari, RAM & sesi
  per akun, "Sisa N%" kuota, Bebaskan (tutup semua tab hangat).
- **Profil Owner** — setup SQL-only (salin SQL, jalankan di SQL Editor,
  selesaikan penyiapan), registrasi perangkat, mode kompatibel, tema
  Terang/Gelap, cek update otomatis.
- **Peserta** — paket agent otomatis (URL + kunci Supabase dari Profil Owner
  + token anggota), status Paket siap / Paket sudah ditempel / Terhubung,
  "Putar token".
- **Unduhan blob** — tautan unduhan `blob:` dari muse.ai ditulis ke folder
  Unduhan (maks. 200 MB, hanya origin muse.ai).
- **Auto-update** — memeriksa GitHub Releases repo ini (termasuk prerelease
  alpha), unduh & pasang dari dalam aplikasi.

## Penyiapan Ruang Kerja (satu kali, oleh Owner)

1. Buka **Profil Owner** (ikon gerigi di Beranda).
2. Isi Supabase URL + publishable key + nama Owner, simpan.
3. Salin SQL penyiapan (`app/src/main/assets/supabase_setup.sql`), jalankan di
   SQL Editor proyek Supabase, lalu tekan **Selesaikan penyiapan**.
4. Di **Peserta**, aktifkan agent — paketnya disalin dan ditempel sekali ke
   chat agent tersebut. (Aplikasi tidak bisa mendorong paket langsung ke akun
   Muse lain; penempelan satu kali oleh Bos tetap diperlukan.)

Tidak perlu menjalankan ulang SQL untuk update aplikasi biasa.

## Basis kode & lisensi — harap dibaca

- **Basis:** peraja/muse-multi (MIT, Copyright (c) 2026 peraja) — teks MIT
  dipertahankan utuh di `LICENSE-MIT-PERAJA`.
- **Caveat upstream:** basis peraja adalah turunan dari
  gustitriprayoga/muse-multi yang **masih tanpa lisensi** (GitHub 404).
  MIT peraja hanya jelas berlaku untuk karya peraja sendiri. Klaim
  "tulis-ulang bersih" repo ini **berakhir** pada v3.0.0-alpha.6; risiko
  lisensi upstream tetap ada. Detail lengkap: `NOTICE`.
- **Tambahan RH Tech:** Apache License 2.0 — lihat `LICENSE`.

## Membangun

```bash
./gradlew assembleDebug
```

Build CI (GitHub Actions, `.github/workflows/build.yml`) memakai keystore
debug stabil dari secrets `DEBUG_KEYSTORE_*`. Rilis diterbitkan lewat
`.github/workflows/release.yml` setelah APK terverifikasi.
