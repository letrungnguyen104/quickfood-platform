package com.quickfood.mediaservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    
    // Media Errors
    MEDIA_UPLOAD_FAILED(HttpStatus.BAD_GATEWAY, "MEDIA_500", "Media upload failed"),
    FILE_IS_EMPTY(HttpStatus.BAD_REQUEST, "MEDIA_400", "File is empty or not provided");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }
}
