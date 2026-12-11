# Penyiapan pengguna baru

## 1. Siapkan akun

Tambahkan akun pada halaman **Akun**. Buka setiap akun untuk masuk ke
muse.ai di profil WebView akun tersebut. Nyalakan **Ikut Ruang
Kerja** hanya untuk akun yang menjadi peserta.

Memilih akun di aplikasi belum menghubungkan agent. Agent baru
terhubung setelah menerima paket penyiapannya dan melakukan aktivitas
pertama.

## 2. Buat proyek Supabase

Buat proyek Supabase milik Anda sendiri. Dari pengaturan proyek,
ambil Project URL dan publishable/anon key. Jangan memakai
service-role key di aplikasi.

## 3. Isi Profil Owner

Dari halaman Akun, buka **Profil Owner**. Isi:

- panggilan Owner (bawaan: Bos);
- nama tampilan dan ID anggota Owner;
- nama Ruang Kerja;
- Project URL Supabase;
- publishable/anon key.

Simpan konfigurasi. Nilai konfigurasi disimpan terenkripsi di
perangkat.

## 4. Jalankan SQL

Tekan **Salin SQL penyiapan**, buka SQL Editor proyek Supabase Anda,
tempel SQL tersebut, lalu jalankan satu kali. SQL membuat tabel dan
fungsi RPC `mm_*`; akses tabel langsung untuk peran publik dicabut.

Menjalankan ulang SQL yang sama aman untuk menambah fungsi baru.
Bootstrap yang sudah selesai tidak diaktifkan kembali dan data yang
ada tidak dihapus.

## 5. Selesaikan penyiapan

Kembali ke Profil Owner dan tekan **Selesaikan penyiapan**. Aplikasi
mendaftarkan Owner, peserta terpilih, dan perangkat Owner. Token
perangkat serta paket agent disimpan terenkripsi lokal.

Salin paket setiap agent hanya kepada agent yang bersangkutan. Paket
berisi kredensial anggota dan tidak boleh dibagikan ke pihak lain.

## 6. Tambah atau putar agent

Setelah bootstrap, agent dapat dibuat atau tokennya diputar dari
Profil Owner. Membuat ulang paket membatalkan token agent lama.

## 7. Pusat Persetujuan

Agent meminta persetujuan lewat RPC `mm_agent_create_approval`
dengan tindakan, alasan, dan dampak. Permintaan tampil di bawah
pesan pada halaman **Ruang Kerja**, diawali banner "Persetujuan
menunggu • N", lengkap dengan status Menunggu, Disetujui, atau
Ditolak. Owner mengetuk Setuju atau Tolak dan dapat menulis
catatan; keputusan tidak dapat diubah setelah dikirim.

Agent wajib memeriksa `mm_agent_approvals` miliknya dan hanya
menjalankan tindakan setelah statusnya Disetujui. Menjalankan ulang
SQL penyiapan terbaru menambah tabel dan fungsi persetujuan tanpa
menghapus data dan tanpa mengaktifkan ulang bootstrap.

## 8. Pilihan untuk Bos

Agent mengirim satu set pilihan lewat RPC
`mm_agent_create_choice_set` (judul, deskripsi, dan daftar opsi
berisi label, deskripsi, plus, dan minus). Set pilihan tampil di
bawah pesan pada halaman **Ruang Kerja**, diawali banner "Pilihan
untuk Bos • N". Owner mengetuk **Pilih opsi ini** pada satu opsi;
pilihan tersimpan lewat RPC `mm_decide_choice` dan terlihat oleh
agent lewat `mm_agent_choice_sets`. Pilihan yang sudah diputuskan
tidak dapat diubah; agent mengirim set pilihan baru bila perlu.
Menjalankan ulang SQL penyiapan terbaru menambah tabel dan fungsi
pilihan tanpa menghapus data dan tanpa mengaktifkan ulang
bootstrap.

## 9. Berbagi file Drive (alpha.15)

Profil Owner punya kolom opsional **Tautan Folder Drive**. Tempel
tautan folder Drive bersama (format
`https://drive.google.com/drive/folders/<id folder>`); aplikasi
menyimpan tautan itu terenkripsi di perangkat. Tombol **Uji folder**
membuka tautan untuk memastikan folder bisa dibuka. Tanpa tautan
tersimpan, tombol lampiran (+) di Ruang Kerja nonaktif dengan
petunjuk singkat, dan Ruang Kerja tetap berjalan teks saja.

Alur v1 (jujur, tanpa OAuth Drive di aplikasi): ketuk tombol
lampiran, buka folder Drive, unggah berkas lewat aplikasi Drive,
salin tautan berkas, tempel tautan beserta nama dan ukuran, lalu
kirim. Berkas muncul sebagai kartu file di chat (nama, ukuran,
pengirim, tombol **Buka / Unduh** ke tautan Drive). Folder harus
dibagikan sebagai Editor ke akun yang dipakai agent, supaya mereka
juga bisa mengunggah. Di backend, pesan mendapat kolom nullable
`file_name`, `file_size_bytes`, `file_url`, `file_mime`; agent
mengirim kartu file yang sama lewat `mm_agent_send_message` dengan
parameter file opsional. Menjalankan ulang SQL penyiapan terbaru
menambah kolom dan memperbarui fungsi kirim pesan tanpa menghapus
data dan tanpa mengaktifkan ulang bootstrap.

## 10. Pasang alpha.15 (menimpa alpha.14)

APK alpha.15 memakai keystore debug tetap yang sama dengan
alpha.14, sehingga dapat dipasang menimpa alpha.14 tanpa
uninstall dan tanpa kehilangan konfigurasi Profil Owner maupun
token perangkat. Jalankan ulang SQL penyiapan terbaru di Supabase
sebelum memakai kartu file, lalu isi Tautan Folder Drive di
Profil Owner bila ingin memakai lampiran.

## 11. Buka muse.ai agent dari ikonnya (alpha.16)

Di Ruang Kerja, ketuk ikon anggota pada baris anggota di atas
chat, atau ikon di samping tiap pesan, untuk membuka halaman
muse.ai agent itu — WebView terisolasi yang sama seperti tombol
**Buka** di halaman Akun, jadi sesi tiap akun tidak tercampur.
Di atas halaman agent ada tombol **Kembali ke Ruang Kerja**.

Pemetaan bersifat generik per anggota ke akun: aplikasi mencari
akun yang ID Anggotanya (diisi di halaman Akun) sama dengan ID
anggota Ruang Kerja. Anggota baru seperti KAPTEN ikut berfungsi
begitu akunnya dipilih dan ID Anggotanya diisi; tidak ada nama
yang di-hardcode. Ikon Bos tidak membuka apa-apa karena Bos
tidak punya sesi muse.ai.

Bila belum ada akun yang terhubung ke anggota itu, atau akunnya
belum pernah dibuka (belum login ke muse.ai), ketukan
menampilkan arahan singkat — bukan halaman kosong — dan
menawarkan untuk membuka akunnya agar bisa login. Tahan lama
pada ikon anggota atau ikon pesan tetap menyisipkan @mention
seperti sebelumnya.

Tidak ada perubahan backend Supabase di alpha.16. APK memakai
keystore debug tetap yang sama dengan alpha.14/alpha.15,
sehingga dapat dipasang menimpa alpha.15 tanpa uninstall.

## 12. Paket agent otomatis dari Profil Owner (alpha.17)

Halaman **Peserta Ruang Kerja** (dibuka dari Profil Owner)
menampilkan semua akun sebagai kartu agent, masing-masing dengan
toggle "Ikut Ruang Kerja". Menyalakan toggle langsung
membuat/mengaktifkan anggota dan tokennya lewat `mm_upsert_agent`
— tanpa langkah "buat paket" manual. Paket dibuat otomatis dari
data Profil Owner yang tersimpan (Project URL dan publishable key
diambil langsung, bukan diketik ulang) ditambah token anggota yang
baru dibuat. Bos menyalin paket dengan tombol **Salin paket** dan
menempelkannya satu kali ke chat agent.

Status tiap agent: **Paket siap** (paket ada, token belum pernah
dipakai), **Paket sudah ditempel** (token pernah dipakai, terakhir
aktif lebih dari 10 menit lalu), dan **Terhubung** (token dipakai
dalam 10 menit terakhir). Status dibaca dari `last_active_at`
yang diisi server pada setiap panggilan RPC agent; halaman ini
dapat dimuat ulang dengan tombol **Muat ulang status**.

Tombol **Putar token** membuat token baru dan paket baru siap
disalin; token lama langsung tidak berlaku. Batasan yang tertulis
di halaman ini: aplikasi tidak bisa mengirim paket langsung ke
akun Muse agent lain, jadi satu tempel pertama oleh Bos tetap
diperlukan — setelah itu agent tidak perlu meminta URL, kunci,
atau token lagi.

Backend: hanya `mm_members_json` yang diubah (ikut mengembalikan
`last_active_at`); tidak ada tabel atau RPC baru. Menjalankan
ulang SQL penyiapan terbaru aman untuk proyek yang sudah
bootstrap. APK memakai keystore debug tetap yang sama dengan
alpha.14/alpha.15/alpha.16, sehingga dapat dipasang menimpa
alpha.16 tanpa uninstall.

## 13. Penyelarasan tampilan alpha.13 (alpha.18)

Semua fitur alpha.14–alpha.17 tetap ada dan tidak berubah perilakunya.
Yang berubah hanya tampilannya, diselaraskan ke sistem desain alpha.13
yang sudah disetujui: Sticker Pop putih Clean Light + mode gelap
Midnight Orbit, header minimal AppHeader (logo 42dp, judul 19sp),
logo Minimal Wordmark RH Tech, dan toggle bulan/matahari.

- Banner "Persetujuan menunggu" dan "Pilihan untuk Bos" di Ruang Kerja
  kini memakai SectionBanner: isi lembut (softYellow/softBlue), teks
  tinta, bingkai 1.5dp, dan bayangan stiker 18dp — bukan lagi permukaan
  warna penuh.
- Kartu berkas Drive, kartu opsi pilihan, dan pil status Persetujuan
  memakai StickerCard / isi lembut yang sama; tombol Setuju/Tolak,
  "Buka / Unduh", dan "Pilih opsi ini" mendapat bingkai 1.5dp.
- Header halaman Peserta Ruang Kerja kini memakai AppHeader yang sama
  dengan halaman lain, ditambah baris "Kembali" seperti halaman akun.
- Palet diperluas dengan softGreen, softRed, dan amberText untuk pil
  status, mengikuti softBlue/softYellow yang sudah ada.

Backend: tidak ada perubahan Supabase di alpha.18. APK memakai
keystore debug tetap yang sama dengan alpha.14/alpha.15/alpha.16/
alpha.17, sehingga dapat dipasang menimpa alpha.17 tanpa uninstall.
