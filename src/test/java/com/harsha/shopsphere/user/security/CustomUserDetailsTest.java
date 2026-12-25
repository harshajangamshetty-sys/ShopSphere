package com.harsha.shopsphere.user.security;

import com.harsha.shopsphere.user.Role;
import com.harsha.shopsphere.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomUserDetailsTest {

    private static User userWithRole(Role role) {
        User user = new User("asha@example.com", "HASH", "Asha");
        user.setRole(role);
        return user;
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void getAuthorities_returnsOneRolePrefixedAuthority(Role role) {
        CustomUserDetails details = new CustomUserDetails(userWithRole(role));

        Collection<? extends GrantedAuthority> authorities = details.getAuthorities();

        assertEquals(1, authorities.size());
        assertEquals("ROLE_" + role.name(), authorities.iterator().next().getAuthority());
    }

    @Test
    void usernameIsEmail_andPasswordIsHash() {
        CustomUserDetails details = new CustomUserDetails(userWithRole(Role.CUSTOMER));

        assertEquals("asha@example.com", details.getUsername());
        assertEquals("HASH", details.getPassword());
    }

    @Test
    void isEnabled_followsActiveFlag() {
        User user = userWithRole(Role.CUSTOMER);
        assertTrue(new CustomUserDetails(user).isEnabled());

        user.setActive(false);
        assertFalse(new CustomUserDetails(user).isEnabled());
    }

    @Test
    void idAndRoleGetters_returnEntityValues() {
        User user = userWithRole(Role.SELLER);
        ReflectionTestUtils.setField(user, "id", 7L);

        CustomUserDetails details = new CustomUserDetails(user);

        assertEquals(7L, details.getId());
        assertEquals(Role.SELLER, details.getRole());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void isAdmin_isTrueOnlyForAdmin(Role role) {
        CustomUserDetails details = new CustomUserDetails(userWithRole(role));

        assertEquals(role == Role.ADMIN, details.isAdmin());
    }
}