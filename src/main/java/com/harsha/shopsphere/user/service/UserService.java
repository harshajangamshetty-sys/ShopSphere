package com.harsha.shopsphere.user.service;


import com.harsha.shopsphere.common.dto.PageResponse;
import com.harsha.shopsphere.common.exception.DuplicateResourceException;
import com.harsha.shopsphere.common.exception.ResourceNotFoundException;
import com.harsha.shopsphere.user.Role;
import com.harsha.shopsphere.user.dto.RegisterRequest;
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

    public UserService(UserRepository userRepository , PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if(userRepository.existsByEmail(email)){
            throw new DuplicateResourceException("User with email " + email + " already exists");
        }
        String passwordHash = passwordEncoder.encode(request.password());
        User user = new User(email , passwordHash , request.fullName().trim());
        userRepository.save(user);
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getAll(Pageable pageable){
        return PageResponse.from(userRepository.findAll(pageable) , UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return UserResponse.from(findOrThrow(id));
    }

    @Transactional
    public UserResponse changeRole(Long id , Role role) {
        User user = findOrThrow(id);
        user.setRole(role);

        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changeStatus(Long id , boolean active) {
        User user = findOrThrow(id);
        user.setActive(active);

        return UserResponse.from(user);
    }

    public User findOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}
