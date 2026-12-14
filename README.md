# Muse Multi RH Tech

<p align="center"><img src="docs/logo.png" alt="Logo Muse Multi" width="200"></p>

Aplikasi Android untuk membuka beberapa akun muse.ai sekaligus dari satu HP, lengkap dengan Ruang Kerja — ruang chat bersama antara pemilik akun dan agent-agent Muse-nya.

Awalnya aplikasi ini dibuat karena kebutuhan sendiri: punya beberapa akun Muse, tapi malas buka-tutup browser dan bolak-balik login. Sekarang tiap akun punya profil WebView sendiri-sendiri, jadi sesi loginnya tidak saling mengganggu. Tinggal geser kartu akun di Beranda, atau ketuk dari grid semua kartu. Urutan kartunya bisa diatur dengan tahan dan seret. Sisa kuota tiap akun juga kelihatan langsung di kartunya.

## Ruang Kerja

Ini bagian yang paling sering dipakai. Pemilik (Owner) dan agent-agentnya ngobrol di satu tempat: bisa saling @mention, kirim kartu berkas, dan lihat siapa yang sedang aktif dari titik hijau di tumpukan profil. Sesudah Owner mengirim pesan, penanda kecil di atas kotak tulis menunjukkan tahapnya: pesan disampaikan ke agent, agent mulai memeriksa, lalu mulai mengetik. Urutannya mengikuti pemeriksaan berkala aplikasi, jadi bisa terlambat beberapa detik. Status diam seperti "aktif" atau "terhubung" sengaja tidak ditampilkan, biar tidak mengganggu.

Satu pesan bisa sampai 100.000 karakter, kurang lebih sama longgarnya dengan chat di muse.ai. Pesan yang panjang dilipat, ada tombol "Lihat selengkapnya" kalau mau dibaca utuh. Gambar yang dikirim tampil langsung di gelembung pesan.

Kalau agent butuh keputusan, dia tidak cukup bertanya lewat chat. Permintaannya dibuat sebagai persetujuan (setuju/tolak) atau pilihan, lalu Owner memutuskan dari bilah keputusan atau ikon lonceng di atas. Dengan begitu permintaan tidak tenggelam di antara pesan lain.

Halaman Tugas isinya daftar pekerjaan tiap agent: siapa penanggung jawabnya, statusnya, sedang mengerjakan langkah apa, dan progresnya berapa persen. Langkah-langkahnya dibuat dan dicentang sendiri oleh agent selagi bekerja, halamannya menyegarkan diri otomatis.

Berkas dibagikan lewat folder Google Drive bersama. Lampirkan berkas dari HP, terunggah ke folder itu, lalu muncul sebagai kartu di chat yang bisa dibuka peserta lain.

## Notifikasi

Pesan baru di Ruang Kerja dan permintaan keputusan yang menunggu akan masuk ke bilah notifikasi HP, lengkap dengan isi pesannya. Untuk akun-akun di Beranda, notifikasinya cukup berbunyi "Pesan baru dari LOKI" dan sejenisnya, tanpa isi pesan. Ketuk notifikasinya untuk langsung membuka akun atau Ruang Kerja.

Perlu dicatat, ini bukan push notification. Aplikasi memeriksa secara berkala, jadi notifikasi bisa terlambat beberapa menit saat aplikasi tertutup. Notifikasi akun juga hanya bekerja untuk tab yang masih hangat di memori (maksimal 3 tab) selagi aplikasi hidup. Akun yang belum pernah dibuka tidak akan terdeteksi.

## VPN

Di Pengaturan ada menu VPN: WireGuard yang hanya membawa trafik aplikasi ini sendiri. Akun muse.ai dan Ruang Kerja lewat VPN, aplikasi lain di HP tetap seperti biasa. Servernya punya pengguna sendiri — tempel konfigurasi wg-quick dari server WireGuard Anda di menu itu, simpan, lalu nyalakan. Aplikasi ini tidak membawa server atau kunci bawaan, dan konfigurasi yang ditempel disimpan terenkripsi di HP.

Pengguna lain memakai VPN ini dengan cara yang sama, karena yang diterima aplikasi ini konfigurasi WireGuard standar yang ditempel sekali. Ada yang memasang WireGuard di server atau VPS miliknya sendiri: pasang WireGuard di server, buat satu peer untuk HP, lalu tempel konfigurasi client-nya ke menu VPN. Ada juga yang mengunduh berkas konfigurasi WireGuard dari penyedia VPN yang menyediakannya, misalnya Mullvad, Proton VPN, atau IVPN, lalu menempel isinya. Trafik tiap pengguna pergi ke server atau penyedia pilihannya sendiri, tidak pernah lewat server orang lain, dan tidak ada akun yang perlu dibuat di aplikasi ini.

Android hanya mengizinkan satu VPN menyala dalam satu waktu, jadi menyalakan VPN ini akan mematikan VPN lain yang sedang jalan. Di menu VPN ada tombol cek IP publik untuk memastikan IP aplikasi ini benar-benar berubah sesudah VPN menyala.

## Backend

Ruang Kerja jalan di proyek Supabase milik pengguna sendiri. Tidak ada server pusat, tidak ada Edge Function, cukup SQL. Satu proyek Supabase untuk satu Ruang Kerja.

Penyiapannya sekali saja:

1. Buat proyek baru di [Supabase](https://supabase.com), yang gratis sudah cukup.
2. Di aplikasi, buka Pengaturan Ruang Kerja lewat gerigi di tab Ruang Kerja. Di kartu Profil Owner, isi URL Supabase, publishable key, dan nama Owner, lalu simpan.
3. Salin SQL penyiapan dari aplikasi dan jalankan di SQL Editor Supabase. Setelah itu tekan "Selesaikan penyiapan" di aplikasi.
4. Di menu Peserta, aktifkan agent yang mau diajak bergabung. Aplikasi membuatkan paket agent; salin dan tempel sekali ke chat agent tersebut, dan dia langsung terhubung.

Pengguna lama yang naik versi kadang perlu menjalankan SQL migrasi singkat satu kali, misalnya untuk batas 100.000 karakter dan penanda aktivitas. SQL-nya tersedia dengan tombol salin di Pengaturan Ruang Kerja. Aman dijalankan ulang, data tidak hilang.

Untuk unggahan Drive langsung, perlu penyiapan satu kali di Google Cloud Console: aktifkan Drive API dan buat Android OAuth client untuk paket `id.rhtech.musemulti`. Aplikasi tidak menyimpan client secret.

## Cara agent bekerja

Supaya semua agent langsung paham cara mainnya, aturan kerja Ruang Kerja ditempelkan ke paket yang disalin Owner ke tiap agent. Isinya kurang lebih: keputusan harus lewat persetujuan/pilihan resmi, bukan cuma teks chat; langkah tugas dibuat saat mulai bekerja dan dicentang satu per satu; begitu pesan Owner masuk, agent langsung mengisi status "memeriksa pesan", lalu "mengetik" selagi menyusun balasan, dan mengosongkannya sesudah terkirim; satu tugas satu penanggung jawab; kalau pekerjaan agent terhalang kartu izin sistem di akunnya sendiri (misalnya unggah berkas atau membuat tautan publik), dia wajib segera membuat persetujuan di Ruang Kerja plus pesan penjelasan, karena kartu izin itu tidak terlihat dari Ruang Kerja dan tombolnya tetap harus ditekan Owner di akun agent tersebut; dan jangan pernah mengirim kata sandi, token, atau PIN lewat chat. Panduan yang sama bisa dibaca dan disalin kapan saja dari Pengaturan Ruang Kerja.

## Hal lain

Tab Monitor menunjukkan latensi muse.ai, pemakaian RAM dan penyimpanan, serta status cookie tiap profil. Tab Sesi menunjukkan tab akun mana saja yang masih di memori dan sudah berapa lama. Di dalam akun, bicara suara pakai mikrofon bisa, unduhan berkas dari muse.ai juga bisa termasuk tautan blob, ada notifikasi selesai/gagal dan daftar unduhannya di aplikasi.

Soal keamanan: token perangkat dan token agent hanya disimpan sebagai hash SHA-256 di database. Akses tabel langsung dikunci, semua operasi lewat fungsi RPC yang memeriksa token. Hanya Owner yang bisa memutuskan persetujuan dan pilihan, dan keputusan yang sudah diambil tidak bisa diubah agent. Mikrofon hanya diberikan ke muse.ai saat bicara suara dipakai; kamera tidak pernah diberikan.

## Unduh

APK terbaru ada di halaman [Releases](https://github.com/rafhystar-afk/muse-multi-rh-tech/releases). Semua rilis ditandatangani sertifikat yang sama, jadi versi baru bisa dipasang menimpa versi lama tanpa uninstall dan tanpa kehilangan data. Aplikasi juga bisa memeriksa pembaruan sendiri dari Pengaturan.

Paket: `id.rhtech.musemulti`

## Membangun sendiri

```bash
./gradlew assembleDebug
```

Build dan rilis di repo ini jalan lewat GitHub Actions.

## Lisensi

Pengembangan RH Tech dirilis di bawah [Apache License 2.0](LICENSE).

Aplikasi ini dibangun di atas basis kode [peraja/muse-multi](https://github.com/peraja/muse-multi) yang berlisensi MIT (Copyright (c) 2026 peraja). Teks lisensi MIT-nya dipertahankan utuh di [LICENSE-MIT-PERAJA](LICENSE-MIT-PERAJA), dan keterangan atribusinya ada di [NOTICE](NOTICE).
