package com.harsha.shopsphere.common.security;

public interface AuthenticatedUser {

    Long getId();

    boolean isAdmin();
}
