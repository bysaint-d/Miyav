-- Owners may permanently delete only their own finished listings.
-- Active rows stay. Related rows follow the foreign keys already on these tables.

drop policy if exists adoption_owner_delete on public.adoption_listings;
create policy adoption_owner_delete on public.adoption_listings
  for delete to authenticated
  using (
    owner_id = (select auth.uid())
    and status in ('deleted', 'adopted')
  );

drop policy if exists walk_owner_delete on public.walk_listings;
create policy walk_owner_delete on public.walk_listings
  for delete to authenticated
  using (
    owner_id = (select auth.uid())
    and status in ('cancelled', 'completed')
  );
