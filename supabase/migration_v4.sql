-- Incremental Migration v4 (Additive Only - Does NOT delete existing data)
-- Adds SoundCloud support (source, track_url) and keeps youtube_id optional for non-YouTube tracks.
-- Note: Bulk MP3 uploads reuse the existing 'nasheed-audio' Storage bucket and policies from migration_v3.sql.

-- 1. Ensure youtube_id stays optional (nullable with empty default) for non-YouTube rows
alter table public.songs
  alter column youtube_id drop not null,
  alter column youtube_id set default '';

-- 2. Add source and track_url columns without modifying or deleting existing data
alter table public.songs
  add column if not exists source text not null default 'youtube',
  add column if not exists track_url text;

-- 3. Align source for previously uploaded audio rows (non-destructive)
update public.songs
set source = 'audio'
where media_type = 'audio'
  and source = 'youtube';

-- 4. Widen media_type/source/requirements checks to support 'soundcloud'
-- (Replaces CHECK constraints only; never deletes or modifies table data)
alter table public.songs drop constraint if exists songs_media_type_check;
alter table public.songs
  add constraint songs_media_type_check
  check (media_type in ('youtube', 'audio', 'soundcloud')) not valid;

alter table public.songs drop constraint if exists songs_source_check;
alter table public.songs
  add constraint songs_source_check
  check (source in ('youtube', 'audio', 'soundcloud')) not valid;

alter table public.songs drop constraint if exists songs_media_requirements_check;
alter table public.songs
  add constraint songs_media_requirements_check
  check (
    (media_type = 'youtube' and youtube_id is not null and btrim(youtube_id) <> '')
    or
    (media_type = 'audio' and audio_url is not null and btrim(audio_url) <> '' and source_permission is not null and btrim(source_permission) <> '')
    or
    (media_type = 'soundcloud' and track_url is not null and btrim(track_url) <> '' and track_url ~* '^https?://(www\.|m\.|on\.)?(soundcloud\.com|snd\.sc)/')
  ) not valid;
