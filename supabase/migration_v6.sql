-- Incremental Migration v6 (Additive Only - Does NOT delete existing data)
-- Adds the "أناشيد بدون إنترنت" category safely without duplicating or deleting any rows,
-- and idempotently ensures audio/lyrics columns remain available with youtube_id optional.

-- 1. Keep youtube_id optional for uploaded audio nasheeds
alter table public.songs
  alter column youtube_id drop not null,
  alter column youtube_id set default '';

-- 2. Ensure audio and lyrics columns exist (additive only)
alter table public.songs
  add column if not exists audio_url text,
  add column if not exists audio_storage_path text,
  add column if not exists lyrics text,
  add column if not exists synced_lyrics jsonb;

-- 3. Add the "أناشيد بدون إنترنت" category without modifying or deleting existing categories
insert into public.categories (name, color, sort_order)
select
  'أناشيد بدون إنترنت',
  '#4CD97B',
  coalesce(max(sort_order), 0) + 1
from public.categories
where not exists (
  select 1 from public.categories where name = 'أناشيد بدون إنترنت'
);
