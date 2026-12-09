package com.harsha.shopsphere.common.exception;

// A business rule was broken (e.g. an admin demoting themselves). Mapped to HTTP 409.
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}