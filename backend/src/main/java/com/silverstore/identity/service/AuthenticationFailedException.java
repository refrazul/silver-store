package com.silverstore.identity.service;

import com.silverstore.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class AuthenticationFailedException extends BusinessException {
    public AuthenticationFailedException(String message) {
        super(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_FAILED", message);
    }
}
