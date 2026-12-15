package com.quickfood.orderservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    // System Errors
    ORDER_ITEM_UNAVAILABLE(HttpStatus.CONFLICT, "ORDER_ITEM_UNAVAILABLE", "A menu item is no longer available"),
    ORDER_ITEM_NOT_FOUND(HttpStatus.UNPROCESSABLE_ENTITY, "ORDER_ITEM_NOT_FOUND", "A menu item no longer exists"),
    MENU_INVALID_RESPONSE(HttpStatus.BAD_GATEWAY, "MENU_INVALID_RESPONSE", "Could not read the menu response"),
    MENU_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "MENU_UNAVAILABLE", "The menu service is temporarily unavailable"),
    MENU_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "MENU_TIMEOUT", "The menu service did not respond in time");
    
    // Business Errors
    

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }
}
