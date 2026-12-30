-- PostgreSQL does not index foreign keys by itself. Takeover looks handoffs up by conversation.
CREATE INDEX handoff_records_conversation_idx ON handoff_records (conversation_id);

-- The dashboard counts the conversations started in the last seven days.
CREATE INDEX conversations_created_at_idx ON conversations (created_at);
