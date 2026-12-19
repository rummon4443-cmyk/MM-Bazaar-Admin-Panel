CREATE TABLE IF NOT EXISTS public.chat_message_stars (
  id text PRIMARY KEY DEFAULT gen_random_uuid()::text,
  chat_id text NOT NULL REFERENCES public.chats(id) ON DELETE CASCADE,
  message_id text NOT NULL REFERENCES public.chat_messages(id) ON DELETE CASCADE,
  user_id text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT chat_message_stars_one_per_user UNIQUE (message_id, user_id)
);

CREATE INDEX IF NOT EXISTS chat_message_stars_user_chat_idx
  ON public.chat_message_stars (user_id, chat_id, created_at DESC);

ALTER TABLE public.chat_message_stars ENABLE ROW LEVEL SECURITY;
GRANT SELECT, INSERT, DELETE ON public.chat_message_stars TO authenticated;

DROP POLICY IF EXISTS chat_message_stars_select_self ON public.chat_message_stars;
CREATE POLICY chat_message_stars_select_self ON public.chat_message_stars
  FOR SELECT TO authenticated
  USING (
    user_id = (SELECT auth.uid())::text
    AND (chat_id = (SELECT auth.uid())::text OR private.can_manage_chats())
  );

DROP POLICY IF EXISTS chat_message_stars_insert_self ON public.chat_message_stars;
CREATE POLICY chat_message_stars_insert_self ON public.chat_message_stars
  FOR INSERT TO authenticated
  WITH CHECK (
    user_id = (SELECT auth.uid())::text
    AND (chat_id = (SELECT auth.uid())::text OR private.can_manage_chats())
  );

DROP POLICY IF EXISTS chat_message_stars_delete_self ON public.chat_message_stars;
CREATE POLICY chat_message_stars_delete_self ON public.chat_message_stars
  FOR DELETE TO authenticated
  USING (
    user_id = (SELECT auth.uid())::text
    AND (chat_id = (SELECT auth.uid())::text OR private.can_manage_chats())
  );
