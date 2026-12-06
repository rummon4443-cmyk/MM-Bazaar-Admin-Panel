-- Allow the scheduled ResellHat sync to authenticate with its existing
-- Vault-managed cron token without exposing that token to clients.
create or replace function public.validate_resellhat_cron_token(p_token text)
returns boolean
language sql
stable
security definer
set search_path = pg_catalog, vault, public, pg_temp
as $$
  select coalesce(
    p_token is not null
    and length(p_token) >= 32
    and exists (
      select 1
      from vault.decrypted_secrets
      where name = 'resellhat_cron_token'
        and decrypted_secret = p_token
    ),
    false
  );
$$;

revoke all on function public.validate_resellhat_cron_token(text) from public, anon, authenticated;
grant execute on function public.validate_resellhat_cron_token(text) to service_role;

notify pgrst, 'reload schema';
