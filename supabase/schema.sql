create table public.categories (
  id uuid primary key default gen_random_uuid(),
  name text not null unique,
  color text,
  sort_order int not null default 0
);

create table public.songs (
  id uuid primary key default gen_random_uuid(),
  category_id uuid references public.categories(id) on delete set null,
  title text not null,
  youtube_id text not null,
  thumbnail_url text,
  keywords text,
  source_permission text,
  no_music boolean not null default false,
  published boolean not null default false,
  featured boolean not null default false,
  sort_order int not null default 0,
  created_at timestamptz not null default now(),
  check (not published or no_music)
);

create table public.reports (
  id uuid primary key default gen_random_uuid(),
  song_id uuid references public.songs(id) on delete cascade,
  reason text not null check (char_length(reason) <= 500),
  created_at timestamptz not null default now()
);

create table public.admins (
  user_id uuid primary key references auth.users(id) on delete cascade
);

create function public.is_admin() returns boolean
language sql stable security definer set search_path = '' as $$
  select exists (select 1 from public.admins where user_id = auth.uid())
$$;

alter table public.categories enable row level security;
alter table public.songs enable row level security;
alter table public.reports enable row level security;
alter table public.admins enable row level security;

create policy "read categories" on public.categories
  for select using (true);

create policy "admin categories" on public.categories
  for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

create policy "read songs" on public.songs
  for select using (published);

create policy "admin songs" on public.songs
  for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

create policy "send report" on public.reports
  for insert to anon, authenticated with check (true);

create policy "admin reports" on public.reports
  for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

create policy "own admin row" on public.admins
  for select to authenticated using (user_id = auth.uid());

grant select on public.categories, public.songs to anon;
grant insert on public.reports to anon;
grant select, insert, update, delete
  on public.categories, public.songs, public.reports to authenticated;
grant select on public.admins to authenticated;

insert into public.categories (name, sort_order) values
  ('سبيستون', 1), ('MBC 3', 2), ('كرتون نيتورك', 3), ('سبيس باور', 4);
