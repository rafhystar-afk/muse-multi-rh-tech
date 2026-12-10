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

## 9. Pasang alpha.14 (uninstall terakhir)

APK alpha.14 memakai keystore debug tetap yang baru, sedangkan kunci
alpha.13 sudah hilang bersama runner CI. Karena itu alpha.14 tidak
dapat dipasang menimpa alpha.12/alpha.13: uninstall aplikasi lama
dulu, pasang alpha.14, lalu isi ulang Profil Owner, daftar ulang
perangkat, dan tambah/login agent. Mulai alpha.15, update memakai
keystore yang sama sehingga dapat dipasang menimpa tanpa uninstall.
