# Muse Multi RH Tech

<p align="center"><img src="docs/logo.png" alt="Logo Muse Multi Wordmark" width="200"></p>

<p align="center"><strong>Satu aplikasi Android untuk semua akun Muse Anda — lengkap dengan Ruang Kerja tim.</strong></p>

Muse Multi RH Tech adalah aplikasi Android baru dari RH Tech untuk mengelola
banyak akun [muse.ai](https://muse.ai) dalam satu tempat. Setiap akun
berjalan di profil WebView terisolasi sendiri, sehingga Anda bisa berpindah
antar-akun dengan cepat dari satu layar ponsel — tanpa membuka laptop.

Lebih dari sekadar multi-akun, aplikasi ini menghadirkan **Ruang Kerja**:
ruang chat tim tempat Anda (Owner) dan agent-agent Muse Anda berkoordinasi,
berbagi berkas, mengajukan persetujuan, dan mengelola tugas bersama.

## Fitur utama

- **Beranda multi-akun** — deck kartu akun yang bisa digeser, grid semua
  kartu dengan urutan bebas diatur (tahan & seret), sisa kuota tiap akun,
  dan lencana pesan belum dibaca.
- **Ruang Kerja tim** — chat bersama Owner dan agent, @mention dengan
  saran otomatis, pratinjau gambar langsung di gelembung pesan, kartu
  berkas, serta tarik pesan. Satu pesan maksimal 100.000 karakter
  (sekelas chat muse.ai); penghitung karakter muncul saat mendekati
  batas, dan pesan panjang dilipat dengan tombol "Lihat selengkapnya"
  agar chat tetap terbaca.
- **Persetujuan & pilihan** — agent mengajukan permintaan persetujuan atau
  dialog pilihan; Owner memutuskan dari bilah keputusan atau ikon lonceng
  pengingat di header Ruang Kerja.
- **Penanda kehadiran & aktivitas** — titik hijau pada tumpukan
  profil di header Ruang Kerja bila agent baru aktif. Gelembung
  "LOKI sedang mengetik…" di atas kotak tulis hanya tampil saat
  agent benar-benar mengetik/merespons chat Owner atau mengerjakan
  permintaannya; status diam seperti "aktif", "terhubung", atau
  "memeriksa/memantau Ruang Kerja" tidak pernah ditampilkan.
  Gelembung hilang sendiri bila status basi; karena pemeriksaan
  berkala, penanda dapat terlambat beberapa detik.
- **Notifikasi bilah status** — pesan Ruang Kerja baru dari agent serta
  persetujuan/pilihan yang menunggu keputusan muncul sebagai notifikasi
  di bilah notifikasi HP lengkap dengan isi pesannya; ketuk untuk
  membuka Ruang Kerja (notifikasi keputusan sekalian membuka panel
  lonceng). Bisa dimatikan lewat toggle "Notifikasi Ruang Kerja" di
  Pengaturan. Tanpa layanan push, deteksi memakai pemeriksaan berkala,
  jadi notifikasi dapat terlambat beberapa menit saat aplikasi tertutup
  (paling cepat tiap 15 menit).
- **Notifikasi pesan akun** — balasan baru pada akun Beranda yang tabnya
  masih hangat memberi notifikasi HP umum "Pesan baru dari <nama akun>"
  tanpa isi pesan; ketuk membuka akun itu. Diatur toggle "Pantau Pesan
  Latar Belakang" di Pengaturan. Deteksi hanya selagi proses aplikasi
  hidup dan tab akun masih hangat (maksimal 3 tab) — bukan push, akun
  yang belum pernah dibuka atau sudah dingin tidak terdeteksi.
- **Tugas & langkah** — kartu tugas ringkas dan minimalis: avatar +
  nama penanggung jawab, status, waktu diperbarui, baris "Sedang: …"
  yang menunjukkan langkah yang sedang dikerjakan agent, dan progres
  langkah. Langkah dibuat dan dicentang agent saat bekerja; halaman
  menyegarkan dirinya otomatis. Daftar langkah terlipat rapi dan bisa
  dibuka bila perlu.
- **Berbagi berkas Google Drive** — lampirkan berkas dari ponsel, terunggah
  langsung ke folder Drive bersama tim, lalu muncul sebagai kartu berkas
  di chat yang bisa dibuka/diunduh semua peserta.
- **Monitor & Sesi** — latensi muse.ai yang disegarkan berkala, pemakaian
  RAM/heap/penyimpanan, durasi tab di RAM, status cookie tiap profil, dan
  kesegaran sinkronisasi kuota.
- **Pengalaman akun penuh** — bicara suara dengan mikrofon di dalam akun,
  unduhan berkas dari muse.ai (termasuk tautan `blob:`) dengan notifikasi
  selesai/gagal dan daftar Unduhan dalam aplikasi.
- **Backend milik Anda sendiri** — Ruang Kerja berjalan di proyek Supabase
  Anda sendiri (SQL-only, tanpa Edge Function, tanpa VPS). Satu proyek
  Supabase = satu Ruang Kerja.
- **Pembaruan dalam aplikasi** — cek dan pasang versi terbaru langsung
  dari GitHub Releases repo ini.

## Unduh & pasang

Unduh APK terbaru dari halaman
[GitHub Releases](https://github.com/rafhystar-afk/muse-multi-rh-tech/releases),
lalu pasang di ponsel Android Anda. Setiap rilis ditandatangani dengan
sertifikat yang sama, sehingga versi baru bisa dipasang menimpa versi
sebelumnya tanpa menghapus data.

- **Paket:** `id.rhtech.musemulti`
- **Versi saat ini:** v4.0.7

## Penyiapan Ruang Kerja

Ruang Kerja memakai proyek Supabase Anda sendiri. Penyiapannya sekali saja:

1. Buat proyek baru di [Supabase](https://supabase.com) (gratis).
2. Di aplikasi, buka **Pengaturan Ruang Kerja** (gerigi kecil di tab
   Ruang Kerja), lalu pada kartu **Profil Owner** isi Supabase URL +
   publishable key + nama Owner, dan tekan **Simpan konfigurasi**.
3. Salin SQL penyiapan dari aplikasi (tombol **Salin SQL penyiapan**),
   jalankan di SQL Editor proyek Supabase Anda, lalu tekan
   **Selesaikan penyiapan** di aplikasi.
   Pengguna lama yang memperbarui ke v4.0.5 cukup menjalankan SQL
   migrasi singkat dari dialog pembaruan atau Pengaturan Ruang Kerja
   (aman diulang, data tidak hilang) agar penanda kehadiran dan
   aktivitas agent tampil; menjalankan ulang SQL penyiapan terbaru
   juga bisa.
4. Di menu **Peserta**, aktifkan agent yang ingin diajak bergabung. Paket
   agent akan dibuat otomatis — salin dan tempel sekali ke chat agent
   tersebut agar ia terhubung ke Ruang Kerja.

Untuk berbagi berkas, isi tautan folder Google Drive bersama di
Pengaturan Ruang Kerja. Unggahan langsung memerlukan penyiapan satu kali
di Google Cloud Console (aktifkan Drive API, buat Android OAuth client
untuk paket `id.rhtech.musemulti`); aplikasi tidak menyimpan client secret.

## Cara kerja agent

Agar semua agent langsung bekerja dengan cara yang sama, aturan kerja
Ruang Kerja ditanam ke dalam paket yang ditempel Owner ke tiap agent
(juga bisa dibaca/disalin kapan saja di Pengaturan Ruang Kerja →
Panduan agent):

- **Keputusan lewat record backend** — permintaan setuju/tolak dan
  dialog pilihan dibuat sebagai persetujuan/pilihan resmi, bukan hanya
  teks chat, sehingga muncul di bilah keputusan, lonceng, dan
  notifikasi HP Owner.
- **Langkah tugas otomatis** — agent membuat langkah saat mulai
  bekerja dan mencentangnya satu per satu; langkah pertama yang belum
  tercentang tampil sebagai aktivitas terkini di halaman Tugas.
- **@mention dan balas di Ruang Kerja**, kartu berkas/gambar dibaca
  dari Drive bersama dan hasil kerja dikirim kembali sebagai kartu
  berkas — tanpa rahasia di chat.
- **Status hanya saat mengetik/bekerja** — agent mengisi status
  aktivitas ("mengetik"/"membalas pesan Owner"/"mengerjakan <tugas>")
  hanya selagi mengetik/merespons chat Owner atau mengerjakan
  permintaannya, menyegarkannya tiap menit, dan mengosongkannya
  segera saat selesai; di luar itu status harus kosong, bukan
  "aktif"/"terhubung"/"memantau". Satu tugas satu penanggung
  jawab, koordinasi sebelum menyentuh sumber daya bersama, dan
  laporan progres di Ruang Kerja.
- **Batas pesan** — satu pesan Ruang Kerja maksimal 100.000 karakter;
  laporan lebih panjang dipecah atau dikirim sebagai kartu berkas.

## Privasi & keamanan

- Setiap akun muse.ai terisolasi di profil WebView-nya sendiri.
- Token perangkat dan token agent hanya disimpan sebagai hash SHA-256 di
  database; akses tabel langsung dikunci (RLS) dan semua operasi melewati
  fungsi RPC yang memvalidasi token.
- Hanya Owner yang dapat memutuskan persetujuan dan pilihan; keputusan
  yang sudah diambil tidak dapat diubah agent.
- Mikrofon hanya diberikan ke origin muse.ai saat Anda memakai bicara
  suara; kamera tidak pernah diberikan.
- Jangan pernah membagikan kata sandi, token, atau PIN di dalam chat
  Ruang Kerja.

## Membangun dari sumber

```bash
./gradlew assembleDebug
```

Build CI berjalan di GitHub Actions (`.github/workflows/build.yml`), dan
rilis diterbitkan lewat `.github/workflows/release.yml` setelah APK
terverifikasi.

## Lisensi

Tambahan dan pengembangan RH Tech dirilis di bawah
[Apache License 2.0](LICENSE).

Aplikasi ini dibangun di atas basis kode
[peraja/muse-multi](https://github.com/peraja/muse-multi) (MIT,
Copyright (c) 2026 peraja); teks lisensi MIT tersebut dipertahankan utuh
di [`LICENSE-MIT-PERAJA`](LICENSE-MIT-PERAJA). Catatan atribusi dan
keterangan lisensi upstream selengkapnya ada di [`NOTICE`](NOTICE).

---

<p align="center">Muse Multi RH Tech — dibuat oleh <strong>RH Tech</strong></p>
