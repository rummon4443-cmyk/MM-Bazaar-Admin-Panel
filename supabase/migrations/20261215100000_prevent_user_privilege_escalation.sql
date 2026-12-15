-- Prevent authenticated non-admin users and managers from changing
-- privilege-bearing fields on public.users, including their own role.
CREATE OR REPLACE FUNCTION private.prevent_user_privilege_field_changes()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, public, private
AS $function$
BEGIN
    IF (
        NEW.role IS DISTINCT FROM OLD.role
        OR NEW.is_blocked IS DISTINCT FROM OLD.is_blocked
    )
    AND COALESCE(auth.jwt() ->> 'role', '') <> 'service_role'
    AND NOT private.is_admin()
    THEN
        RAISE EXCEPTION 'Only an administrator can change user role or block status'
            USING ERRCODE = '42501';
    END IF;

    RETURN NEW;
END;
$function$;

REVOKE ALL ON FUNCTION private.prevent_user_privilege_field_changes() FROM PUBLIC;
REVOKE ALL ON FUNCTION private.prevent_user_privilege_field_changes() FROM anon, authenticated;

DROP TRIGGER IF EXISTS users_prevent_privilege_field_changes ON public.users;
CREATE TRIGGER users_prevent_privilege_field_changes
BEFORE UPDATE OF role, is_blocked ON public.users
FOR EACH ROW
EXECUTE FUNCTION private.prevent_user_privilege_field_changes();
