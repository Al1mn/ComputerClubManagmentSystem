ALTER TABLE club_user ADD COLUMN deleted_at timestamptz;

-- A customer has one private conversation with the club desk.
CREATE TABLE chat_message (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id bigint NOT NULL REFERENCES club_user,
    sender_id bigint NOT NULL REFERENCES club_user,
    body varchar(2000) NOT NULL CHECK (length(trim(body)) > 0),
    sent_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    read_at timestamptz
);
CREATE INDEX chat_thread ON chat_message(customer_id, id DESC);
CREATE INDEX chat_unread ON chat_message(customer_id, sender_id) WHERE read_at IS NULL;
