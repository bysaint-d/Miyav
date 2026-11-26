-- Owner pays the agreed walk total only. The 2 AZN line is gone.
-- Walker payout still keeps 10% in withdrawal_fee_percent().

do $$
declare
  cname text;
begin
  select con.conname into cname
    from pg_constraint con
    join pg_class rel on rel.oid = con.conrelid
    join pg_namespace nsp on nsp.oid = rel.relnamespace
   where nsp.nspname = 'public'
     and rel.relname = 'walk_covers'
     and con.contype = 'c'
     and pg_get_constraintdef(con.oid) like '%cover_fee%';
  if cname is not null then
    execute format('alter table public.walk_covers drop constraint %I', cname);
  end if;
end $$;

update public.walk_covers set cover_fee = 0 where cover_fee <> 0;

alter table public.walk_covers
  add constraint walk_covers_cover_fee_check check (cover_fee = 0);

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
  values (p_listing, auth.uid(), p_method, v_total, 0)
  on conflict (listing_id) do nothing
  returning id into v_id;
  if v_id is null then raise exception 'COVER_EXISTS'; end if;
  return v_id;
end;
$$;
