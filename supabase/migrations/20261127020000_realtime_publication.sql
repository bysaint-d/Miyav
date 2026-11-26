-- Add existing tables to the Supabase Realtime publication when that publication already exists.
-- Idempotent: a table that is already a member is left alone. No new publication is created.
-- If the publication is absent, enable Realtime for these tables in the Supabase dashboard.

do $$
declare
  target text;
begin
  if not exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
    raise notice 'supabase_realtime publication is missing. Enable Realtime for notifications, messages, bookings and adoption_listings in the Supabase dashboard.';
    return;
  end if;
  foreach target in array array['notifications', 'messages', 'bookings', 'adoption_listings']
  loop
    if to_regclass('public.' || target) is null then
      raise notice 'table public.% does not exist; skipped', target;
      continue;
    end if;
    if not exists (
      select 1 from pg_publication_tables
      where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = target
    ) then
      execute format('alter publication supabase_realtime add table public.%I', target);
    end if;
  end loop;
end $$;
