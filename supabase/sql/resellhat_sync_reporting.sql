-- Resellhat live sync reporting.
-- Safe to re-run after the same schema has already been deployed.

create table if not exists public.resellhat_sync_runs (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on update cascade on delete restrict,
  status text not null default 'queued'
    check (status in ('queued', 'running', 'success', 'partial', 'failed')),
  started_at timestamptz not null default now(),
  completed_at timestamptz,
  total_api integer not null default 0,
  pages_fetched integer not null default 0,
  added integer not null default 0,
  updated integer not null default 0,
  skipped integer not null default 0,
  failed integer not null default 0,
  duplicates integer not null default 0,
  image_errors integer not null default 0,
  message text not null default '',
  triggered_by text not null default 'admin',
  created_at timestamptz not null default now()
);

create table if not exists public.resellhat_sync_events (
  id bigint generated always as identity primary key,
  run_id uuid not null references public.resellhat_sync_runs(id) on delete cascade,
  level text not null default 'info'
    check (level in ('info', 'success', 'warning', 'error')),
  event_type text not null,
  message text not null,
  supplier_product_id text,
  product_title text,
  created_at timestamptz not null default now()
);

create index if not exists idx_resellhat_runs_started
  on public.resellhat_sync_runs(started_at desc);
create index if not exists idx_resellhat_events_run
  on public.resellhat_sync_events(run_id, created_at desc);

-- NULL values remain distinct, while every populated supplier/external ID pair is unique.
create unique index if not exists uq_products_supplier_external_id
  on public.products(supplier_id, supplier_product_id);

-- Only one active run per supplier is allowed.
create unique index if not exists uq_resellhat_single_active_run
  on public.resellhat_sync_runs(supplier_id)
  where status in ('queued', 'running');

alter table public.resellhat_sync_runs enable row level security;
alter table public.resellhat_sync_events enable row level security;

do $$
begin
  if not exists (
    select 1 from pg_policies
    where schemaname = 'public' and tablename = 'resellhat_sync_runs'
      and policyname = 'admins read Resellhat sync runs'
  ) then
    create policy "admins read Resellhat sync runs"
      on public.resellhat_sync_runs for select to authenticated
      using (public.is_admin_or_staff());
  end if;

  if not exists (
    select 1 from pg_policies
    where schemaname = 'public' and tablename = 'resellhat_sync_events'
      and policyname = 'admins read Resellhat sync events'
  ) then
    create policy "admins read Resellhat sync events"
      on public.resellhat_sync_events for select to authenticated
      using (public.is_admin_or_staff());
  end if;
end $$;

grant select on public.resellhat_sync_runs to authenticated;
grant select on public.resellhat_sync_events to authenticated;
grant usage, select on sequence public.resellhat_sync_events_id_seq to authenticated;

do $$
begin
  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime' and schemaname = 'public'
      and tablename = 'resellhat_sync_runs'
  ) then
    alter publication supabase_realtime add table public.resellhat_sync_runs;
  end if;

  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime' and schemaname = 'public'
      and tablename = 'resellhat_sync_events'
  ) then
    alter publication supabase_realtime add table public.resellhat_sync_events;
  end if;
end $$;
