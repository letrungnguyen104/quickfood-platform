package com.quickfood.restaurantservice.exception;

import com.quickfood.restaurantservice.dto.common.ApiProblem;
import com.quickfood.restaurantservice.dto.common.ApiProblem.FieldError;
import com.quickfood.restaurantservice.config.RequestTrace;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Stream;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<Object> handleBusiness(BusinessException ex, WebRequest request) {
        ErrorCode errorCode = ex.getErrorCode();
        if (errorCode.getHttpStatus().is5xxServerError()) {
            LOG.error("API dependency or business operation failed, code={}, traceId={}, cause={}",
                    errorCode.getCode(), RequestTrace.currentTraceId(),
                    ex.getCause() == null ? ex.getClass().getSimpleName() : ex.getCause().getClass().getSimpleName());
        }
        return respond(ex, errorCode.getHttpStatus(), errorCode.getCode(), ex.getMessage(),
                ex.getErrors(), new HttpHeaders(), request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
        if (ValidationErrorMapper.hasReturnValueViolation(ex)) {
            return handleUnexpected(ex, request);
        }
        return respond(ex, HttpStatus.BAD_REQUEST, "SYS_400", "Invalid input data",
                ValidationErrorMapper.fromConstraints(ex), new HttpHeaders(), request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        if (ex instanceof OptimisticLockingFailureException || hasUniqueConstraintCause(ex)) {
            return respond(ex, HttpStatus.CONFLICT, "SYS_409", "The request conflicts with an existing resource",
                    List.of(), new HttpHeaders(), request);
        }
        return handleExceptionInternal(ex, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            LOG.error("API request failed, status={}, traceId={}", status.value(), RequestTrace.currentTraceId(), ex);
        }
        String detail = switch (status.value()) {
            case 400 -> "Invalid input data";
            case 404 -> "Resource not found";
            case 405 -> "HTTP method is not supported";
            case 409 -> "The request conflicts with an existing resource";
            case 413 -> "Request payload is too large";
            case 415 -> "Content type is not supported";
            default -> status.is5xxServerError() ? "The request could not be completed" : "The request was rejected";
        };
        List<FieldError> errors = status.value() == 400 ? ValidationErrorMapper.fromRequest(ex) : List.of();
        return respond(ex, status, "SYS_" + status.value(), detail, errors, headers, request);
    }

    private boolean hasUniqueConstraintCause(Exception ex) {
        return Stream.iterate((Throwable) ex, cause -> cause != null, Throwable::getCause)
                .limit(20).anyMatch(cause -> cause instanceof SQLException sql && "23505".equals(sql.getSQLState()));
    }

    private ResponseEntity<Object> respond(Exception ex, HttpStatusCode status, String code, String detail,
                                            List<FieldError> errors, HttpHeaders original, WebRequest request) {
        var trace = (RequestTrace) request.getAttribute(RequestTrace.ATTRIBUTE, WebRequest.SCOPE_REQUEST);
        ApiProblem problem = ApiProblem.of(status, code, detail, trace == null ? null : trace.traceId(), errors);
        HttpHeaders headers = new HttpHeaders();
        original.forEach(headers::put);
        headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (status.value() == 401 && !headers.containsKey(HttpHeaders.WWW_AUTHENTICATE)) {
            headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }
}
