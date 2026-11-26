-- Owner follows the walker's exact point while that walk job is live.
-- Owner commits the walk total plus a 2 AZN no-show cover (not a licensed insurance policy).
-- Listings and broadcasts accept the same city list as the clients.

alter table public.walk_listings drop constraint if exists walk_listings_city_check;
alter table public.walk_listings add constraint walk_listings_city_check
  check (city in ('Bakı', 'Sumqayıt', 'Abşeron', 'Gəncə', 'Mingəçevir', 'Şəki', 'Quba', 'Lənkəran', 'Şirvan', 'Naxçıvan'));

alter table private.admin_broadcasts drop constraint if exists admin_broadcasts_city_check;
alter table private.admin_broadcasts add constraint admin_broadcasts_city_check
  check (city is null or city in ('Bakı', 'Sumqayıt', 'Abşeron', 'Gəncə', 'Mingəçevir', 'Şəki', 'Quba', 'Lənkəran', 'Şirvan', 'Naxçıvan'));

create or replace function private.admin_broadcast(p_title text, p_body text, p_audience text, p_city text)
returns integer
language plpgsql
security definer
set search_path to ''
as $$
declare
  v_title text := btrim(coalesce(p_title, ''));
  v_body text := btrim(coalesce(p_body, ''));
  v_city text := nullif(btrim(coalesce(p_city, '')), '');
  v_count integer;
  v_id uuid;
begin
  if not private.is_admin() then raise exception 'FORBIDDEN'; end if;
  if length(v_title) not between 1 and 80 or length(v_body) not between 1 and 500 then
    raise exception 'BROADCAST_TEXT';
  end if;
  if p_audience not in ('all', 'owners', 'sitters') then raise exception 'BROADCAST_AUDIENCE'; end if;
  if v_city is not null and v_city not in ('Bakı', 'Sumqayıt', 'Abşeron', 'Gəncə', 'Mingəçevir', 'Şəki', 'Quba', 'Lənkəran', 'Şirvan', 'Naxçıvan') then
    raise exception 'BROADCAST_AUDIENCE';
  end if;
  if (select count(*) from private.admin_broadcasts where created_at > now() - interval '1 hour') >= 10 then
    raise exception 'BROADCAST_RATE';
  end if;
  insert into public.notifications (user_id, title, body)
  select t, v_title, v_body from private.broadcast_targets(p_audience, v_city) t;
  get diagnostics v_count = row_count;
  insert into private.admin_broadcasts (actor_id, title, body, audience, city, recipients)
  values (auth.uid(), v_title, v_body, p_audience, v_city, v_count)
  returning id into v_id;
  insert into private.admin_audit (actor_id, action, target_id, value, note)
  values (auth.uid(), 'broadcast', v_id, p_audience || coalesce(':' || v_city, ''), v_title);
  return v_count;
end;
$$;

create or replace function private.owner_walk_live(p_listing uuid)
returns table (latitude float8, longitude float8, updated_at timestamptz)
language plpgsql
stable
security definer
set search_path to ''
as $$
begin
  if auth.uid() is null then raise exception 'FORBIDDEN'; end if;
  return query
  select l.latitude::float8, l.longitude::float8, l.updated_at
    from public.walk_listings wl
    join public.walk_sessions w
      on w.walk_listing_id = wl.id and w.user_id = wl.walker_id
    join private.walk_locations l on l.session_id = w.id
   where wl.id = p_listing
     and wl.owner_id = auth.uid()
     and w.status = 'active'
     and w.expires_at > now();
end;
$$;

revoke all on function private.owner_walk_live(uuid) from public, anon;
grant execute on function private.owner_walk_live(uuid) to authenticated;

create or replace function public.owner_walk_live(p_listing uuid)
returns table (latitude float8, longitude float8, updated_at timestamptz)
language sql stable security invoker set search_path to ''
as $$ select * from private.owner_walk_live(p_listing); $$;

revoke all on function public.owner_walk_live(uuid) from public, anon;
grant execute on function public.owner_walk_live(uuid) to authenticated;

create table public.walk_covers (
  id uuid primary key default gen_random_uuid(),
  listing_id uuid not null unique references public.walk_listings(id) on delete cascade,
  owner_id uuid not null references public.profiles(id) on delete cascade,
  method text not null check (method in ('m10', 'card')),
  walk_total numeric(8, 2) not null check (walk_total > 0),
  cover_fee numeric(8, 2) not null check (cover_fee = 2.00),
  status text not null default 'pending' check (status in ('pending', 'received', 'refunded')),
  created_at timestamptz not null default now()
);

alter table public.walk_covers enable row level security;
revoke all on public.walk_covers from public, anon, authenticated;
grant select on public.walk_covers to authenticated;

create policy walk_covers_owner_read on public.walk_covers
  for select to authenticated
  using (owner_id = (select auth.uid()));

create or replace function private.request_walk_cover(p_listing uuid, p_method text)
returns uuid
language plpgsql
security definer
set search_path to ''
as $$
declare
  v_total numeric(8, 2);
  v_id uuid;
begin
  if auth.uid() is null then raise exception 'FORBIDDEN'; end if;
  if p_method not in ('m10', 'card') then raise exception 'METHOD'; end if;
  select round(coalesce(w.agreed_price_per_hour, w.price_per_hour) * w.duration_minutes / 60.0, 2)
    into v_total
    from public.walk_listings w
   where w.id = p_listing and w.owner_id = auth.uid() and w.status = 'assigned';
  if v_total is null or v_total <= 0 then raise exception 'FORBIDDEN'; end if;
  insert into public.walk_covers (listing_id, owner_id, method, walk_total, cover_fee)
  values (p_listing, auth.uid(), p_method, v_total, 2.00)
  on conflict (listing_id) do nothing
  returning id into v_id;
  if v_id is null then raise exception 'COVER_EXISTS'; end if;
  return v_id;
end;
$$;

create or replace function public.request_walk_cover(p_listing uuid, p_method text)
returns uuid language sql security invoker set search_path to ''
as $$ select private.request_walk_cover(p_listing, p_method); $$;

revoke all on function private.request_walk_cover(uuid, text) from public, anon;
revoke all on function public.request_walk_cover(uuid, text) from public, anon;
grant execute on function private.request_walk_cover(uuid, text) to authenticated;
grant execute on function public.request_walk_cover(uuid, text) to authenticated;

create or replace function private.admin_walk_covers()
returns table (
  id uuid, listing_id uuid, pet_name text, walk_total numeric, cover_fee numeric, method text, status text)
language plpgsql stable security definer set search_path to ''
as $$
begin
  if not private.is_admin() then raise exception 'FORBIDDEN'; end if;
  return query
  select c.id, c.listing_id, w.pet_name, c.walk_total, c.cover_fee, c.method, c.status
    from public.walk_covers c
    join public.walk_listings w on w.id = c.listing_id
   where c.status = 'pending'
   order by c.created_at;
end;
$$;

create or replace function public.admin_walk_covers()
returns table (
  id uuid, listing_id uuid, pet_name text, walk_total numeric, cover_fee numeric, method text, status text)
language sql stable security invoker set search_path to ''
as $$ select * from private.admin_walk_covers(); $$;

create or replace function private.admin_receive_walk_cover(p_id uuid)
returns void
language plpgsql security definer set search_path to ''
as $$
begin
  if not private.is_admin() then raise exception 'FORBIDDEN'; end if;
  update public.walk_covers set status = 'received' where id = p_id and status = 'pending';
  if not found then raise exception 'COVER_CLOSED'; end if;
end;
$$;

create or replace function public.admin_receive_walk_cover(p_id uuid)
returns void language plpgsql security invoker set search_path to ''
as $$ begin perform private.admin_receive_walk_cover(p_id); end; $$;

revoke all on function private.admin_walk_covers() from public, anon;
revoke all on function public.admin_walk_covers() from public, anon;
revoke all on function private.admin_receive_walk_cover(uuid) from public, anon;
revoke all on function public.admin_receive_walk_cover(uuid) from public, anon;
grant execute on function private.admin_walk_covers() to authenticated;
grant execute on function public.admin_walk_covers() to authenticated;
grant execute on function private.admin_receive_walk_cover(uuid) to authenticated;
grant execute on function public.admin_receive_walk_cover(uuid) to authenticated;
