-- Support tickets opened by customers and handled by technicians.
CREATE TABLE tickets (
    id            BIGSERIAL     PRIMARY KEY,
    title         VARCHAR(120)  NOT NULL,
    description   VARCHAR(2000) NOT NULL,
    priority      VARCHAR(10)   NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    status        VARCHAR(20)   NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    customer_id   BIGINT        NOT NULL REFERENCES users (id),
    technician_id BIGINT        REFERENCES users (id), -- NULL while nobody is assigned
    created_at    TIMESTAMP     NOT NULL,
    updated_at    TIMESTAMP     NOT NULL,
    closed_at     TIMESTAMP
);

-- The listing filters by these columns, so indexes keep it fast as the table grows.
CREATE INDEX idx_tickets_status        ON tickets (status);
CREATE INDEX idx_tickets_priority      ON tickets (priority);
CREATE INDEX idx_tickets_customer_id   ON tickets (customer_id);
CREATE INDEX idx_tickets_technician_id ON tickets (technician_id);
