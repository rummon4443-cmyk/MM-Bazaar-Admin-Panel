-- Preserve trusted dashboard/service-role maintenance while blocking
-- privilege-field changes from authenticated non-admin clients.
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
    AND auth.uid() IS NOT NULL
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
