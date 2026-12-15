package com.quickfood.restaurantservice.exception;

import com.quickfood.restaurantservice.dto.common.ApiProblem.FieldError;

import java.util.List;

public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final List<FieldError> errors;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage(), null, List.of());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, null, List.of());
    }

    public BusinessException(ErrorCode errorCode, Throwable cause) {
        this(errorCode, errorCode.getMessage(), cause, List.of());
    }

    public BusinessException(ErrorCode errorCode, List<FieldError> errors) {
        this(errorCode, errorCode.getMessage(), null, errors);
    }

    public BusinessException(ErrorCode errorCode, String message, List<FieldError> errors) {
        this(errorCode, message, null, errors);
    }

    private BusinessException(ErrorCode errorCode, String message, Throwable cause, List<FieldError> errors) {
        super(message, cause);
        this.errorCode = errorCode;
        this.errors = List.copyOf(errors);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public List<FieldError> getErrors() {
        return errors;
    }
}
