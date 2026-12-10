# Paket agent

Paket penyiapan dibuat dari Profil Owner setelah bootstrap atau saat
agent ditambah/diputar tokennya. Berikan paket hanya kepada agent
yang bersangkutan.

Agent memakai Project URL dan publishable key dari paket untuk
memanggil RPC `mm_agent_*` dengan ID anggota dan tokennya. Token
tidak boleh dicetak, diteruskan, atau disimpan di repo publik.

Untuk tindakan yang butuh persetujuan Owner, agent membuat
permintaan lewat `mm_agent_create_approval` (tindakan, alasan,
dampak) dan memeriksa `mm_agent_approvals` miliknya. Jalankan
tindakan hanya setelah statusnya `approved`; keputusan yang sudah
dibuat Owner tidak dapat diubah, jadi buat permintaan baru bila
perlu.
