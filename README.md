# Muse Multi RH Tech

<p align="center"><img src="docs/logo.png" alt="Logo Muse Multi Cards" width="180"></p>

Container multi-akun Android untuk muse.ai — satu aplikasi untuk HULK, LOKI,
THOR, dan tim Ruang Kerja. Setiap akun berjalan di profil WebView terisolasi
sendiri, dengan deck kartu geser di Beranda dan Monitor/Sesi.

> **v4.0.0 — rilis stabil pertama: logo resmi Muse Multi Cards +
> halaman Pengaturan dirapikan.** Ikon launcher dan logo di dalam aplikasi
> (header Beranda, kartu update Pengaturan, ikon notifikasi) kini
> memakai desain pilihan Bos: tanda M Muse putih di kartu biru,
> kartu hijau/oranye di belakangnya, tulisan MULTI, dan lencana
> heksagon RH Tech minor di pojok. Ikon adaptive dikomposisi agar
> tulisan MULTI dan lencana RH tidak terpotong masker lingkaran.
> Halaman Pengaturan: label "Pengaturan Ruang Kerja" tampil penuh
> tanpa terpotong, tombol seimbang, teks Memori WebView rapi, dan
> kartu terakhir tidak tertutup homebar. Tanpa SQL rerun — backend
> tidak berubah.
>
> **v3.0.0-alpha.18 — audit Sesi, Monitor/RAM, dan Tugas.**
> Halaman Tugas kini membedakan backend yang memang kosong, filter
> kosong, dan gagal muat; menampilkan ringkasan status, progres
> langkah pada setiap kartu, waktu sync, serta tombol Muat ulang dan
> Buat tugas yang jelas. Dialog buat tugas tidak lagi kehilangan
> draf bila penyimpanan gagal, pilihan penanggung jawab stabil saat
> polling, dan hapus tugas/langkah meminta konfirmasi.
>
> **Sesi dan Monitor tidak lagi membeku:** cookie profil diperiksa
> berkala, latensi muse.ai di-probe ulang tiap 30 detik, durasi
> tab di RAM berjalan dari waktu tab benar-benar hangat, dan semua
> profil tampil dengan status cookie. Titik metrik RAM/heap/data
> profil dibuat jujur, aktivitas 7 hari disebut "kali dibuka", dan
> kartu kuota menampilkan waktu sync agar data lama tidak tampak
> live. Reset sesi membersihkan statistik/status lama. Tanpa SQL
> rerun — backend tidak berubah.
>
> **v3.0.0-alpha.17 — atur urutan kartu + lonceng keputusan.**
> Di grid "SEMUA KARTU" Beranda, tahan kartu untuk mengangkatnya,
> geser ke posisi baru (kartu lain bergeser menunjukkan slot
> tujuan), lalu lepas untuk menaruh. Urutan bebas diatur, deck di
> atas mengikuti urutan yang sama, dan urutan tersimpan sebagai
> urutan daftar akun sehingga bertahan sesudah aplikasi ditutup;
> akun baru menempel di akhir. Ketuk dan geser ke atas tetap
> seperti sebelumnya; seret keluar grid atau tombol kembali
> membatalkan.
>
> **Lonceng pengingat keputusan:** ikon lonceng di samping gerigi
> Ruang Kerja dengan lencana jumlah persetujuan + pilihan yang
> menunggu keputusan Owner (hilang bila nol). Ketuk lonceng
> membuka panel berisi semua yang menunggu, memakai kartu dan
> dialog keputusan yang sama dengan bilah tipis di atas composer.
>
> **v3.0.0-alpha.16 — izin mikrofon + notifikasi unduhan + gambar inline.**
> Bicara suara di akun muse.ai kini bisa memakai mikrofon:
> aplikasi menyertakan izin RECORD_AUDIO dan hanya memberikannya
> ke origin muse.ai saat halaman meminta audio (kamera tidak
> pernah diberikan). Izin runtime diminta sekali saat pertama
> bicara; penolakan permanen diarahkan ke Pengaturan aplikasi.
>
> **Notifikasi unduhan blob:** unduhan berkas dari muse.ai yang
> selesai menampilkan notifikasi "Unduhan selesai" (ketuk membuka
> berkasnya, atau daftar Unduhan dalam aplikasi bila berkas tidak
> bisa dibuka), dan yang gagal menampilkan "Unduhan gagal" —
> tidak lagi senyap. Kanal notifikasi "Unduhan"; izin notifikasi
> Android 13+ diminta saat aplikasi dibuka, dan unduhan tetap
> berjalan bila izin itu ditolak. Unduhan https biasa tetap memakai
> notifikasi sistem DownloadManager seperti sebelumnya.
>
> **Gambar langsung tampil di chat:** berkas foto/gambar
> (jpeg/png/webp/gif) dari Bos maupun agent tampil sebagai
> pratinjau inline di gelembung pesan Ruang Kerja — ketuk untuk
> tampilan penuh dengan zoom cubit, tombol Buka/Unduh tetap ada.
> Pratinjau dimuat lewat Drive API (alt=media) dengan token Google
> yang sama dengan unggahan, di-downsample dan di-cache; bila
> gagal, tampil kartu berkas biasa. Berkas non-gambar tetap kartu.
>
> Tampilan dan fungsi lain tetap seperti v3.0.0-alpha.15. Tanpa SQL
> rerun — backend tidak berubah.
>
> **v3.0.0-alpha.15 — panggilan @mention + unggah Drive langsung.**
> Mengetik "@" di composer Ruang Kerja membuka daftar saran anggota
> (avatar, nama, @id) yang menyaring sambil mengetik; ketuk saran
> menyisipkan "@id " dan fokus tetap di composer. @mention di
> gelembung pesan tetap disorot, tahan lama profil tetap menyisipkan
> mention.
>
> **Unggah berkas langsung, tanpa formulir:** formulir manual
> "Kirim berkas Drive" dihapus. Tombol lampiran membuka pemilih
> berkas sistem; berkas terpilih langsung terunggah ke folder Drive
> bersama yang dikonfigurasi di Pengaturan Ruang Kerja, lalu kartu
> berkas (nama, ukuran, Buka/Unduh) muncul otomatis di chat dan
> langsung bisa dibuka. Draf composer menjadi keterangan bila ada.
> Batas 200 MB per berkas; progres unggah tampil di atas composer;
> galat ditampilkan tenang dengan tombol coba lagi. Tombol "Buka
> folder Drive" pindah ke kartu Berbagi File di Pengaturan Ruang
> Kerja.
>
> **Izin Google Drive (sekali):** unggahan memakai Google Identity
> Services AuthorizationClient + Drive REST API dengan scope
> `https://www.googleapis.com/auth/drive` (scope penuh, karena
> `drive.file` tidak mencakup folder lama yang tidak dibuat
> aplikasi). Layar persetujuan Google akan meminta akses Drive.
> Penyiapan satu kali di Google Cloud Console: buat Android OAuth
> client (package `id.rhtech.musemulti`, SHA-1 sertifikat
> penandatangan), aktifkan Drive API, dan tambahkan akun sendiri
> sebagai test user bila layar persetujuan masih dalam pengujian.
> Tidak ada client secret di aplikasi.
>
> Tampilan dan fungsi lain tetap seperti v3.0.0-alpha.14. Tanpa SQL
> rerun — backend tidak berubah.
>
> **v3.0.0-alpha.14 — perbaikan kartu file palsu "null".** Sejak SQL
> penyiapan lengkap dijalankan, snapshot membawa kunci file_* bernilai
> JSON null untuk pesan teks; parser lama mengubahnya menjadi string
> "null" sehingga setiap pesan teks menampilkan kartu file palsu
> "null / 0 B / Buka-Unduh". Parser kini mengubah JSON null/kunci
> hilang/string kosong menjadi null di seluruh snapshot, persetujuan,
> pilihan, tugas, dan langkah, dan kartu file hanya tampil untuk
> tautan https nyata.
>
> **Salin SQL lengkap:** "Salin SQL penyiapan" menyalin seluruh
> 1.303 baris SQL dalam satu ClipData, memverifikasi clipboard
> memegang teks utuh, dan menampilkan umpan balik "SQL tersalin
> lengkap: 1.303 baris". Bila clipboard perangkat memotong, tombol
> "Simpan berkas SQL ke Unduhan" menyimpan berkas .sql lengkap yang
> sama ke folder Unduhan.
>
> **Tumpukan profil:** baris avatar besar di bawah header dihapus;
> sebagai gantinya lingkaran profil kecil bertumpuk di samping
> gerigi Pengaturan. Ketuk tumpukan membuka dropdown semua profil
> (nama, @id, titik hijau bila aktif 5 menit terakhir); ketuk agent
> membuka muse.ai-nya, tahan lama menyisipkan @mention, baris
> Owner tidak membuka apa-apa.
>
> **Kembali ke tab asal:** membuka profil agent dari Ruang Kerja
> lalu kembali — tombol kembali maupun back sistem/gesture —
> langsung mendarat di halaman Ruang Kerja dengan draft composer
> dan posisi scroll utuh. Membuka akun dari Beranda tetap kembali
> ke Beranda (asal diingat, bukan di-hardcode).
>
> Tampilan dan fungsi lain tetap seperti v3.0.0-alpha.13. Tanpa SQL
> rerun — backend tidak berubah.
>
> **v3.0.0-alpha.13 — Ruang Kerja minimalis + menu bawah "homebar"
> kaca buram.** Atas perintah Bos 12 Des 2026 mengikuti mockup yang
> disetujui + referensi homebar (warna dibalik dari referensi).
>
> **Ruang Kerja minimalis:** header ramping (judul + status kecil
> bertitik hijau "N peserta \u00b7 terhubung" + gerigi kecil), baris peserta
> berupa avatar lingkaran + nama kecil TANPA kotak/chip (ketuk membuka
> muse.ai agent itu, tahan lama @mention, avatar Bos tidak membuka
> apa-apa), pesan ringkas (avatar kecil, nama + jam sebaris, gelembung
> putih ramping berbingkai tipis; pesan Bos rata kanan gelembung navy
> dengan jam di bawah), kartu file Drive dan tarik pesan tetap bekerja,
> @mention di badan pesan disorot. Persetujuan/pilihan menjadi BILAH
> TIPIS di atas composer yang HANYA tampil bila ada yang menunggu
> keputusan ("1 persetujuan menunggu \u00b7 Lihat"); galat muat tidak pernah
> ditampilkan mentah di halaman — bilahnya disembunyikan diam-diam dan
> dicoba lagi pada polling berikutnya. Composer menjadi satu bilah
> membulat menyatu: lampiran di kiri dalam, kolom tulis, tombol kirim
> lingkaran navy di kanan dalam.
>
> **Menu bawah homebar (seluruh aplikasi):** pil mengambang kaca buram
> terang, hanya ikon tanpa label, lingkaran navy berisi di belakang
> ikon tab aktif (ikon putih), ikon nonaktif abu-navy. Blur latar asli
> memakai RenderEffect (BlurEffect) di Android 12+; di Android lama
> kaca translusen tanpa blur. Urutan dan tujuan tab sama: Beranda,
> Monitor, Ruang Kerja, Sesi, Tugas. Lencana pesan belum dibaca dan
> titik pembaruan tetap tampil di ikon.
>
> Selain itu tampilan dan fungsi setiap halaman tetap seperti
> v3.0.0-alpha.12. Tanpa SQL rerun — backend tidak berubah.
>
- **Paket:** `id.rhtech.musemulti`
- **Versi saat ini:** v4.0.0 (versionCode 40000)
- **Rilis:** [GitHub Releases](https://github.com/rafhystar-afk/muse-multi-rh-tech/releases)
- **Backend tim:** Supabase (SQL-only, tanpa Edge Function / VPS / relay harian)

## Fitur

- **Beranda** — header logo Muse Multi Cards + "Muse Multi" + status "Online • N ms",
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
  dari basis peraja sudah tidak dipakai sejak v4.0.0 (diganti logo
  Muse Multi Cards).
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
