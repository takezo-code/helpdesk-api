-- Users of the helpdesk: customers open tickets, technicians handle them, admins see everything.
CREATE TABLE users (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    email      VARCHAR(150) NOT NULL UNIQUE,
    password   VARCHAR(100) NOT NULL, -- BCrypt hash, never the plain password
    role       VARCHAR(20)  NOT NULL CHECK (role IN ('CUSTOMER', 'TECHNICIAN', 'ADMIN')),
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
