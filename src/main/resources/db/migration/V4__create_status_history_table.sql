-- One row per status change: from which status, to which status, who changed it and when.
-- ON DELETE CASCADE: deleting a ticket also deletes its history.
CREATE TABLE status_history (
    id            BIGSERIAL   PRIMARY KEY,
    ticket_id     BIGINT      NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    from_status   VARCHAR(20) NOT NULL,
    to_status     VARCHAR(20) NOT NULL,
    changed_by_id BIGINT      NOT NULL REFERENCES users (id),
    changed_at    TIMESTAMP   NOT NULL
);

CREATE INDEX idx_status_history_ticket_id ON status_history (ticket_id);
