-- The existing private.guard_user_privileged_fields() trigger already
-- protects role, block status, and loyalty points. Remove the redundant guard.
DROP TRIGGER IF EXISTS users_prevent_privilege_field_changes ON public.users;
DROP FUNCTION IF EXISTS private.prevent_user_privilege_field_changes();
