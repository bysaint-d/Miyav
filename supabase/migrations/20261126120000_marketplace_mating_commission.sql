-- Marketplace commission, mating listings, and extra business categories.
-- Additive. Existing bookings, places and adoption rows are kept.
-- Commission percentages are read from commission_rules. The seed row is the initial example only.

create table if not exists public.service_categories (
  code text primary key check (code in (
    'walking', 'sitting', 'grooming', 'training', 'transport', 'veterinary', 'hotel')),
  sort_order int not null,
  active boolean not null default true
);

insert into public.service_categories (code, sort_order) values
  ('walking', 1),
  ('sitting', 2),
  ('grooming', 3),
  ('training', 4),
  ('transport', 5),
  ('veterinary', 6),
  ('hotel', 7)
on conflict (code) do nothing;

alter table public.service_categories enable row level security;
drop policy if exists service_categories_read on public.service_categories;
create policy service_categories_read on public.service_categories
  for select to anon, authenticated using (active or (select private.is_admin()));
grant select on public.service_categories to anon, authenticated;

create table if not exists public.commission_rules (
  id uuid primary key default gen_random_uuid(),
  scope text not null check (scope in ('global', 'category', 'provider', 'promotion')),
  category text,
  provider_id uuid references public.profiles (id) on delete cascade,
  rate_bps integer not null check (rate_bps between 0 and 10000),
  fixed_fee numeric(12, 2) not null default 0 check (fixed_fee >= 0),
  active boolean not null default true,
  created_at timestamptz not null default now(),
  check (
    (scope = 'global' and category is null and provider_id is null)
    or (scope = 'category' and category is not null and provider_id is null)
    or (scope = 'provider' and provider_id is not null)
    or (scope = 'promotion' and category is not null)
  )
);

create unique index if not exists commission_one_active_global
  on public.commission_rules (scope) where scope = 'global' and active;

insert into public.commission_rules (scope, rate_bps, fixed_fee)
select 'global', 1000, 0
where not exists (select 1 from public.commission_rules where scope = 'global' and active);

alter table public.commission_rules enable row level security;
drop policy if exists commission_rules_read on public.commission_rules;
create policy commission_rules_read on public.commission_rules
  for select to anon, authenticated using (active or (select private.is_admin()));
grant select on public.commission_rules to anon, authenticated;

create or replace function public.admin_set_commission(p_rate_bps integer, p_fixed_fee numeric)
returns void
language plpgsql
security definer
set search_path to ''
as $$
begin
  if not private.is_admin() then
    raise exception 'FORBIDDEN';
  end if;
  if p_rate_bps is null or p_rate_bps < 0 or p_rate_bps > 10000 or p_fixed_fee is null or p_fixed_fee < 0 then
    raise exception 'INVALID';
  end if;
  update public.commission_rules set active = false
   where scope = 'global' and active;
  insert into public.commission_rules (scope, rate_bps, fixed_fee)
  values ('global', p_rate_bps, p_fixed_fee);
end;
$$;

revoke all on function public.admin_set_commission(integer, numeric) from public, anon;
grant execute on function public.admin_set_commission(integer, numeric) to authenticated;

do $$
declare r record;
begin
  if to_regclass('public.places') is null then
    return;
  end if;
  for r in
    select con.conname
    from pg_constraint con
    join pg_class rel on rel.oid = con.conrelid
    join pg_namespace nsp on nsp.oid = rel.relnamespace
    where nsp.nspname = 'public' and rel.relname = 'places' and con.contype = 'c'
      and pg_get_constraintdef(con.oid) ilike '%kind%'
  loop
    execute format('alter table public.places drop constraint %I', r.conname);
  end loop;
end $$;

alter table public.places
  drop constraint if exists places_kind_check;
alter table public.places
  add constraint places_kind_check check (kind in (
    'vet', 'pet_shop', 'grooming', 'hotel', 'hospital', 'pharmacy', 'training', 'transport'));

create table if not exists public.business_hours (
  place_id uuid not null references public.places (id) on delete cascade,
  weekday int not null check (weekday between 0 and 6),
  opens time,
  closes time,
  closed boolean not null default false,
  primary key (place_id, weekday)
);

alter table public.business_hours enable row level security;
drop policy if exists business_hours_read on public.business_hours;
create policy business_hours_read on public.business_hours
  for select to anon, authenticated using (
    exists (select 1 from public.places p where p.id = place_id and (p.active or (select private.is_admin())))
  );
drop policy if exists business_hours_admin on public.business_hours;
create policy business_hours_admin on public.business_hours
  for all to authenticated using ((select private.is_admin())) with check ((select private.is_admin()));
grant select on public.business_hours to anon, authenticated;
grant insert, update, delete on public.business_hours to authenticated;

create table if not exists public.mating_listings (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  pet_name text not null check (length(btrim(pet_name)) between 1 and 80),
  breed text not null check (length(btrim(breed)) between 1 and 80),
  species text not null check (species in ('dog', 'cat', 'bird', 'other')),
  age_months int not null check (age_months between 0 and 360),
  sex text not null check (sex in ('male', 'female')),
  weight_kg numeric(5, 2) not null check (weight_kg > 0 and weight_kg <= 200),
  city text not null check (length(btrim(city)) between 1 and 40),
  latitude numeric(9, 6) check (latitude is null or latitude between 38 and 42),
  longitude numeric(9, 6) check (longitude is null or longitude between 44 and 51),
  health_notes text not null default '' check (length(health_notes) <= 1000),
  vaccination_notes text not null default '' check (length(vaccination_notes) <= 1000),
  pedigree_notes text not null default '' check (length(pedigree_notes) <= 1000),
  description text not null check (length(btrim(description)) between 10 and 2000),
  available boolean not null default true,
  photo_paths text[] not null check (cardinality(photo_paths) between 1 and 5),
  created_at timestamptz not null default now()
);

comment on column public.mating_listings.health_notes is
  'Owner-supplied text. Not a certified veterinary record.';

create index if not exists mating_listings_available_idx
  on public.mating_listings (species, city) where available;

alter table public.mating_listings enable row level security;
drop policy if exists mating_listings_read on public.mating_listings;
create policy mating_listings_read on public.mating_listings
  for select to anon, authenticated
  using (available or owner_id = (select auth.uid()) or (select private.is_admin()));
drop policy if exists mating_listings_insert on public.mating_listings;
create policy mating_listings_insert on public.mating_listings
  for insert to authenticated
  with check (owner_id = (select auth.uid()) and (select private.is_active()));
drop policy if exists mating_listings_update on public.mating_listings;
create policy mating_listings_update on public.mating_listings
  for update to authenticated
  using (owner_id = (select auth.uid()) or (select private.is_admin()))
  with check (owner_id = (select auth.uid()) or (select private.is_admin()));
grant select on public.mating_listings to anon, authenticated;
grant insert, update on public.mating_listings to authenticated;

create table if not exists public.mating_requests (
  id uuid primary key default gen_random_uuid(),
  listing_id uuid not null references public.mating_listings (id) on delete cascade,
  requester_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  message text not null default '' check (length(message) <= 1000),
  status text not null default 'pending' check (status in ('pending', 'accepted', 'rejected', 'cancelled')),
  created_at timestamptz not null default now(),
  unique (listing_id, requester_id)
);

alter table public.mating_requests enable row level security;
drop policy if exists mating_requests_read on public.mating_requests;
create policy mating_requests_read on public.mating_requests
  for select to authenticated using (
    requester_id = (select auth.uid())
    or exists (select 1 from public.mating_listings l where l.id = listing_id and l.owner_id = (select auth.uid()))
    or (select private.is_admin())
  );
drop policy if exists mating_requests_insert on public.mating_requests;
create policy mating_requests_insert on public.mating_requests
  for insert to authenticated with check (
    requester_id = (select auth.uid())
    and exists (select 1 from public.mating_listings l where l.id = listing_id and l.owner_id <> (select auth.uid()) and l.available)
  );
grant select, insert on public.mating_requests to authenticated;

create or replace function private.mating_request_guard()
returns trigger
language plpgsql
security definer
set search_path to ''
as $$
declare v_owner uuid;
begin
  if tg_op <> 'UPDATE' or new.status is not distinct from old.status then
    return new;
  end if;
  select owner_id into v_owner from public.mating_listings where id = old.listing_id;
  if new.status = 'cancelled' and old.status = 'pending' and old.requester_id = auth.uid() then
    return new;
  end if;
  if new.status in ('accepted', 'rejected') and old.status = 'pending'
     and (v_owner = auth.uid() or private.is_admin()) then
    return new;
  end if;
  raise exception 'INVALID_TRANSITION';
end;
$$;

drop trigger if exists mating_requests_guard on public.mating_requests;
create trigger mating_requests_guard before update on public.mating_requests
  for each row execute function private.mating_request_guard();

create table if not exists public.mating_reports (
  id uuid primary key default gen_random_uuid(),
  listing_id uuid not null references public.mating_listings (id) on delete cascade,
  reporter_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  reason text not null check (length(btrim(reason)) between 5 and 500),
  created_at timestamptz not null default now(),
  unique (listing_id, reporter_id)
);

alter table public.mating_reports enable row level security;
drop policy if exists mating_reports_insert on public.mating_reports;
create policy mating_reports_insert on public.mating_reports
  for insert to authenticated with check (reporter_id = (select auth.uid()));
drop policy if exists mating_reports_admin on public.mating_reports;
create policy mating_reports_admin on public.mating_reports
  for select to authenticated using ((select private.is_admin()));
grant insert, select on public.mating_reports to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('mating', 'mating', true, 2097152, array['image/jpeg'])
on conflict (id) do nothing;

drop policy if exists mating_photo_insert on storage.objects;
create policy mating_photo_insert on storage.objects for insert to authenticated
  with check (bucket_id = 'mating'
    and split_part(name, '/', 1) = (select auth.uid())::text
    and (select private.is_active())
    and name ~ '^[a-f0-9-]{36}/[a-f0-9-]{36}[.]jpg$');

do $$
begin
  if to_regclass('public.bookings') is null then
    raise notice 'bookings table is not in this database; marketplace payment columns were skipped';
    return;
  end if;
  execute 'alter table public.bookings add column if not exists flow text not null default ''legacy''';
  execute 'alter table public.bookings add column if not exists commission_bps integer';
  execute 'alter table public.bookings add column if not exists fixed_fee numeric(12,2) not null default 0';
  execute 'alter table public.bookings add column if not exists platform_fee numeric(12,2)';
  execute 'alter table public.bookings add column if not exists provider_net numeric(12,2)';
  execute 'alter table public.bookings add column if not exists rate_source text';
end $$;

create table if not exists public.booking_events (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid not null,
  actor_id uuid,
  from_status text,
  to_status text not null,
  note text,
  created_at timestamptz not null default now()
);

create table if not exists public.payments (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid,
  payer_id uuid,
  amount numeric(12, 2) not null check (amount > 0),
  currency text not null default 'AZN',
  provider text not null default 'test' check (provider = 'test'),
  environment text not null default 'test' check (environment = 'test'),
  status text not null check (status in ('pending', 'succeeded', 'failed', 'refunded')),
  created_at timestamptz not null default now()
);

comment on table public.payments is
  'Test-environment ledger only. A succeeded row is a simulator record, not a card charge.';

create table if not exists public.transactions (
  id uuid primary key default gen_random_uuid(),
  payment_id uuid references public.payments (id),
  booking_id uuid,
  kind text not null check (kind in ('charge', 'commission', 'provider_credit', 'refund')),
  amount numeric(12, 2) not null,
  currency text not null default 'AZN',
  created_at timestamptz not null default now()
);

create table if not exists public.provider_payouts (
  id uuid primary key default gen_random_uuid(),
  provider_id uuid,
  booking_id uuid,
  amount numeric(12, 2) not null check (amount >= 0),
  status text not null default 'pending' check (status in ('pending', 'paid', 'cancelled')),
  created_at timestamptz not null default now()
);

alter table public.booking_events enable row level security;
alter table public.payments enable row level security;
alter table public.transactions enable row level security;
alter table public.provider_payouts enable row level security;

drop policy if exists booking_events_admin on public.booking_events;
create policy booking_events_admin on public.booking_events
  for select to authenticated using ((select private.is_admin()));
drop policy if exists payments_parties on public.payments;
create policy payments_parties on public.payments
  for select to authenticated using (payer_id = (select auth.uid()) or (select private.is_admin()));
drop policy if exists transactions_admin on public.transactions;
create policy transactions_admin on public.transactions
  for select to authenticated using ((select private.is_admin()));
drop policy if exists payouts_parties on public.provider_payouts;
create policy payouts_parties on public.provider_payouts
  for select to authenticated using (provider_id = (select auth.uid()) or (select private.is_admin()));

grant select on public.booking_events to authenticated;
grant select on public.payments to authenticated;
grant select on public.transactions to authenticated;
grant select on public.provider_payouts to authenticated;

drop policy if exists mating_requests_update on public.mating_requests;
create policy mating_requests_update on public.mating_requests
  for update to authenticated using (
    requester_id = (select auth.uid())
    or exists (select 1 from public.mating_listings l where l.id = listing_id and l.owner_id = (select auth.uid()))
    or (select private.is_admin())
  )
  with check (
    requester_id = (select auth.uid())
    or exists (select 1 from public.mating_listings l where l.id = listing_id and l.owner_id = (select auth.uid()))
    or (select private.is_admin())
  );
grant update on public.mating_requests to authenticated;

create or replace function private.mating_request_guard()
returns trigger
language plpgsql
security definer
set search_path to ''
as $$
declare v_owner uuid;
begin
  if new.listing_id is distinct from old.listing_id or new.requester_id is distinct from old.requester_id then
    raise exception 'FORBIDDEN';
  end if;
  if new.status is not distinct from old.status then
    return new;
  end if;
  select owner_id into v_owner from public.mating_listings where id = old.listing_id;
  if new.status = 'cancelled' and old.status = 'pending' and old.requester_id = auth.uid() then
    return new;
  end if;
  if new.status in ('accepted', 'rejected') and old.status = 'pending'
     and (v_owner = auth.uid() or private.is_admin()) then
    return new;
  end if;
  raise exception 'INVALID_TRANSITION';
end;
$$;

do $$
declare r record;
begin
  if to_regclass('public.bookings') is null then
    return;
  end if;
  for r in
    select con.conname
    from pg_constraint con
    join pg_class rel on rel.oid = con.conrelid
    join pg_namespace nsp on nsp.oid = rel.relnamespace
    where nsp.nspname = 'public' and rel.relname = 'bookings' and con.contype = 'c'
      and pg_get_constraintdef(con.oid) ilike '%status%'
      and pg_get_constraintdef(con.oid) ilike '%pending%'
  loop
    execute format('alter table public.bookings drop constraint %I', r.conname);
  end loop;
  begin
    alter table public.bookings add constraint bookings_marketplace_status_check check (status in (
      'draft', 'pending', 'accepted', 'rejected', 'declined', 'awaiting_payment', 'paid',
      'in_progress', 'completed', 'cancelled', 'disputed', 'refunded'));
  exception when duplicate_object then
    null;
  end;
end $$;

-- Test ledger only. Does not charge a card. Invalid status moves raise INVALID_TRANSITION.
create or replace function public.record_test_payment(p_booking uuid)
returns void
language plpgsql
security definer
set search_path to ''
as $$
declare
  v_owner uuid;
  v_sitter uuid;
  v_status text;
  v_total numeric;
  v_bps integer;
  v_fixed numeric;
  v_fee numeric;
  v_net numeric;
  v_payment uuid;
begin
  if to_regclass('public.bookings') is null then
    raise exception 'NOT_READY';
  end if;
  if not private.is_active() then
    raise exception 'FORBIDDEN';
  end if;
  select owner_id, sitter_id, status, total_price, commission_bps, fixed_fee
    into v_owner, v_sitter, v_status, v_total, v_bps, v_fixed
    from public.bookings where id = p_booking for update;
  if not found or v_owner is distinct from auth.uid() then
    raise exception 'FORBIDDEN';
  end if;
  if v_status not in ('accepted', 'awaiting_payment') then
    raise exception 'INVALID_TRANSITION';
  end if;
  if v_bps is null then
    select rate_bps, fixed_fee into v_bps, v_fixed
      from public.commission_rules where scope = 'global' and active
      order by created_at desc limit 1;
  end if;
  v_fee := round(v_total * v_bps / 10000.0, 2) + coalesce(v_fixed, 0);
  if v_fee > v_total then
    v_fee := v_total;
  end if;
  v_net := v_total - v_fee;
  insert into public.payments (booking_id, payer_id, amount, provider, environment, status)
  values (p_booking, v_owner, v_total, 'test', 'test', 'succeeded')
  returning id into v_payment;
  insert into public.transactions (payment_id, booking_id, kind, amount) values
    (v_payment, p_booking, 'charge', v_total),
    (v_payment, p_booking, 'commission', v_fee),
    (v_payment, p_booking, 'provider_credit', v_net);
  update public.bookings
     set status = 'paid', commission_bps = v_bps, fixed_fee = coalesce(v_fixed, 0),
         platform_fee = v_fee, provider_net = v_net, rate_source = coalesce(rate_source, 'global')
   where id = p_booking;
  insert into public.booking_events (booking_id, actor_id, from_status, to_status, note)
  values (p_booking, auth.uid(), v_status, 'paid', 'test environment; no card charged');
end;
$$;

revoke all on function public.record_test_payment(uuid) from public, anon;
grant execute on function public.record_test_payment(uuid) to authenticated;
