-- The sample history is written relative to the clock. Loaded in the first minutes after midnight, some of it
-- landed in the future, so those conversations move back until their last message is a minute old.
CREATE TEMPORARY TABLE ahead ON COMMIT DROP AS
SELECT conversation_id, max(created_at) - CURRENT_TIMESTAMP + INTERVAL '1 minute' AS shift
FROM messages
GROUP BY conversation_id
HAVING max(created_at) > CURRENT_TIMESTAMP;

UPDATE messages m SET created_at = m.created_at - a.shift FROM ahead a WHERE a.conversation_id = m.conversation_id;

UPDATE conversations c
SET created_at = c.created_at - a.shift,
    updated_at = c.updated_at - a.shift,
    last_message_at = c.last_message_at - a.shift
FROM ahead a
WHERE a.conversation_id = c.id;

-- The queue is ordered by how long each customer has been waiting for a person. The last message cannot
-- tell that: a customer who insists would go back to the end of the line.
ALTER TABLE conversations ADD COLUMN waiting_since TIMESTAMPTZ;

UPDATE conversations c
SET waiting_since = COALESCE(
    (SELECT max(m.created_at) FROM messages m WHERE m.conversation_id = c.id AND m.direction = 'IN'),
    c.updated_at)
WHERE c.status = 'WAITING_HUMAN';

ALTER TABLE conversations ADD CONSTRAINT conversations_waiting_since_check
    CHECK ((status = 'WAITING_HUMAN') = (waiting_since IS NOT NULL));
