package com.portfolio.helpdesk;

import com.portfolio.helpdesk.domain.Role;
import com.portfolio.helpdesk.domain.User;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Builds users for unit tests. In production the id comes from the database; here we set it
 * with reflection, because visibility rules compare user ids.
 */
public final class TestUsers {

    private TestUsers() {
    }

    public static User user(long id, String name, Role role) {
        User user = new User(name, name.toLowerCase() + "@mail.com", "hashed", role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static User customer(long id) {
        return user(id, "Customer" + id, Role.CUSTOMER);
    }

    public static User technician(long id) {
        return user(id, "Technician" + id, Role.TECHNICIAN);
    }

    public static User admin(long id) {
        return user(id, "Admin" + id, Role.ADMIN);
    }
}
