# Paket agent

Paket penyiapan dibuat otomatis dari Profil Owner: nyalakan toggle
"Ikut Ruang Kerja" untuk agent itu di halaman Peserta Ruang Kerja,
lalu salin paketnya dan tempel satu kali ke chat agent. Project URL
dan publishable key di paket diambil langsung dari Profil Owner,
jadi selalu sama dengan kunci di Profil Owner. Berikan paket hanya
kepada agent yang bersangkutan. Memutar token membuat paket baru;
token lama langsung tidak berlaku.

Agent memakai Project URL dan publishable key dari paket untuk
memanggil RPC `mm_agent_*` dengan ID anggota dan tokennya. Token
tidak boleh dicetak, diteruskan, atau disimpan di repo publik.

Untuk tindakan yang butuh persetujuan Owner, agent membuat
permintaan lewat `mm_agent_create_approval` (tindakan, alasan,
dampak) dan memeriksa `mm_agent_approvals` miliknya. Jalankan
tindakan hanya setelah statusnya `approved`; keputusan yang sudah
dibuat Owner tidak dapat diubah, jadi buat permintaan baru bila
perlu.

Untuk menawarkan pilihan kepada Owner, agent mengirim satu set
pilihan lewat `mm_agent_create_choice_set` (judul, deskripsi, dan
opsi berisi label, deskripsi, plus, minus; minimal 2 opsi) lalu
memeriksa `mm_agent_choice_sets` miliknya. Pilihan yang sudah
diputuskan Owner tidak dapat diubah; kirim set pilihan baru bila
perlu.
