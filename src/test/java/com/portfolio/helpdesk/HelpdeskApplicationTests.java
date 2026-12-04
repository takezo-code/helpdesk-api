package com.portfolio.helpdesk;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Smoke test: the whole application starts against a real PostgreSQL
 * and Flyway applies every migration without errors.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class HelpdeskApplicationTests {

    @Test
    void contextLoads() {
    }
}
