package com.harsha.shopsphere.user.service;

import com.harsha.shopsphere.common.exception.DuplicateResourceException;
import com.harsha.shopsphere.common.exception.ResourceNotFoundException;
import com.harsha.shopsphere.user.Role;
import com.harsha.shopsphere.user.dto.RegisterRequest;
import com.harsha.shopsphere.user.dto.UserResponse;
import com.harsha.shopsphere.user.entity.User;
import com.harsha.shopsphere.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void register_normalizesEmail_hashesPassword_andForcesCustomerRole() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("HASHED");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.register(
                new RegisterRequest("  Asha@Example.com ", "password123", " Asha "));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("asha@example.com", saved.getValue().getEmail());
        assertEquals("HASHED", saved.getValue().getPasswordHash());
        assertEquals("Asha", saved.getValue().getFullName());
        assertEquals(Role.CUSTOMER, response.role());
    }

    @Test
    void register_duplicateEmail_throwsAndSavesNothing() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.register(
                new RegisterRequest("asha@example.com", "password123", "Asha")));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void getById_missingUser_throwsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getById(99L));
    }
}