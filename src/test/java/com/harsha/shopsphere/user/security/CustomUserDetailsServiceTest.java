package com.harsha.shopsphere.user.security;

import com.harsha.shopsphere.user.entity.User;
import com.harsha.shopsphere.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService service;

    @Test
    void loadUserByUsername_normalizesEmail_andReturnsDetails() {
        User user = new User("asha@example.com", "HASH", "Asha");
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername("  Asha@Example.com ");

        assertEquals("asha@example.com", details.getUsername());
        assertEquals("HASH", details.getPassword());
    }

    @Test
    void loadUserByUsername_unknownEmail_throwsUsernameNotFound() {
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("ghost@example.com"));
    }

    @Test
    void loadUserByUsername_inactiveUser_isNotEnabled() {
        User user = new User("asha@example.com", "HASH", "Asha");
        user.setActive(false);
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername("asha@example.com");

        assertFalse(details.isEnabled());
    }
}