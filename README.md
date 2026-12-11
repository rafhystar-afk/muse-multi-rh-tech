# Muse Multi RH Tech

Container multi-akun Android untuk muse.ai — satu aplikasi untuk HULK, LOKI,
THOR, dan tim Ruang Kerja. Setiap akun berjalan di profil WebView terisolasi
sendiri, dengan deck kartu geser di Beranda dan Monitor/Sesi.

> **v3.0.0-alpha.9 — rapikan kartu akun di Monitor ("Sisa N%" tidak lagi
> melipat vertikal).** Selain perbaikan di bawah, tampilan dan fungsi setiap
> halaman tetap identik dengan v3.0.0-alpha.7 (replika setia
> peraja/muse-multi v1.3.3) + perbaikan pemeriksa update alpha.8. Halaman
> tim (Ruang Kerja, Tugas, Profil Owner, Peserta) TIDAK ada di UI build ini —
> kodenya tetap ada di repo dalam keadaan dorman
> (`TeamScreens.kt`, `TeamStore.kt`, `WorkspaceApi.kt`, `Design.kt`,
> `app/src/main/assets/supabase_setup.sql`) dan akan dibangun kembali SATU
> PERSATU sesudah alpha.7 (rencana urutan: Ruang Kerja dulu, lalu Tugas).
> Sampai halaman tim kembali, pakai v3.0.0-alpha.6 di ponsel.
>
> **Yang diperbaiki di alpha.9:** baris kuota kartu akun di Monitor ditata
> ulang — teks reset dipersingkat menjadi "Reset: 18 Des" dan diberi sisa
> lebar dengan ellipsis, sementara "Sisa N%" dijamin satu baris (tidak
> pernah melipat per karakter). Ini penyimpangan yang disengaja dari peraja
> atas permintaan Bos: di peraja (dan di alpha.7/alpha.8) teks reset yang
> panjang menjepit "Sisa N%" hingga melipat vertikal di tepi kanan kartu.

- **Paket:** `id.rhtech.musemulti`
- **Versi saat ini:** v3.0.0-alpha.9 (versionCode 30009)
- **Rilis:** [GitHub Releases](https://github.com/rafhystar-afk/muse-multi-rh-tech/releases)
- **Backend tim (dorman di alpha.7):** Supabase (SQL-only, tanpa Edge Function / VPS / relay harian)

## Fitur

- **Beranda** — header maskot trio + "Muse Multi" + status "Online • N ms",
  pil filter Semua/Aktif/Baru, deck kartu akun geser (bunyi geser + getaran),
  pita "Sisa N% • Weekly" + "Extra: …" persis peraja (termasuk sisa token
  bila probe menyediakannya), titik/kounter/chevron, grid mini akun, lencana
  pesan belum dibaca.
- **Monitor / Sesi** — latensi besar muse.ai, 3 kolom dot-matrix (RAM HP /
  heap / penyimpanan), grafik kapsul 7 hari, ubin Tab RAM / Pesan Baru /
  Kuota Sync, kartu per akun dengan Sync + "Sisa N%" satu baris,
  "Aktif di RAM • VM UNKNOWN", "Tab Aktif" / "Cookie Tersimpan", Bebaskan,
  Tutup/Reset per akun.
- **Pengaturan (tab)** — kartu versi + "Cek Update" + "Releases", toggle
  "Bunyi Geser Kartu" + "Pantau Pesan Latar Belakang", Memori WebView +
  "Bebaskan". (Peraja v1.3.3 tidak punya toggle tema gelap — alpha.7
  mengikuti itu; mode gelap kembali saat halaman tim dibangun.)
- **Detail akun** — popup token/kuota ("Sisa Token": Weekly Token +
  Additional Token), ganti nama, pemilih avatar foto/ikon + tema gradien
  kartu, reset/hapus akun; lembar Tambah Akun; pemilih berkas WebView;
  notifikasi OS; high refresh rate.
- **Ruang Kerja / Tugas / Profil Owner / Peserta** — DORMAN di alpha.7
  (kode ada, tidak terekspos di UI/navigasi): chat tim (polling 5 detik),
  strip Persetujuan/Pilihan, kartu file Drive, ketuk avatar pengirim,
  @mention tahan lama; tugas + langkah; setup SQL-only, registrasi perangkat,
  mode kompatibel; paket agent otomatis + "Putar token". Dibangun kembali
  satu persatu sesudah alpha.7.
- **Unduhan blob** — tautan unduhan `blob:` dari muse.ai ditulis ke folder
  Unduhan (maks. 200 MB, hanya origin muse.ai); unduhan biasa lewat
  DownloadManager seperti peraja.
- **Auto-update** — memeriksa GitHub Releases repo ini (termasuk prerelease
  alpha), unduh & pasang dari dalam aplikasi. Perbandingan versi memakai
  versi lengkap termasuk akhiran alpha; catatan rilis kosong/null tidak
  ditampilkan sebagai `"null"`.

## Penyiapan Ruang Kerja (berlaku lagi saat halaman tim kembali)

> Di alpha.7 TIDAK ada UI Profil Owner/Peserta — bagian ini hanya berlaku
> setelah halaman tim dibangun kembali. Data Profil Owner/token yang sudah
> tersimpan di perangkat tetap tersimpan dan akan dipakai lagi saat itu.

1. Buka **Profil Owner** (saat halaman tim kembali — di alpha.7 belum ada).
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
