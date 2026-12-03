package com.saigonhealthcare.common.exception;

/**
 * Domain exception raised when a business rule or state transition is violated.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
