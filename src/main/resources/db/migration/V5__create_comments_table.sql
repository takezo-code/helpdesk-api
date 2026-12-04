-- Conversation between customer and technicians inside a ticket.
CREATE TABLE comments (
    id         BIGSERIAL     PRIMARY KEY,
    ticket_id  BIGINT        NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    author_id  BIGINT        NOT NULL REFERENCES users (id),
    text       VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP     NOT NULL
);

CREATE INDEX idx_comments_ticket_id ON comments (ticket_id);
