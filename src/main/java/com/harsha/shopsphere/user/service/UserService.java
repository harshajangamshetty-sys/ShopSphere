package com.harsha.shopsphere.user.service;

import com.harsha.shopsphere.common.dto.PageResponse;
import com.harsha.shopsphere.common.exception.BusinessRuleViolationException;
import com.harsha.shopsphere.common.exception.DuplicateResourceException;
import com.harsha.shopsphere.common.exception.ResourceNotFoundException;
import com.harsha.shopsphere.user.Role;
import com.harsha.shopsphere.user.dto.RegisterRequest;
import com.harsha.shopsphere.user.dto.UpdateProfileRequest;
import com.harsha.shopsphere.user.dto.UserResponse;
import com.harsha.shopsphere.user.entity.User;
import com.harsha.shopsphere.user.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        // The role is never read from the request: every new account is a CUSTOMER.
        User user = new User(email, passwordEncoder.encode(request.password()),
                request.fullName().trim());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getAll(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable), UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return UserResponse.from(findOrThrow(id));
    }

    // actingUserId = the admin making the change, taken from the token, never from the request
    @Transactional
    public UserResponse changeRole(Long targetId, Role role, Long actingUserId) {
        rejectSelfChange(targetId, actingUserId, "change your own role");
        User user = findOrThrow(targetId);
        user.setRole(role); // no save() needed: dirty checking writes it when the transaction ends
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changeStatus(Long targetId, boolean active, Long actingUserId) {
        rejectSelfChange(targetId, actingUserId, "activate or deactivate your own account");
        User user = findOrThrow(targetId);
        user.setActive(active);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findOrThrow(userId);
        user.setFullName(request.fullName().trim());
        return UserResponse.from(user);
    }

    // An admin who demotes or bans themselves could lock everyone out of administration.
    // Because the caller is always an active admin, at least one admin always remains.
    private void rejectSelfChange(Long targetId, Long actingUserId, String action) {
        if (targetId.equals(actingUserId)) {
            throw new BusinessRuleViolationException("You cannot " + action);
        }
    }

    private User findOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}