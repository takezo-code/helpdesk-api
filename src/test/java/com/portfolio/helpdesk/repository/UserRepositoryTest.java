package com.portfolio.helpdesk.repository;

import com.portfolio.helpdesk.TestcontainersConfiguration;
import com.portfolio.helpdesk.domain.Role;
import com.portfolio.helpdesk.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * @DataJpaTest starts only the persistence layer (entities, repositories, Flyway) - no web, no security.
 * @AutoConfigureTestDatabase(replace = NONE) keeps our real PostgreSQL container instead of
 * swapping it for an in-memory database, so constraints and SQL behave exactly like production.
 * Each test runs in a transaction that is rolled back at the end.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findsSeededUserByEmail() {
        assertThat(userRepository.findByEmail("admin@helpdesk.com"))
                .get()
                .extracting(User::getRole)
                .isEqualTo(Role.ADMIN);
    }

    @Test
    void returnsEmptyForUnknownEmail() {
        assertThat(userRepository.findByEmail("nobody@helpdesk.com")).isEmpty();
    }

    @Test
    void existsByEmail() {
        assertThat(userRepository.existsByEmail("customer@helpdesk.com")).isTrue();
        assertThat(userRepository.existsByEmail("nobody@helpdesk.com")).isFalse();
    }

    @Test
    void databaseRejectsDuplicateEmail() {
        User duplicate = new User("Copy", "customer@helpdesk.com", "hash", Role.CUSTOMER);

        // saveAndFlush sends the INSERT immediately, so the UNIQUE constraint fails right here.
        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
