package com.quickfood.apigateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickfood.apigateway.config.RequestTrace;
import com.quickfood.apigateway.dto.common.ApiProblem;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.util.List;
import java.util.Set;

@Component
class GatewayAuthorizationFilter implements GlobalFilter, Ordered {
    private static final Set<String> PUBLIC_AUTH_POSTS = Set.of(
            "/api/auth/register", "/api/auth/login", "/api/auth/refresh",
            "/api/auth/verify-otp", "/api/auth/resend-otp", "/api/auth/google",
            "/api/auth/forgot-password", "/api/auth/reset-password");

    private final ObjectMapper objectMapper;
    private final SecretKey signingKey;

    GatewayAuthorizationFilter(ObjectMapper objectMapper, @Value("${app.jwt.secret}") String jwtSecret) {
        this.objectMapper = objectMapper;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        var request = exchange.getRequest();
        String path = request.getPath().value();
        HttpMethod method = request.getMethod();

        if (HttpMethod.OPTIONS.equals(method)) {
            return chain.filter(exchange);
        }

        AccessPolicy policy = policyFor(method, path);
        if (policy == AccessPolicy.PUBLIC || policy == AccessPolicy.NOT_MANAGED) {
            return chain.filter(exchange);
        }

        String authorization = request.getHeaders().getFirst("Authorization");
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "AUTH_005", "Unauthenticated");
        }

        Claims claims;
        try {
            claims = Jwts.parserBuilder().setSigningKey(signingKey).build()
                    .parseClaimsJws(authorization.substring(7)).getBody();
        } catch (ExpiredJwtException ex) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "AUTH_006", "Token has expired");
        } catch (JwtException | IllegalArgumentException ex) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "AUTH_007", "Invalid or tampered token");
        }

        String username = claims.getSubject();
        String role = claims.get("role", String.class);
        if (!StringUtils.hasText(username) || !StringUtils.hasText(role)) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "AUTH_007", "Invalid or tampered token");
        }
        if (!policy.allows(role)) {
            return reject(exchange, HttpStatus.FORBIDDEN, "AUTH_010", "Access denied");
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -1;
    }

    private AccessPolicy policyFor(HttpMethod method, String path) {
        if (path.startsWith("/api/auth/")) {
            if (HttpMethod.POST.equals(method) && PUBLIC_AUTH_POSTS.contains(path)) {
                return AccessPolicy.PUBLIC;
            }
            if (path.startsWith("/api/auth/upgrade-vendor/")) {
                return AccessPolicy.ADMIN;
            }
            return AccessPolicy.AUTHENTICATED;
        }

        if (path.startsWith("/api/restaurants")) {
            if (HttpMethod.GET.equals(method) && path.equals("/api/restaurants/admin")) {
                return AccessPolicy.ADMIN;
            }
            if (HttpMethod.GET.equals(method) && path.equals("/api/restaurants/my-restaurant")) {
                return AccessPolicy.VENDOR_OR_ADMIN;
            }
            if ((HttpMethod.GET.equals(method) && path.matches("/api/restaurants(?:/\\d+)?"))
                    || (HttpMethod.POST.equals(method) && path.equals("/api/restaurants"))) {
                return AccessPolicy.PUBLIC;
            }
            if (HttpMethod.PUT.equals(method) && path.matches("/api/restaurants/\\d+")) {
                return AccessPolicy.ADMIN;
            }
            return AccessPolicy.AUTHENTICATED;
        }

        if (path.startsWith("/api/menus/")) {
            return HttpMethod.GET.equals(method) ? AccessPolicy.PUBLIC : AccessPolicy.VENDOR_OR_ADMIN;
        }

        if (path.equals("/api/media/upload") && HttpMethod.POST.equals(method)) {
            return AccessPolicy.PUBLIC;
        }

        if (path.startsWith("/api/users") || path.startsWith("/api/orders")) {
            return AccessPolicy.AUTHENTICATED;
        }

        return AccessPolicy.NOT_MANAGED;
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String code, String detail) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        var trace = exchange.<RequestTrace>getAttribute(RequestTrace.ATTRIBUTE);
        var problem = ApiProblem.of(status, code, detail, trace == null ? null : trace.traceId(), List.of());
        return Mono.fromCallable(() -> objectMapper.writeValueAsBytes(problem))
                .flatMap(bytes -> response.writeWith(Mono.just(response.bufferFactory().wrap(bytes))));
    }

    private enum AccessPolicy {
        PUBLIC,
        AUTHENTICATED,
        ADMIN,
        VENDOR_OR_ADMIN,
        NOT_MANAGED;

        boolean allows(String role) {
            return switch (this) {
                case AUTHENTICATED -> true;
                case ADMIN -> "ROLE_ADMIN".equals(role);
                case VENDOR_OR_ADMIN -> "ROLE_VENDOR".equals(role) || "ROLE_ADMIN".equals(role);
                case PUBLIC, NOT_MANAGED -> true;
            };
        }
    }
}
