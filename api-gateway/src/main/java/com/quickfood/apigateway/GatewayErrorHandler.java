package com.quickfood.apigateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickfood.apigateway.dto.common.ApiProblem;
import com.quickfood.apigateway.config.RequestTrace;
import io.netty.handler.timeout.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.List;

@Component
@Order(-2)
class GatewayErrorHandler implements ErrorWebExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GatewayErrorHandler.class);
    private final ObjectMapper objectMapper;

    GatewayErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        var response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(error);
        }
        var trace = exchange.<RequestTrace>getAttribute(RequestTrace.ATTRIBUTE);
        String traceId = trace == null ? null : trace.traceId();
        HttpStatusCode status = status(error);
        if (status.is5xxServerError()) {
            LOG.error("Gateway request failed, status={}, traceId={}", status.value(), traceId, error);
        }

        String detail = switch (status.value()) {
            case 404 -> "Resource not found";
            case 405 -> "HTTP method is not supported";
            case 502 -> "The upstream service returned an invalid response";
            case 503 -> "The upstream service is temporarily unavailable";
            case 504 -> "The upstream service did not respond in time";
            default -> status.is5xxServerError() ? "The request could not be completed" : "The request was rejected";
        };
        var problem = ApiProblem.of(status, "SYS_" + status.value(), detail, traceId, List.of());
        var headers = response.getHeaders();
        if (error instanceof ErrorResponse errorResponse) {
            errorResponse.getHeaders().forEach(headers::put);
        }
        headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        response.setStatusCode(status);
        return Mono.fromCallable(() -> objectMapper.writeValueAsBytes(problem))
                .flatMap(bytes -> response.writeWith(Mono.just(response.bufferFactory().wrap(bytes))));
    }

    private HttpStatusCode status(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof TimeoutException || cause instanceof java.util.concurrent.TimeoutException) {
                return HttpStatus.GATEWAY_TIMEOUT;
            }
            if (cause instanceof ConnectException || cause instanceof UnknownHostException) {
                return HttpStatus.SERVICE_UNAVAILABLE;
            }
        }
        if (error instanceof ErrorResponse errorResponse) {
            return errorResponse.getStatusCode();
        }
        if (error instanceof reactor.netty.http.client.PrematureCloseException) {
            return HttpStatus.BAD_GATEWAY;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
