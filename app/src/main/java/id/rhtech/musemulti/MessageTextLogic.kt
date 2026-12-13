package id.rhtech.musemulti

/**
 * v4.0.4: batas pesan Ruang Kerja 100.000 karakter (sekelas chat
 * muse.ai pada umumnya), penghitung karakter mendekati batas,
 * dan pelipatan pesan panjang. Logika murni, diuji unit test.
 */
internal const val MAX_MESSAGE_CHARS = 100_000
internal const val MESSAGE_COUNTER_THRESHOLD = 90_000
internal const val LONG_MESSAGE_COLLAPSE_CHARS = 1_500
internal const val COLLAPSED_PREVIEW_CHARS = 1_200

/** Sisa karakter sebelum batas; negatif bila sudah melewati batas. */
internal fun messageCharsRemaining(length: Int): Int =
    MAX_MESSAGE_CHARS - length

/** Penghitung hanya tampil saat mendekati/melewati batas. */
internal fun showMessageCounter(length: Int): Boolean =
    length > MESSAGE_COUNTER_THRESHOLD

/** Teks penghitung, mis. "Sisa 9.500 karakter" / "Melebihi batas …". */
internal fun messageCounterText(length: Int): String {
    val remaining = messageCharsRemaining(length)
    return if (remaining >= 0) {
        "Sisa ${formatCountId(remaining)} karakter"
    } else {
        "Melebihi batas ${formatCountId(MAX_MESSAGE_CHARS)} karakter " +
            "sebanyak ${formatCountId(-remaining)} karakter"
    }
}

/** Pesan boleh dikirim bila tidak kosong dan tidak melewati batas. */
internal fun canSendMessage(text: String): Boolean {
    val trimmed = text.trim()
    return trimmed.isNotEmpty() && trimmed.length <= MAX_MESSAGE_CHARS
}

/** Pesan galat jelas saat kirim diblokir karena melewati batas. */
internal fun messageTooLongText(length: Int): String =
    "Pesan terlalu panjang: ${formatCountId(length)} karakter. " +
        "Batas sekali kirim ${formatCountId(MAX_MESSAGE_CHARS)} karakter. " +
        "Draf Anda tetap tersimpan di kotak tulis."

/** Benar bila pesan cukup panjang untuk dilipat di gelembung chat. */
internal fun isLongMessage(body: String): Boolean =
    body.length > LONG_MESSAGE_COLLAPSE_CHARS

/**
 * Pratinjau pesan terlipat: potong di batas kata terdekat sebelum
 * [COLLAPSED_PREVIEW_CHARS] lalu tambah elipsis. Pesan pendek
 * dikembalikan utuh.
 */
internal fun collapsedMessagePreview(body: String): String {
    if (!isLongMessage(body)) return body
    val cut = body.take(COLLAPSED_PREVIEW_CHARS)
    val lastSpace = cut.lastIndexOf(' ')
    val head = if (lastSpace > COLLAPSED_PREVIEW_CHARS / 2) {
        cut.take(lastSpace)
    } else {
        cut
    }
    return head.trimEnd() + "…"
}

/**
 * Galat kirim yang ramah: bila server menolak karena panjang pesan
 * (backend lama masih berbatas 2.000), arahkan Owner menjalankan
 * ulang SQL penyiapan/migrasi. Draf tidak disentuh pemanggil.
 */
internal fun friendlySendError(serverMessage: String, sentLength: Int): String {
    val lower = serverMessage.lowercase()
    val lengthRejected = sentLength > 2_000 && (
        lower.contains("2000") || lower.contains("2.000") ||
            lower.contains("karakter") || lower.contains("messages_body_check") ||
            lower.contains("check constraint")
        )
    return if (lengthRejected) {
        "Server Ruang Kerja masih memakai batas lama 2.000 karakter, " +
            "jadi pesan panjang ini ditolak. Jalankan ulang SQL " +
            "penyiapan terbaru (atau SQL migrasi singkat v4.0.4) di " +
            "Supabase SQL Editor, lalu kirim lagi. Draf Anda tetap " +
            "tersimpan di kotak tulis."
    } else {
        serverMessage
    }
}

/**
 * SQL migrasi singkat v4.0.4 untuk backend Ruang Kerja yang sudah
 * berjalan: menaikkan batas pesan menjadi 100.000 karakter.
 * Ditampilkan di dialog pembaruan dan Pengaturan Ruang Kerja dengan
 * tombol salin, agar setiap pengguna bisa mengaturnya sendiri.
 * Idempoten — aman dijalankan ulang.
 */
internal val MESSAGE_LIMIT_MIGRATION_SQL = """
alter table public.messages drop constraint if exists messages_body_check;
alter table public.messages add constraint messages_body_check
    check (char_length(body) between 1 and 100000);
do ${'$'}${'$'}
declare f record;
begin
    for f in select oid from pg_proc
        where pronamespace = 'public'::regnamespace
          and proname in ('mm_send_message', 'mm_agent_send_message') loop
        execute replace(replace(pg_get_functiondef(f.oid),
            'between 1 and 2000', 'between 1 and 100000'),
            '1-2000', '1-100000');
    end loop;
end ${'$'}${'$'};
""".trimIndent()

/** Catatan pembaruan v4.0.4 yang tampil di dialog update. */
internal const val MESSAGE_LIMIT_UPDATE_NOTE =
    "Baru di v4.0.4: batas satu pesan Ruang Kerja naik menjadi " +
        "100.000 karakter. Backend Ruang Kerja yang sudah berjalan " +
        "perlu migrasi SQL singkat satu kali di Supabase SQL Editor " +
        "agar batas baru berlaku. Salin SQL di bawah ini, tempel di " +
        "SQL Editor proyek Supabase Anda, lalu jalankan (Run). " +
        "Aman dijalankan ulang dan tidak menghapus data. SQL yang " +
        "sama juga tersedia kapan saja di Pengaturan Ruang Kerja."

/**
 * SQL migrasi singkat v4.0.5 untuk backend Ruang Kerja yang sudah
 * berjalan: snapshot ikut mengembalikan status_text + waktu
 * perbaruannya per anggota, agar penanda kehadiran dan gelembung
 * "sedang mengetik/mengerjakan" tampil di aplikasi. Ditampilkan di
 * dialog pembaruan dan Pengaturan Ruang Kerja dengan tombol salin.
 * Idempoten — aman dijalankan ulang, tidak menghapus data.
 */
internal val PRESENCE_MIGRATION_SQL = """
create or replace function public.mm_members_json()
returns jsonb
language sql
security definer
set search_path = public, extensions
as ${'$'}${'$'}
    select coalesce(jsonb_agg(jsonb_build_object(
        'member_id', m.member_id,
        'display_name', m.display_name,
        'role', m.role,
        'color_hex', m.color_hex,
        'is_owner', m.is_owner,
        'last_active_at', s.last_active_at,
        'status_text', coalesce(s.status_text, ''),
        'status_updated_at', s.updated_at
    ) order by m.is_owner desc, m.display_name), '[]'::jsonb)
    from public.members m
    left join public.member_status s on s.member_id = m.member_id
${'$'}${'$'};
""".trimIndent()

/** Catatan pembaruan v4.0.5 yang tampil di dialog update. */
internal const val PRESENCE_UPDATE_NOTE =
    "Baru di v4.0.5: penanda kehadiran dan aktivitas agent di " +
        "Ruang Kerja (titik hijau + gelembung \"sedang " +
        "mengetik/mengerjakan\"), serta notifikasi HP \"Pesan baru " +
        "dari <nama akun>\" untuk akun Beranda. Backend Ruang Kerja " +
        "yang sudah berjalan perlu migrasi SQL singkat satu kali di " +
        "Supabase SQL Editor agar penanda aktivitas tampil. Salin " +
        "SQL di bawah ini, tempel di SQL Editor proyek Supabase " +
        "Anda, lalu jalankan (Run). Aman dijalankan ulang dan tidak " +
        "menghapus data. SQL yang sama juga tersedia kapan saja di " +
        "Pengaturan Ruang Kerja."
