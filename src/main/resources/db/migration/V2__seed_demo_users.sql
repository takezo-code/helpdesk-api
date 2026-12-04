-- Demo users so the API can be tried right after "docker compose up".
-- Password for all of them: password123 (BCrypt hash below).
-- Self-registration only creates CUSTOMER accounts, so ADMIN and TECHNICIAN exist only through this seed.
INSERT INTO users (name, email, password, role) VALUES
    ('Admin Demo',      'admin@helpdesk.com',      '$2a$10$ifUg5VBZCPgRFCSewHXEaO8xdky11lvCCh5tRoV691CdQ0SHuzCei', 'ADMIN'),
    ('Technician Demo', 'technician@helpdesk.com', '$2a$10$ifUg5VBZCPgRFCSewHXEaO8xdky11lvCCh5tRoV691CdQ0SHuzCei', 'TECHNICIAN'),
    ('Customer Demo',   'customer@helpdesk.com',   '$2a$10$ifUg5VBZCPgRFCSewHXEaO8xdky11lvCCh5tRoV691CdQ0SHuzCei', 'CUSTOMER');
