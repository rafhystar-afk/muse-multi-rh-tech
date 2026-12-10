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
