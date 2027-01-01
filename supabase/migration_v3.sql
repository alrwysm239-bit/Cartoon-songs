-- Incremental Migration v3 (Additive Only - Does NOT delete existing data)

-- 1. Support audio nasheeds (Supabase Storage), mandatory source_permission for audio, and lyrics
alter table public.songs
  alter column youtube_id drop not null,
  alter column youtube_id set default '';

alter table public.songs
  add column if not exists media_type text not null default 'youtube',
  add column if not exists audio_url text,
  add column if not exists audio_storage_path text,
  add column if not exists lyrics text;

alter table public.songs drop constraint if exists songs_media_type_check;
alter table public.songs
  add constraint songs_media_type_check check (media_type in ('youtube', 'audio'));

alter table public.songs drop constraint if exists songs_media_requirements_check;
alter table public.songs
  add constraint songs_media_requirements_check check (
    (media_type = 'youtube' and youtube_id is not null and btrim(youtube_id) <> '')
    or
    (media_type = 'audio' and audio_url is not null and btrim(audio_url) <> '' and source_permission is not null and btrim(source_permission) <> '')
  );

-- 2. Song Suggestions table (anonymous or authenticated insert, admin read/delete)
create table if not exists public.suggestions (
  id uuid primary key default gen_random_uuid(),
  title text not null check (char_length(title) <= 150),
  notes text check (notes is null or char_length(notes) <= 500),
  created_at timestamptz not null default now()
);

alter table public.suggestions enable row level security;

drop policy if exists "send suggestion" on public.suggestions;
create policy "send suggestion" on public.suggestions
  for insert to anon, authenticated with check (true);

drop policy if exists "admin suggestions" on public.suggestions;
create policy "admin suggestions" on public.suggestions
  for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

grant insert on public.suggestions to anon;
grant select, insert, delete on public.suggestions to authenticated;

-- 3. Supabase Storage Bucket for Audio Nasheeds (Public Read, Admin Upload/Update/Delete Only)
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'nasheed-audio',
  'nasheed-audio',
  true,
  52428800,
  array['audio/mpeg', 'audio/mp3', 'audio/mp4', 'audio/aac', 'audio/ogg', 'audio/wav', 'audio/x-m4a', 'audio/webm']
)
on conflict (id) do update
  set public = true,
      file_size_limit = 52428800,
      allowed_mime_types = array['audio/mpeg', 'audio/mp3', 'audio/mp4', 'audio/aac', 'audio/ogg', 'audio/wav', 'audio/x-m4a', 'audio/webm'];

drop policy if exists "public read nasheed audio" on storage.objects;
create policy "public read nasheed audio" on storage.objects
  for select
  using (bucket_id = 'nasheed-audio');

drop policy if exists "admin insert nasheed audio" on storage.objects;
create policy "admin insert nasheed audio" on storage.objects
  for insert to authenticated
  with check (bucket_id = 'nasheed-audio' and public.is_admin());

drop policy if exists "admin update nasheed audio" on storage.objects;
create policy "admin update nasheed audio" on storage.objects
  for update to authenticated
  using (bucket_id = 'nasheed-audio' and public.is_admin())
  with check (bucket_id = 'nasheed-audio' and public.is_admin());

drop policy if exists "admin delete nasheed audio" on storage.objects;
create policy "admin delete nasheed audio" on storage.objects
  for delete to authenticated
  using (bucket_id = 'nasheed-audio' and public.is_admin());
