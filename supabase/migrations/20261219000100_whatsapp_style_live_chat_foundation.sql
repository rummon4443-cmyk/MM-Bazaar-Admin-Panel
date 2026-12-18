-- WhatsApp-style customer support chat foundation.
-- Voice/video calling is intentionally excluded.
ALTER TABLE public.chat_messages
  ADD COLUMN IF NOT EXISTS message_type text NOT NULL DEFAULT 'text',
  ADD COLUMN IF NOT EXISTS attachment_path text,
  ADD COLUMN IF NOT EXISTS attachment_name text,
  ADD COLUMN IF NOT EXISTS attachment_mime text,
  ADD COLUMN IF NOT EXISTS attachment_size bigint,
  ADD COLUMN IF NOT EXISTS reply_to_id text,
  ADD COLUMN IF NOT EXISTS forwarded_from_id text,
  ADD COLUMN IF NOT EXISTS edited_at timestamptz,
  ADD COLUMN IF NOT EXISTS deleted_at timestamptz,
  ADD COLUMN IF NOT EXISTS delivered_at timestamptz,
  ADD COLUMN IF NOT EXISTS read_at timestamptz;

ALTER TABLE public.chat_messages DROP CONSTRAINT IF EXISTS chat_messages_message_type_check;
ALTER TABLE public.chat_messages ADD CONSTRAINT chat_messages_message_type_check
  CHECK (message_type IN ('text','image','video','audio','voice','document'));

CREATE INDEX IF NOT EXISTS chat_messages_chat_timestamp_idx
  ON public.chat_messages (chat_id, "timestamp" DESC);
CREATE INDEX IF NOT EXISTS chat_messages_reply_to_idx
  ON public.chat_messages (reply_to_id) WHERE reply_to_id IS NOT NULL;

ALTER TABLE public.chats
  ADD COLUMN IF NOT EXISTS is_archived boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS is_muted boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS is_pinned boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS pinned_message_id text;

CREATE TABLE IF NOT EXISTS public.chat_message_reactions (
  id text PRIMARY KEY DEFAULT gen_random_uuid()::text,
  message_id text NOT NULL REFERENCES public.chat_messages(id) ON DELETE CASCADE,
  chat_id text NOT NULL REFERENCES public.chats(id) ON DELETE CASCADE,
  user_id text NOT NULL,
  reaction text NOT NULL CHECK (reaction IN ('👍','❤️','😂','😮','😢','🙏','🔥','🎉','👏')),
  created_at timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT chat_message_reactions_one_per_user UNIQUE (message_id, user_id)
);
CREATE INDEX IF NOT EXISTS chat_message_reactions_chat_idx
  ON public.chat_message_reactions (chat_id, created_at);
ALTER TABLE public.chat_message_reactions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS chat_reactions_select_owner_or_staff ON public.chat_message_reactions;
CREATE POLICY chat_reactions_select_owner_or_staff ON public.chat_message_reactions
  FOR SELECT TO authenticated USING (chat_id = (SELECT auth.uid())::text OR private.can_manage_chats());
DROP POLICY IF EXISTS chat_reactions_insert_owner_or_staff ON public.chat_message_reactions;
CREATE POLICY chat_reactions_insert_owner_or_staff ON public.chat_message_reactions
  FOR INSERT TO authenticated WITH CHECK (
    (chat_id = (SELECT auth.uid())::text AND user_id = (SELECT auth.uid())::text) OR private.can_manage_chats()
  );
DROP POLICY IF EXISTS chat_reactions_update_owner_or_staff ON public.chat_message_reactions;
CREATE POLICY chat_reactions_update_owner_or_staff ON public.chat_message_reactions
  FOR UPDATE TO authenticated
  USING ((chat_id = (SELECT auth.uid())::text AND user_id = (SELECT auth.uid())::text) OR private.can_manage_chats())
  WITH CHECK ((chat_id = (SELECT auth.uid())::text AND user_id = (SELECT auth.uid())::text) OR private.can_manage_chats());
DROP POLICY IF EXISTS chat_reactions_delete_owner_or_staff ON public.chat_message_reactions;
CREATE POLICY chat_reactions_delete_owner_or_staff ON public.chat_message_reactions
  FOR DELETE TO authenticated
  USING ((chat_id = (SELECT auth.uid())::text AND user_id = (SELECT auth.uid())::text) OR private.can_manage_chats());

DROP POLICY IF EXISTS chat_messages_customer_receipt_update ON public.chat_messages;
CREATE POLICY chat_messages_customer_receipt_update ON public.chat_messages
  FOR UPDATE TO authenticated USING (chat_id = (SELECT auth.uid())::text)
  WITH CHECK (chat_id = (SELECT auth.uid())::text);

CREATE OR REPLACE FUNCTION private.guard_customer_chat_receipt_update()
RETURNS trigger LANGUAGE plpgsql SECURITY INVOKER
SET search_path = public, private, pg_temp AS $$
BEGIN
  IF private.can_manage_chats() THEN RETURN NEW; END IF;
  IF OLD.chat_id <> (SELECT auth.uid())::text OR OLD.sender_id = (SELECT auth.uid())::text THEN
    RAISE EXCEPTION 'Only customer receipt updates are allowed';
  END IF;
  IF (to_jsonb(NEW) - 'read_at' - 'delivered_at') IS DISTINCT FROM
     (to_jsonb(OLD) - 'read_at' - 'delivered_at') OR
     NEW.delivered_at IS DISTINCT FROM OLD.delivered_at THEN
    RAISE EXCEPTION 'Customers may only update read receipts';
  END IF;
  RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS guard_customer_chat_receipt_update ON public.chat_messages;
CREATE TRIGGER guard_customer_chat_receipt_update BEFORE UPDATE ON public.chat_messages
  FOR EACH ROW EXECUTE FUNCTION private.guard_customer_chat_receipt_update();

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES ('chat-attachments','chat-attachments',false,26214400,ARRAY[
  'image/jpeg','image/png','image/webp','image/gif','video/mp4','video/webm',
  'audio/mpeg','audio/mp4','audio/aac','audio/ogg','audio/webm','audio/wav',
  'application/pdf','application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  'application/vnd.ms-excel','application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  'application/vnd.ms-powerpoint',
  'application/vnd.openxmlformats-officedocument.presentationml.presentation','text/plain'
]) ON CONFLICT (id) DO UPDATE SET public=false,file_size_limit=EXCLUDED.file_size_limit,
  allowed_mime_types=EXCLUDED.allowed_mime_types;

DROP POLICY IF EXISTS chat_attachments_read ON storage.objects;
CREATE POLICY chat_attachments_read ON storage.objects FOR SELECT TO authenticated
  USING (bucket_id='chat-attachments' AND
    ((storage.foldername(name))[1]=(SELECT auth.uid())::text OR private.can_manage_chats()));
DROP POLICY IF EXISTS chat_attachments_upload ON storage.objects;
CREATE POLICY chat_attachments_upload ON storage.objects FOR INSERT TO authenticated
  WITH CHECK (bucket_id='chat-attachments' AND
    ((storage.foldername(name))[1]=(SELECT auth.uid())::text OR private.can_manage_chats()));
DROP POLICY IF EXISTS chat_attachments_update ON storage.objects;
CREATE POLICY chat_attachments_update ON storage.objects FOR UPDATE TO authenticated
  USING (bucket_id='chat-attachments' AND
    ((storage.foldername(name))[1]=(SELECT auth.uid())::text OR private.can_manage_chats()))
  WITH CHECK (bucket_id='chat-attachments' AND
    ((storage.foldername(name))[1]=(SELECT auth.uid())::text OR private.can_manage_chats()));
DROP POLICY IF EXISTS chat_attachments_delete ON storage.objects;
CREATE POLICY chat_attachments_delete ON storage.objects FOR DELETE TO authenticated
  USING (bucket_id='chat-attachments' AND
    ((storage.foldername(name))[1]=(SELECT auth.uid())::text OR private.can_manage_chats()));

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_publication_tables WHERE pubname='supabase_realtime'
    AND schemaname='public' AND tablename='chat_message_reactions') THEN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.chat_message_reactions;
  END IF;
END $$;
