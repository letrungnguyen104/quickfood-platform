package com.quickfood.restaurantservice.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.quickfood.restaurantservice.dto.common.ApiProblem.FieldError;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class ValidationErrorMapper {
    private ValidationErrorMapper() {
    }

    static boolean hasReturnValueViolation(ConstraintViolationException exception) {
        for (var violation : exception.getConstraintViolations()) {
            for (Path.Node node : violation.getPropertyPath()) {
                if (node.getKind() == ElementKind.RETURN_VALUE) {
                    return true;
                }
            }
        }
        return false;
    }

    static List<FieldError> fromConstraints(ConstraintViolationException exception) {
        return exception.getConstraintViolations().stream()
                .map(violation -> new FieldError(
                        constraintField(violation.getPropertyPath()),
                        constraintCode(violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName()),
                        violation.getMessage()))
                .toList();
    }

    private static String constraintField(Path path) {
        StringBuilder field = new StringBuilder();
        for (Path.Node node : path) {
            if (node.getKind() == ElementKind.METHOD || node.getKind() == ElementKind.CONSTRUCTOR) {
                continue;
            }
            if (node.isInIterable()) {
                field.append('[');
                if (node.getIndex() != null) {
                    field.append(node.getIndex());
                }
                field.append(']');
            }
            if (node.getName() != null && !node.getName().startsWith("<")) {
                if (!field.isEmpty()) {
                    field.append('.');
                }
                field.append(node.getName());
            }
        }
        return field.isEmpty() ? "_request" : field.toString();
    }

    static List<FieldError> fromRequest(Exception ex) {
        return switch (ex) {
            case BindException binding -> bindingErrors(binding);
            case HandlerMethodValidationException validation -> methodErrors(validation);
            case MethodArgumentTypeMismatchException mismatch ->
                    List.of(new FieldError(mismatch.getName(), "INVALID_TYPE", "Invalid parameter value"));
            case MissingServletRequestParameterException missing ->
                    List.of(new FieldError(missing.getParameterName(), "REQUIRED", "Required parameter is missing"));
            case MissingServletRequestPartException missing ->
                    List.of(new FieldError(missing.getRequestPartName(), "REQUIRED", "Required part is missing"));
            case HttpMessageNotReadableException unreadable -> List.of(unreadableError(unreadable));
            default -> List.of();
        };
    }

    private static List<FieldError> bindingErrors(Errors errors) {
        return errors.getAllErrors().stream().map(error -> {
            if (error instanceof org.springframework.validation.FieldError field && field.isBindingFailure()) {
                return new FieldError(field.getField(), "INVALID_TYPE", "Invalid field value");
            }
            String field = error instanceof org.springframework.validation.FieldError value
                    ? value.getField() : "_request";
            return toFieldError(field, error);
        }).toList();
    }

    private static List<FieldError> methodErrors(HandlerMethodValidationException validation) {
        List<FieldError> errors = new ArrayList<>();
        for (var result : validation.getAllValidationResults()) {
            if (result instanceof ParameterErrors beanErrors) {
                errors.addAll(bindingErrors(beanErrors));
            } else {
                String parameter = Optional.ofNullable(result.getMethodParameter().getParameterName())
                        .orElse("_request");
                if (result.getContainerIndex() != null) {
                    parameter += "[" + result.getContainerIndex() + "]";
                }
                for (var error : result.getResolvableErrors()) {
                    errors.add(toFieldError(parameter, error));
                }
            }
        }
        return errors;
    }

    private static FieldError unreadableError(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            StringBuilder field = new StringBuilder();
            for (var part : mapping.getPath()) {
                if (part.getFieldName() != null) {
                    if (!field.isEmpty()) field.append('.');
                    field.append(part.getFieldName());
                } else if (part.getIndex() >= 0) {
                    field.append('[').append(part.getIndex()).append(']');
                }
            }
            if (!field.isEmpty()) {
                return new FieldError(field.toString(), "INVALID_TYPE", "Invalid field value");
            }
        }
        return new FieldError("_request", "INVALID_BODY", "Request body is missing or malformed");
    }

    private static FieldError toFieldError(String field, MessageSourceResolvable error) {
        String[] codes = error.getCodes();
        String code = codes == null || codes.length == 0 ? null : codes[codes.length - 1];
        return new FieldError(field, constraintCode(code),
                Optional.ofNullable(error.getDefaultMessage()).orElse("Invalid value"));
    }

    private static String constraintCode(String code) {
        return code == null ? "INVALID_VALUE"
                : code.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
    }
}
