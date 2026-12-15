-- Run this once in Supabase: SQL Editor > New query > paste > Run.
-- Shows only apps and websites that at least 3 different phones reported as missing.
-- The app reads this view with the public key. It never sees the raw reports.
create or replace view public.confirmed_reports as
select
  min(name) as name,
  lower(package_name) as package_name,
  lower(domain) as domain,
  count(distinct device_id) as phones
from public.reports
where kind = 'missing'
  and coalesce(status, 'new') <> 'rejected'
  and (coalesce(package_name, '') <> '' or coalesce(domain, '') <> '')
group by lower(package_name), lower(domain)
having count(distinct device_id) >= 3;

grant select on public.confirmed_reports to anon;
