-- Muse Multi RH Tech: backend SQL-only.
-- Jalankan di Supabase Dashboard > SQL Editor. Aman dijalankan ulang
-- untuk menambah fungsi baru; bootstrap yang sudah selesai tidak diaktifkan lagi.
-- Backend berjalan hanya dengan fungsi database pada proyek pengguna.
-- Placeholder __BOOTSTRAP_HASH__ diganti aplikasi dengan hash rahasia
-- penyiapan sekali pakai. Rahasia aslinya tidak masuk SQL ini.

create extension if not exists pgcrypto;

create table if not exists public.members (
    member_id text primary key
        check (member_id ~ '^[a-z0-9][a-z0-9_-]*$'),
    display_name text not null
        check (char_length(trim(display_name)) between 1 and 120),
    role text not null default 'Agent'
        check (char_length(trim(role)) between 1 and 80),
    color_hex text not null default '#64748B'
        check (color_hex ~ '^#[0-9A-Fa-f]{6}$'),
    is_owner boolean not null default false,
    token_hash text,
    token_created_at timestamptz,
    token_revoked_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create unique index if not exists members_one_owner
    on public.members ((true)) where is_owner;

create table if not exists public.messages (
    id bigint generated always as identity primary key,
    member_id text not null references public.members(member_id) on delete cascade,
    body text not null check (char_length(body) between 1 and 100000),
    created_at timestamptz not null default now()
);

-- alpha.15: kartu file Drive pada pesan. Kolom nullable; pesan teks lama
-- tetap valid (semua kolom file null). Aman dijalankan ulang.
alter table public.messages add column if not exists file_name text;
alter table public.messages add column if not exists file_size_bytes bigint;
alter table public.messages add column if not exists file_url text;
alter table public.messages add column if not exists file_mime text;

-- v4.0.4: batas pesan 100.000 karakter. Migrasi idempoten untuk
-- database lama (aman dijalankan ulang; instalasi baru sudah memakai
-- batas baru dari create table di atas).
alter table public.messages drop constraint if exists messages_body_check;
alter table public.messages add constraint messages_body_check
    check (char_length(body) between 1 and 100000);
do $$
declare f record;
begin
    for f in select oid from pg_proc
        where pronamespace = 'public'::regnamespace
          and proname in ('mm_send_message', 'mm_agent_send_message') loop
        execute replace(replace(pg_get_functiondef(f.oid),
            'between 1 and 2000', 'between 1 and 100000'),
            '1-2000', '1-100000');
    end loop;
end $$;

create table if not exists public.message_retracts (
    message_id bigint primary key references public.messages(id) on delete cascade,
    retracted_by_member_id text not null
        references public.members(member_id) on delete cascade,
    created_at timestamptz not null default now()
);

create table if not exists public.tasks (
    id bigint generated always as identity primary key,
    title text not null check (char_length(trim(title)) between 1 and 240),
    detail text not null default '' check (char_length(detail) <= 4000),
    owner_member_id text not null references public.members(member_id),
    created_by_member_id text not null references public.members(member_id),
    status text not null default 'antre'
        check (status in ('antre', 'berjalan', 'selesai')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.task_steps (
    id bigint generated always as identity primary key,
    task_id bigint not null references public.tasks(id) on delete cascade,
    title text not null check (char_length(trim(title)) between 1 and 200),
    position integer not null default 0 check (position >= 0),
    done boolean not null default false,
    done_by_member_id text references public.members(member_id) on delete set null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.member_status (
    member_id text primary key references public.members(member_id) on delete cascade,
    last_active_at timestamptz,
    status_text text not null default '' check (char_length(status_text) <= 240),
    metadata jsonb not null default '{}'::jsonb,
    updated_at timestamptz not null default now()
);

create table if not exists public.devices (
    id uuid primary key default gen_random_uuid(),
    member_id text not null references public.members(member_id) on delete cascade,
    device_name text not null default '' check (char_length(device_name) <= 120),
    token_hash text not null,
    created_at timestamptz not null default now(),
    last_seen_at timestamptz,
    revoked_at timestamptz
);


create table if not exists public.approvals (
    id bigint generated always as identity primary key,
    requester_member_id text not null references public.members(member_id) on delete cascade,
    action text not null check (char_length(trim(action)) between 1 and 240),
    detail text not null default '' check (char_length(detail) <= 2000),
    reason text not null default '' check (char_length(reason) <= 2000),
    impact text not null default '' check (char_length(impact) <= 2000),
    status text not null default 'pending'
        check (status in ('pending', 'approved', 'rejected')),
    note text not null default '' check (char_length(note) <= 2000),
    decided_by_member_id text references public.members(member_id) on delete set null,
    created_at timestamptz not null default now(),
    decided_at timestamptz
);


create table if not exists public.choice_sets (
    id bigint generated always as identity primary key,
    requester_member_id text not null references public.members(member_id) on delete cascade,
    title text not null check (char_length(trim(title)) between 1 and 240),
    description text not null default '' check (char_length(description) <= 2000),
    status text not null default 'pending'
        check (status in ('pending', 'decided')),
    decided_option_id bigint,
    decided_by_member_id text references public.members(member_id) on delete set null,
    created_at timestamptz not null default now(),
    decided_at timestamptz
);

create table if not exists public.choice_options (
    id bigint generated always as identity primary key,
    set_id bigint not null references public.choice_sets(id) on delete cascade,
    label text not null check (char_length(trim(label)) between 1 and 240),
    detail text not null default '' check (char_length(detail) <= 2000),
    pros text not null default '' check (char_length(pros) <= 1000),
    cons text not null default '' check (char_length(cons) <= 1000),
    position integer not null default 0 check (position >= 0)
);

create table if not exists public.mm_setup (
    id boolean primary key default true check (id),
    bootstrap_hash text not null,
    workspace_name text not null default 'Ruang Kerja',
    bootstrapped_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

insert into public.mm_setup (id, bootstrap_hash)
values (true, '__BOOTSTRAP_HASH__')
on conflict (id) do update
set bootstrap_hash = excluded.bootstrap_hash,
    updated_at = now()
where public.mm_setup.bootstrapped_at is null;

alter table public.members enable row level security;
alter table public.messages enable row level security;
alter table public.message_retracts enable row level security;
alter table public.tasks enable row level security;
alter table public.task_steps enable row level security;
alter table public.member_status enable row level security;
alter table public.approvals enable row level security;
alter table public.choice_sets enable row level security;
alter table public.choice_options enable row level security;
alter table public.devices enable row level security;
alter table public.mm_setup enable row level security;

revoke all on table
    public.members, public.messages, public.message_retracts,
    public.tasks, public.task_steps, public.member_status,
    public.devices, public.mm_setup, public.approvals,
    public.choice_sets, public.choice_options
from anon, authenticated;
revoke all on all sequences in schema public from anon, authenticated;

create or replace function public.mm_hash(p_value text)
returns text
language sql
immutable
security definer
set search_path = public, extensions
as $$
    select encode(digest(coalesce(p_value, ''), 'sha256'), 'hex')
$$;

create or replace function public.mm_new_token(p_prefix text)
returns text
language sql
volatile
security definer
set search_path = public, extensions
as $$
    select p_prefix || encode(gen_random_bytes(32), 'hex')
$$;

create or replace function public.mm_require_device(p_device_token text)
returns text
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_member_id text;
begin
    select d.member_id into v_member_id
    from public.devices d
    join public.members m on m.member_id = d.member_id
    where d.token_hash = public.mm_hash(p_device_token)
      and d.revoked_at is null
      and m.is_owner
    limit 1;
    if v_member_id is null then
        raise exception 'Token perangkat ditolak' using errcode = '42501';
    end if;
    update public.devices
    set last_seen_at = now()
    where token_hash = public.mm_hash(p_device_token);
    return v_member_id;
end;
$$;

create or replace function public.mm_require_member(
    p_member_id text,
    p_member_token text
)
returns text
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    if not exists (
        select 1 from public.members
        where member_id = p_member_id
          and token_hash = public.mm_hash(p_member_token)
          and token_revoked_at is null
    ) then
        raise exception 'Token anggota ditolak' using errcode = '42501';
    end if;
    insert into public.member_status(member_id, last_active_at, updated_at)
    values (p_member_id, now(), now())
    on conflict (member_id) do update
    set last_active_at = now(), updated_at = now();
    return p_member_id;
end;
$$;

create or replace function public.mm_bootstrap(
    p_bootstrap_secret text,
    p_owner_id text,
    p_owner_name text,
    p_workspace_name text,
    p_members jsonb default '[]'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_setup public.mm_setup%rowtype;
    v_device_token text;
    v_member jsonb;
    v_member_id text;
    v_agent_token text;
    v_agents jsonb := '[]'::jsonb;
begin
    select * into v_setup from public.mm_setup where id = true for update;
    if not found then
        raise exception 'SQL penyiapan belum dijalankan' using errcode = '42501';
    end if;
    if v_setup.bootstrapped_at is not null then
        raise exception 'Ruang Kerja sudah disiapkan' using errcode = '42501';
    end if;
    if public.mm_hash(p_bootstrap_secret) <> v_setup.bootstrap_hash then
        raise exception 'Rahasia penyiapan ditolak' using errcode = '42501';
    end if;
    if p_owner_id !~ '^[a-z0-9][a-z0-9_-]*$' then
        raise exception 'ID Owner tidak valid' using errcode = '22023';
    end if;

    insert into public.members(member_id, display_name, role, color_hex, is_owner)
    values (
        p_owner_id,
        left(coalesce(nullif(trim(p_owner_name), ''), 'Bos'), 120),
        'Owner',
        '#EAB308',
        true
    )
    on conflict (member_id) do update
    set display_name = excluded.display_name,
        role = 'Owner',
        is_owner = true,
        updated_at = now();

    for v_member in
        select value from jsonb_array_elements(coalesce(p_members, '[]'::jsonb))
    loop
        v_member_id := lower(trim(coalesce(v_member->>'member_id', '')));
        if v_member_id ~ '^[a-z0-9][a-z0-9_-]*$'
           and v_member_id <> p_owner_id then
            v_agent_token := public.mm_new_token('mmagt_');
            insert into public.members(
                member_id, display_name, role, color_hex, is_owner,
                token_hash, token_created_at, token_revoked_at
            ) values (
                v_member_id,
                left(coalesce(nullif(trim(v_member->>'display_name'), ''), v_member_id), 120),
                left(coalesce(nullif(trim(v_member->>'role'), ''), 'Agent'), 80),
                case when coalesce(v_member->>'color_hex', '') ~ '^#[0-9A-Fa-f]{6}$'
                     then v_member->>'color_hex' else '#64748B' end,
                false,
                public.mm_hash(v_agent_token),
                now(),
                null
            )
            on conflict (member_id) do update
            set display_name = excluded.display_name,
                role = excluded.role,
                color_hex = excluded.color_hex,
                token_hash = excluded.token_hash,
                token_created_at = now(),
                token_revoked_at = null,
                updated_at = now();
            v_agents := v_agents || jsonb_build_array(jsonb_build_object(
                'member_id', v_member_id,
                'display_name', coalesce(v_member->>'display_name', v_member_id),
                'token', v_agent_token
            ));
        end if;
    end loop;

    v_device_token := public.mm_new_token('mmdev_');
    insert into public.devices(member_id, device_name, token_hash, last_seen_at)
    values (p_owner_id, 'Muse Multi RH Tech', public.mm_hash(v_device_token), now());

    update public.mm_setup
    set workspace_name = left(coalesce(nullif(trim(p_workspace_name), ''), 'Ruang Kerja'), 120),
        bootstrapped_at = now(),
        bootstrap_hash = public.mm_hash(public.mm_new_token('used_')),
        updated_at = now()
    where id = true;

    return jsonb_build_object(
        'ok', true,
        'device_token', v_device_token,
        'agents', v_agents
    );
end;
$$;

-- alpha.17: mm_members_json ikut mengembalikan last_active_at dari
-- member_status, supaya aplikasi dapat membedakan agent yang paketnya
-- baru siap (belum pernah memakai token) dari agent yang sudah
-- ditempel/terhubung (pernah memakai token). last_active_at diisi oleh
-- mm_require_member pada setiap panggilan RPC agent (heartbeat,
-- snapshot, kirim pesan).
-- v4.0.5: ikut mengembalikan status_text + status_updated_at
-- (member_status.updated_at) untuk penanda kehadiran dan gelembung
-- "sedang mengetik/mengerjakan" di aplikasi. status_text diisi agent
-- lewat mm_agent_heartbeat(p_status_text). Backend lama cukup
-- menjalankan ulang SQL ini atau SQL migrasi singkat v4.0.5
-- (create or replace fungsi ini saja); aman diulang, data utuh.
create or replace function public.mm_members_json()
returns jsonb
language sql
security definer
set search_path = public, extensions
as $$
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
$$;

create or replace function public.mm_snapshot(
    p_device_token text,
    p_after_id bigint default 0,
    p_limit integer default 100
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_limit integer := least(greatest(coalesce(p_limit, 100), 1), 200);
begin
    perform public.mm_require_device(p_device_token);
    return jsonb_build_object(
        'members', public.mm_members_json(),
        'messages', coalesce((
            select jsonb_agg(row_to_json(x)::jsonb order by x.id)
            from (
                select id, member_id, body,
                    file_name, file_size_bytes, file_url, file_mime,
                    created_at
                from public.messages
                where case when coalesce(p_after_id, 0) > 0
                           then id > p_after_id else true end
                order by id desc
                limit v_limit
            ) x
        ), '[]'::jsonb),
        'retracted_ids', coalesce((
            select jsonb_agg(message_id) from public.message_retracts
        ), '[]'::jsonb)
    );
end;
$$;

create or replace function public.mm_agent_snapshot(
    p_member_id text,
    p_member_token text,
    p_after_id bigint default 0,
    p_limit integer default 100
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_limit integer := least(greatest(coalesce(p_limit, 100), 1), 200);
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    return jsonb_build_object(
        'members', public.mm_members_json(),
        'messages', coalesce((
            select jsonb_agg(row_to_json(x)::jsonb order by x.id)
            from (
                select id, member_id, body,
                    file_name, file_size_bytes, file_url, file_mime,
                    created_at
                from public.messages
                where case when coalesce(p_after_id, 0) > 0
                           then id > p_after_id else true end
                order by id desc
                limit v_limit
            ) x
        ), '[]'::jsonb),
        'retracted_ids', coalesce((
            select jsonb_agg(message_id) from public.message_retracts
        ), '[]'::jsonb)
    );
end;
$$;

-- alpha.15: mm_send_message mendapat parameter file opsional. Tanda tangan
-- lama dihapus dulu agar tidak ada dua overload (PostgREST tidak mendukung
-- fungsi overload); pemanggil lama yang hanya mengirim p_text tetap jalan
-- karena parameter file punya nilai default.
drop function if exists public.mm_send_message(text, text);
create or replace function public.mm_send_message(
    p_device_token text,
    p_text text,
    p_file_name text default null,
    p_file_size_bytes bigint default null,
    p_file_url text default null,
    p_file_mime text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_member_id text := public.mm_require_device(p_device_token);
    v_id bigint;
begin
    if char_length(trim(coalesce(p_text, ''))) not between 1 and 100000 then
        raise exception 'Pesan harus 1-100000 karakter' using errcode = '22023';
    end if;
    if p_file_url is not null then
        if char_length(trim(coalesce(p_file_name, ''))) not between 1 and 240 then
            raise exception 'Nama berkas harus 1-240 karakter' using errcode = '22023';
        end if;
        if left(trim(p_file_url), 8) <> 'https://'
           or char_length(p_file_url) > 2000 then
            raise exception 'Tautan berkas harus diawali https://' using errcode = '22023';
        end if;
        if p_file_size_bytes is not null and p_file_size_bytes < 0 then
            raise exception 'Ukuran berkas tidak boleh negatif' using errcode = '22023';
        end if;
        if p_file_mime is not null and char_length(p_file_mime) > 120 then
            raise exception 'Jenis berkas terlalu panjang' using errcode = '22023';
        end if;
    end if;
    if (select count(*) from public.messages
        where member_id = v_member_id
          and created_at > now() - interval '1 minute') >= 30 then
        raise exception 'Terlalu cepat, coba lagi sebentar' using errcode = '54000';
    end if;
    insert into public.messages(
        member_id, body, file_name, file_size_bytes, file_url, file_mime
    )
    values (
        v_member_id, trim(p_text),
        case when p_file_url is null then null
             else nullif(trim(coalesce(p_file_name, '')), '') end,
        case when p_file_url is null then null else p_file_size_bytes end,
        case when p_file_url is null then null
             else nullif(trim(coalesce(p_file_url, '')), '') end,
        case when p_file_url is null then null
             else nullif(trim(coalesce(p_file_mime, '')), '') end
    )
    returning id into v_id;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

-- alpha.15: sama seperti mm_send_message — parameter file opsional untuk
-- agent, dengan tanda tangan lama dihapus dulu agar tidak ada overload.
drop function if exists public.mm_agent_send_message(text, text, text);
create or replace function public.mm_agent_send_message(
    p_member_id text,
    p_member_token text,
    p_text text,
    p_file_name text default null,
    p_file_size_bytes bigint default null,
    p_file_url text default null,
    p_file_mime text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_id bigint;
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    if char_length(trim(coalesce(p_text, ''))) not between 1 and 100000 then
        raise exception 'Pesan harus 1-100000 karakter' using errcode = '22023';
    end if;
    if p_file_url is not null then
        if char_length(trim(coalesce(p_file_name, ''))) not between 1 and 240 then
            raise exception 'Nama berkas harus 1-240 karakter' using errcode = '22023';
        end if;
        if left(trim(p_file_url), 8) <> 'https://'
           or char_length(p_file_url) > 2000 then
            raise exception 'Tautan berkas harus diawali https://' using errcode = '22023';
        end if;
        if p_file_size_bytes is not null and p_file_size_bytes < 0 then
            raise exception 'Ukuran berkas tidak boleh negatif' using errcode = '22023';
        end if;
        if p_file_mime is not null and char_length(p_file_mime) > 120 then
            raise exception 'Jenis berkas terlalu panjang' using errcode = '22023';
        end if;
    end if;
    if (select count(*) from public.messages
        where member_id = p_member_id
          and created_at > now() - interval '1 minute') >= 30 then
        raise exception 'Terlalu cepat, coba lagi sebentar' using errcode = '54000';
    end if;
    insert into public.messages(
        member_id, body, file_name, file_size_bytes, file_url, file_mime
    )
    values (
        p_member_id, trim(p_text),
        case when p_file_url is null then null
             else nullif(trim(coalesce(p_file_name, '')), '') end,
        case when p_file_url is null then null else p_file_size_bytes end,
        case when p_file_url is null then null
             else nullif(trim(coalesce(p_file_url, '')), '') end,
        case when p_file_url is null then null
             else nullif(trim(coalesce(p_file_mime, '')), '') end
    )
    returning id into v_id;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

create or replace function public.mm_retract_message(
    p_device_token text,
    p_message_id bigint
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_member_id text := public.mm_require_device(p_device_token);
begin
    insert into public.message_retracts(message_id, retracted_by_member_id)
    select id, v_member_id from public.messages where id = p_message_id
    on conflict (message_id) do nothing;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_tasks(p_device_token text)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_device(p_device_token);
    return coalesce((
        select jsonb_agg(row_to_json(x)::jsonb order by x.id)
        from (
            select id, title, detail, owner_member_id, status,
                   created_by_member_id, created_at, updated_at
            from public.tasks order by id
        ) x
    ), '[]'::jsonb);
end;
$$;

create or replace function public.mm_agent_tasks(
    p_member_id text,
    p_member_token text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    return coalesce((
        select jsonb_agg(row_to_json(x)::jsonb order by x.id)
        from (
            select id, title, detail, owner_member_id, status,
                   created_by_member_id, created_at, updated_at
            from public.tasks order by id
        ) x
    ), '[]'::jsonb);
end;
$$;

create or replace function public.mm_create_task(
    p_device_token text,
    p_title text,
    p_detail text,
    p_owner_member_id text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_member_id text := public.mm_require_device(p_device_token);
    v_id bigint;
begin
    if not exists (select 1 from public.members where member_id = p_owner_member_id) then
        raise exception 'Pemilik tugas tidak ditemukan' using errcode = '22023';
    end if;
    insert into public.tasks(title, detail, owner_member_id, created_by_member_id)
    values (
        left(trim(p_title), 240),
        left(coalesce(p_detail, ''), 4000),
        p_owner_member_id,
        v_member_id
    )
    returning id into v_id;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

create or replace function public.mm_agent_create_task(
    p_member_id text,
    p_member_token text,
    p_title text,
    p_detail text,
    p_owner_member_id text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_id bigint;
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    if not exists (select 1 from public.members where member_id = p_owner_member_id) then
        raise exception 'Pemilik tugas tidak ditemukan' using errcode = '22023';
    end if;
    insert into public.tasks(title, detail, owner_member_id, created_by_member_id)
    values (left(trim(p_title), 240), left(coalesce(p_detail, ''), 4000),
            p_owner_member_id, p_member_id)
    returning id into v_id;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

create or replace function public.mm_update_task_status(
    p_device_token text,
    p_id bigint,
    p_status text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_device(p_device_token);
    if p_status not in ('antre', 'berjalan', 'selesai') then
        raise exception 'Status tugas tidak valid' using errcode = '22023';
    end if;
    update public.tasks set status = p_status, updated_at = now() where id = p_id;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_agent_update_task_status(
    p_member_id text,
    p_member_token text,
    p_id bigint,
    p_status text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    if p_status not in ('antre', 'berjalan', 'selesai') then
        raise exception 'Status tugas tidak valid' using errcode = '22023';
    end if;
    update public.tasks set status = p_status, updated_at = now()
    where id = p_id
      and (owner_member_id = p_member_id or created_by_member_id = p_member_id);
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_delete_task(
    p_device_token text,
    p_id bigint
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_device(p_device_token);
    delete from public.tasks where id = p_id;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_steps(
    p_device_token text,
    p_task_id bigint
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_device(p_device_token);
    return coalesce((
        select jsonb_agg(row_to_json(x)::jsonb order by x.position, x.id)
        from (
            select id, task_id, title, position, done, done_by_member_id,
                   created_at, updated_at
            from public.task_steps
            where task_id = p_task_id
            order by position, id
        ) x
    ), '[]'::jsonb);
end;
$$;

create or replace function public.mm_create_step(
    p_device_token text,
    p_task_id bigint,
    p_title text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_id bigint;
begin
    perform public.mm_require_device(p_device_token);
    insert into public.task_steps(task_id, title, position)
    values (
        p_task_id,
        left(trim(p_title), 200),
        coalesce((select max(position) + 1 from public.task_steps
                  where task_id = p_task_id), 0)
    )
    returning id into v_id;
    update public.tasks set updated_at = now() where id = p_task_id;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

create or replace function public.mm_agent_create_step(
    p_member_id text,
    p_member_token text,
    p_task_id bigint,
    p_title text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_id bigint;
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    insert into public.task_steps(task_id, title, position)
    values (
        p_task_id,
        left(trim(p_title), 200),
        coalesce((select max(position) + 1 from public.task_steps
                  where task_id = p_task_id), 0)
    )
    returning id into v_id;
    update public.tasks set updated_at = now() where id = p_task_id;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

create or replace function public.mm_toggle_step(
    p_device_token text,
    p_id bigint,
    p_done boolean
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_member_id text := public.mm_require_device(p_device_token);
begin
    update public.task_steps
    set done = coalesce(p_done, false),
        done_by_member_id = case when coalesce(p_done, false)
                                 then v_member_id else null end,
        updated_at = now()
    where id = p_id;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_agent_toggle_step(
    p_member_id text,
    p_member_token text,
    p_id bigint,
    p_done boolean
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    update public.task_steps
    set done = coalesce(p_done, false),
        done_by_member_id = case when coalesce(p_done, false)
                                 then p_member_id else null end,
        updated_at = now()
    where id = p_id;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_delete_step(
    p_device_token text,
    p_id bigint
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_device(p_device_token);
    delete from public.task_steps where id = p_id;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_rotate_member_token(
    p_device_token text,
    p_member_id text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_token text := public.mm_new_token('mmagt_');
begin
    perform public.mm_require_device(p_device_token);
    update public.members
    set token_hash = public.mm_hash(v_token),
        token_created_at = now(),
        token_revoked_at = null,
        updated_at = now()
    where member_id = p_member_id and not is_owner;
    if not found then
        raise exception 'Anggota agent tidak ditemukan' using errcode = '22023';
    end if;
    return jsonb_build_object(
        'ok', true,
        'member_id', p_member_id,
        'token', v_token
    );
end;
$$;

create or replace function public.mm_agent_heartbeat(
    p_member_id text,
    p_member_token text,
    p_status_text text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    update public.member_status
    set status_text = left(coalesce(p_status_text, ''), 240),
        last_active_at = now(),
        updated_at = now()
    where member_id = p_member_id;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.mm_upsert_agent(
    p_device_token text,
    p_member_id text,
    p_display_name text,
    p_role text,
    p_color_hex text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_owner_id text := public.mm_require_device(p_device_token);
    v_member_id text := lower(trim(coalesce(p_member_id, '')));
    v_display_name text := left(coalesce(nullif(trim(p_display_name), ''), v_member_id), 120);
    v_token text := public.mm_new_token('mmagt_');
begin
    if v_member_id !~ '^[a-z0-9][a-z0-9_-]*$' then
        raise exception 'ID anggota agent tidak valid' using errcode = '22023';
    end if;
    if v_member_id = v_owner_id or exists (
        select 1 from public.members
        where member_id = v_member_id and is_owner
    ) then
        raise exception 'ID anggota agent tidak boleh sama dengan Owner'
            using errcode = '22023';
    end if;

    insert into public.members(
        member_id, display_name, role, color_hex, is_owner,
        token_hash, token_created_at, token_revoked_at
    ) values (
        v_member_id,
        v_display_name,
        left(coalesce(nullif(trim(p_role), ''), 'Agent'), 80),
        case when coalesce(p_color_hex, '') ~ '^#[0-9A-Fa-f]{6}$'
             then p_color_hex else '#64748B' end,
        false,
        public.mm_hash(v_token),
        now(),
        null
    )
    on conflict (member_id) do update
    set display_name = excluded.display_name,
        role = excluded.role,
        color_hex = excluded.color_hex,
        is_owner = false,
        token_hash = excluded.token_hash,
        token_created_at = now(),
        token_revoked_at = null,
        updated_at = now();

    return jsonb_build_object(
        'ok', true,
        'member_id', v_member_id,
        'display_name', v_display_name,
        'token', v_token
    );
end;
$$;


create or replace function public.mm_agent_create_approval(
    p_member_id text,
    p_member_token text,
    p_action text,
    p_detail text default '',
    p_reason text default '',
    p_impact text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_id bigint;
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    if char_length(trim(coalesce(p_action, ''))) not between 1 and 240 then
        raise exception 'Tindakan harus 1-240 karakter' using errcode = '22023';
    end if;
    insert into public.approvals(requester_member_id, action, detail, reason, impact)
    values (
        p_member_id,
        left(trim(p_action), 240),
        left(coalesce(p_detail, ''), 2000),
        left(coalesce(p_reason, ''), 2000),
        left(coalesce(p_impact, ''), 2000)
    )
    returning id into v_id;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

create or replace function public.mm_agent_approvals(
    p_member_id text,
    p_member_token text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    return coalesce((
        select jsonb_agg(row_to_json(x)::jsonb order by x.id desc)
        from (
            select id, requester_member_id, action, detail, reason, impact, status,
                   note, decided_by_member_id, created_at, decided_at
            from public.approvals
            where requester_member_id = p_member_id
            order by id desc
        ) x
    ), '[]'::jsonb);
end;
$$;

create or replace function public.mm_approvals(p_device_token text)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_device(p_device_token);
    return coalesce((
        select jsonb_agg(row_to_json(x)::jsonb order by x.id desc)
        from (
            select id, requester_member_id, action, detail, reason, impact, status,
                   note, decided_by_member_id, created_at, decided_at
            from public.approvals
            order by id desc
        ) x
    ), '[]'::jsonb);
end;
$$;

create or replace function public.mm_decide_approval(
    p_device_token text,
    p_id bigint,
    p_decision text,
    p_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_member_id text := public.mm_require_device(p_device_token);
begin
    if p_decision not in ('approved', 'rejected') then
        raise exception 'Keputusan tidak valid' using errcode = '22023';
    end if;
    update public.approvals
    set status = p_decision,
        note = left(coalesce(p_note, ''), 2000),
        decided_by_member_id = v_member_id,
        decided_at = now()
    where id = p_id and status = 'pending';
    if not found then
        raise exception 'Permintaan tidak ditemukan atau sudah diputuskan'
            using errcode = '22023';
    end if;
    return jsonb_build_object('ok', true);
end;
$$;


create or replace function public.mm_agent_create_choice_set(
    p_member_id text,
    p_member_token text,
    p_title text,
    p_description text default '',
    p_options jsonb default '[]'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_id bigint;
    v_option jsonb;
    v_position integer := 0;
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    if char_length(trim(coalesce(p_title, ''))) not between 1 and 240 then
        raise exception 'Judul pilihan harus 1-240 karakter' using errcode = '22023';
    end if;
    if coalesce(jsonb_array_length(coalesce(p_options, '[]'::jsonb)), 0) < 2 then
        raise exception 'Set pilihan butuh minimal 2 opsi' using errcode = '22023';
    end if;
    insert into public.choice_sets(requester_member_id, title, description)
    values (
        p_member_id,
        left(trim(p_title), 240),
        left(coalesce(p_description, ''), 2000)
    )
    returning id into v_id;
    for v_option in
        select value from jsonb_array_elements(coalesce(p_options, '[]'::jsonb))
    loop
        if char_length(trim(coalesce(v_option->>'label', ''))) between 1 and 240 then
            insert into public.choice_options(set_id, label, detail, pros, cons, position)
            values (
                v_id,
                left(trim(v_option->>'label'), 240),
                left(coalesce(v_option->>'detail', ''), 2000),
                left(coalesce(v_option->>'pros', ''), 1000),
                left(coalesce(v_option->>'cons', ''), 1000),
                v_position
            );
            v_position := v_position + 1;
        end if;
    end loop;
    if v_position < 2 then
        raise exception 'Set pilihan butuh minimal 2 opsi valid' using errcode = '22023';
    end if;
    return jsonb_build_object('ok', true, 'id', v_id);
end;
$$;

create or replace function public.mm_agent_choice_sets(
    p_member_id text,
    p_member_token text
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_member(p_member_id, p_member_token);
    return coalesce((
        select jsonb_agg(jsonb_build_object(
            'id', cs.id,
            'requester_member_id', cs.requester_member_id,
            'title', cs.title,
            'description', cs.description,
            'status', cs.status,
            'decided_option_id', cs.decided_option_id,
            'decided_by_member_id', cs.decided_by_member_id,
            'created_at', cs.created_at,
            'decided_at', cs.decided_at,
            'options', coalesce((
                select jsonb_agg(row_to_json(o)::jsonb order by o.position, o.id)
                from (
                    select id, set_id, label, detail, pros, cons, position
                    from public.choice_options
                    where set_id = cs.id
                ) o
            ), '[]'::jsonb)
        ) order by cs.id desc)
        from public.choice_sets cs
        where cs.requester_member_id = p_member_id
    ), '[]'::jsonb);
end;
$$;

create or replace function public.mm_choice_sets(p_device_token text)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    perform public.mm_require_device(p_device_token);
    return coalesce((
        select jsonb_agg(jsonb_build_object(
            'id', cs.id,
            'requester_member_id', cs.requester_member_id,
            'title', cs.title,
            'description', cs.description,
            'status', cs.status,
            'decided_option_id', cs.decided_option_id,
            'decided_by_member_id', cs.decided_by_member_id,
            'created_at', cs.created_at,
            'decided_at', cs.decided_at,
            'options', coalesce((
                select jsonb_agg(row_to_json(o)::jsonb order by o.position, o.id)
                from (
                    select id, set_id, label, detail, pros, cons, position
                    from public.choice_options
                    where set_id = cs.id
                ) o
            ), '[]'::jsonb)
        ) order by cs.id desc)
        from public.choice_sets cs
    ), '[]'::jsonb);
end;
$$;

create or replace function public.mm_decide_choice(
    p_device_token text,
    p_set_id bigint,
    p_option_id bigint
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_member_id text := public.mm_require_device(p_device_token);
begin
    if not exists (
        select 1 from public.choice_options
        where id = p_option_id and set_id = p_set_id
    ) then
        raise exception 'Opsi tidak ditemukan pada set pilihan ini' using errcode = '22023';
    end if;
    update public.choice_sets
    set status = 'decided',
        decided_option_id = p_option_id,
        decided_by_member_id = v_member_id,
        decided_at = now()
    where id = p_set_id and status = 'pending';
    if not found then
        raise exception 'Set pilihan tidak ditemukan atau sudah diputuskan'
            using errcode = '22023';
    end if;
    return jsonb_build_object('ok', true);
end;
$$;

revoke all on function public.mm_hash(text) from public, anon, authenticated;
revoke all on function public.mm_new_token(text) from public, anon, authenticated;
revoke all on function public.mm_require_device(text) from public, anon, authenticated;
revoke all on function public.mm_require_member(text, text) from public, anon, authenticated;
revoke all on function public.mm_members_json() from public, anon, authenticated;

grant execute on function public.mm_bootstrap(text, text, text, text, jsonb) to anon, authenticated;
grant execute on function public.mm_snapshot(text, bigint, integer) to anon, authenticated;
grant execute on function public.mm_agent_snapshot(text, text, bigint, integer) to anon, authenticated;
grant execute on function public.mm_send_message(text, text, text, bigint, text, text) to anon, authenticated;
grant execute on function public.mm_agent_send_message(text, text, text, text, bigint, text, text) to anon, authenticated;
grant execute on function public.mm_retract_message(text, bigint) to anon, authenticated;
grant execute on function public.mm_tasks(text) to anon, authenticated;
grant execute on function public.mm_agent_tasks(text, text) to anon, authenticated;
grant execute on function public.mm_create_task(text, text, text, text) to anon, authenticated;
grant execute on function public.mm_agent_create_task(text, text, text, text, text) to anon, authenticated;
grant execute on function public.mm_update_task_status(text, bigint, text) to anon, authenticated;
grant execute on function public.mm_agent_update_task_status(text, text, bigint, text) to anon, authenticated;
grant execute on function public.mm_delete_task(text, bigint) to anon, authenticated;
grant execute on function public.mm_steps(text, bigint) to anon, authenticated;
grant execute on function public.mm_create_step(text, bigint, text) to anon, authenticated;
grant execute on function public.mm_agent_create_step(text, text, bigint, text) to anon, authenticated;
grant execute on function public.mm_toggle_step(text, bigint, boolean) to anon, authenticated;
grant execute on function public.mm_agent_toggle_step(text, text, bigint, boolean) to anon, authenticated;
grant execute on function public.mm_delete_step(text, bigint) to anon, authenticated;
grant execute on function public.mm_rotate_member_token(text, text) to anon, authenticated;
grant execute on function public.mm_agent_heartbeat(text, text, text) to anon, authenticated;
grant execute on function public.mm_upsert_agent(text, text, text, text, text) to anon, authenticated;

grant execute on function public.mm_agent_approvals(text, text) to anon, authenticated;
grant execute on function public.mm_approvals(text) to anon, authenticated;
grant execute on function public.mm_decide_approval(text, bigint, text, text) to anon, authenticated;
grant execute on function public.mm_agent_create_approval(text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.mm_agent_create_choice_set(text, text, text, text, jsonb) to anon, authenticated;
grant execute on function public.mm_agent_choice_sets(text, text) to anon, authenticated;
grant execute on function public.mm_choice_sets(text) to anon, authenticated;
grant execute on function public.mm_decide_choice(text, bigint, bigint) to anon, authenticated;



select 'Muse Multi RH Tech SQL-only backend siap. Kembali ke aplikasi lalu tekan Selesaikan penyiapan.' as hasil;
