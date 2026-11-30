-- Public profile figures. Average stars and completed walks come only from walk_listings.
-- Members with neither a rating nor a completed walk are omitted so clients render nothing.

create or replace function public.member_stats(p_users uuid[])
returns table (user_id uuid, average numeric, ratings integer, completed integer)
language plpgsql
stable
security definer
set search_path to ''
as $$
begin
  if p_users is null or cardinality(p_users) = 0 then
    return;
  end if;
  if cardinality(p_users) > 100 then
    raise exception 'FORBIDDEN';
  end if;
  return query
  select u.id,
         round(avg(w.walker_rating)::numeric, 1),
         count(w.walker_rating)::integer,
         count(*) filter (where w.status = 'completed')::integer
    from unnest(p_users) as u(id)
    join public.walk_listings w on w.walker_id = u.id
   group by u.id
  having count(w.walker_rating) > 0
      or count(*) filter (where w.status = 'completed') > 0;
end;
$$;

revoke all on function public.member_stats(uuid[]) from public;
grant execute on function public.member_stats(uuid[]) to anon, authenticated;
