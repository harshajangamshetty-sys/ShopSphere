package com.harsha.shopsphere.user.security;

import com.harsha.shopsphere.common.security.AuthenticatedUser;
import com.harsha.shopsphere.user.Role;
import com.harsha.shopsphere.user.entity.User;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails  , AuthenticatedUser {

    private final User user;

    public CustomUserDetails(User user) {
        this.user = user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    @Override
    public  String getPassword() {
        return user.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public boolean isEnabled() {
        return user.isActive();
    }

    public Long getId() {
        return user.getId();
    }

    @Override
    public boolean isAdmin() {
        return user.getRole() == Role.ADMIN;
    }

    public Role getRole() {
        return user.getRole();
    }
}
