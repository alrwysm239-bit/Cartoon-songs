-- Incremental Migration v5 (Additive Only - Does NOT delete existing data)
-- Ensures audio_url, audio_storage_path, lyrics, synced_lyrics exist, keeps youtube_id optional,
-- and ensures the 'nasheed-audio' Storage bucket supports audio + cover images with public read and admin-only write/delete.

-- 1. Keep youtube_id optional for non-YouTube nasheeds
alter table public.songs
  alter column youtube_id drop not null,
  alter column youtube_id set default '';

-- 2. Ensure audio and lyrics columns exist (non-destructive)
alter table public.songs
  add column if not exists audio_url text,
  add column if not exists audio_storage_path text,
  add column if not exists lyrics text,
  add column if not exists synced_lyrics jsonb;

-- 3. Storage bucket for Audio Nasheeds & Cover Images
--    Public read for everyone; Upload / Update / Delete for admins only
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'nasheed-audio',
  'nasheed-audio',
  true,
  52428800,
  array[
    'audio/mpeg', 'audio/mp3', 'audio/mp4', 'audio/aac', 'audio/ogg', 'audio/wav', 'audio/x-m4a', 'audio/webm',
    'image/jpeg', 'image/png', 'image/webp'
  ]
)
on conflict (id) do update
  set public = true,
      file_size_limit = 52428800,
      allowed_mime_types = array[
        'audio/mpeg', 'audio/mp3', 'audio/mp4', 'audio/aac', 'audio/ogg', 'audio/wav', 'audio/x-m4a', 'audio/webm',
        'image/jpeg', 'image/png', 'image/webp'
      ];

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
