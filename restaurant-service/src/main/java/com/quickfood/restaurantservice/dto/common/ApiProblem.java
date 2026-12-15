package com.quickfood.restaurantservice.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiProblem(URI type, String title, int status, String detail, String code,
                         String traceId, List<FieldError> errors) {

    public record FieldError(String field, String code, String message) {}

    public static ApiProblem of(HttpStatusCode status, String code, String detail, String traceId,
                                List<FieldError> errors) {
        HttpStatus standard = HttpStatus.resolve(status.value());
        String title = standard == null ? "Request failed" : standard.getReasonPhrase();
        URI type = URI.create("urn:quickfood:problem:" + code.toLowerCase(Locale.ROOT).replace('_', '-'));
        List<FieldError> sortedErrors = errors.stream()
                .distinct()
                .sorted(Comparator.comparing(FieldError::field)
                        .thenComparing(FieldError::code)
                        .thenComparing(FieldError::message))
                .toList();
        return new ApiProblem(type, title, status.value(), detail, code, traceId, sortedErrors);
    }
}
