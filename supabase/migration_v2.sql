-- Incremental Migration v2 (Safe & Additive Only - Does NOT delete existing data)

-- 1. Anonymous aggregate play counter on songs (zero personal data)
alter table public.songs
  add column if not exists play_count int not null default 0;

create or replace function public.increment_song_play(p_song_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  update public.songs
  set play_count = play_count + 1
  where id = p_song_id and published = true;
end;
$$;

grant execute on function public.increment_song_play(uuid) to anon, authenticated;

-- 2. In-app announcements with expiration date (Admin managed, non-commercial)
create table if not exists public.announcements (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  message text not null,
  expires_at timestamptz not null,
  active boolean not null default true,
  created_at timestamptz not null default now()
);

alter table public.announcements enable row level security;

drop policy if exists "read active announcements" on public.announcements;
create policy "read active announcements" on public.announcements
  for select using (active and expires_at > now());

drop policy if exists "admin announcements" on public.announcements;
create policy "admin announcements" on public.announcements
  for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

grant select on public.announcements to anon;
grant select, insert, update, delete on public.announcements to authenticated;
