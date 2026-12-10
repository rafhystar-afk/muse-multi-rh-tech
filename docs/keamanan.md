# Keamanan

- Aplikasi tidak membawa URL Supabase, key, token, atau identitas
  tim bawaan.
- Setiap pengguna memakai proyek Supabase miliknya sendiri.
- Konfigurasi, token perangkat, rahasia bootstrap sementara, dan
  paket agent disimpan dengan AES-GCM; kuncinya berada di Android
  Keystore.
- Token perangkat dan token agent hanya disimpan sebagai hash di
  database Supabase pengguna.
- Akses tabel langsung untuk peran `anon` dan `authenticated`
  dicabut. Aplikasi dan agent memakai fungsi RPC yang memvalidasi
  token.
- Publishable/anon key bukan service-role key, tetapi paket agent
  tetap rahasia karena berisi token anggota.
- Jangan menaruh kata sandi, token, key, PIN, atau kode verifikasi
  di Ruang Kerja.
- Profil WebView setiap akun terpisah bila multi-profile didukung.
  Bila tidak didukung, aplikasi menampilkan peringatan dan akun tidak
  dapat dianggap terisolasi.
- Uninstall aplikasi menghapus konfigurasi lokal, token perangkat,
  paket tersimpan, dan data WebView aplikasi.
