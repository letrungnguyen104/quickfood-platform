package com.quickfood.apigateway;

import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.hamcrest.Matchers.containsString;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayApiContractTest {
    private static final String TEST_SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final HttpServer ORDER = startOrderStub();

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void orderEndpoint(DynamicPropertyRegistry registry) {
        registry.add("app.services.order-service.url", () -> "http://127.0.0.1:" + ORDER.getAddress().getPort());
        registry.add("app.jwt.secret", () -> TEST_SECRET);
    }

    @AfterAll
    static void stopOrderStub() {
        ORDER.stop(0);
    }

    @Test
    void createOrder_shouldPreserveDownstreamProblemAndForwardTrace() {
        String traceId = "4bf92f3577b34da6a3ce929d0e0e4736";
        client.post().uri("/api/orders").accept(MediaType.APPLICATION_PROBLEM_JSON)
                .header("Authorization", bearer("ROLE_CUSTOMER"))
                .header("traceparent", "00-" + traceId + "-00f067aa0ba902b7-01").exchange()
                .expectStatus().isEqualTo(409)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectHeader().valueEquals("X-Trace-Id", traceId)
                .expectBody().jsonPath("$.code").isEqualTo("ORDER_ITEM_UNAVAILABLE")
                .jsonPath("$.traceParent").value(containsString(traceId));
    }

    @Test
    void protectedMutation_withoutToken_shouldNotReachDownstream() {
        client.put().uri("/api/restaurants/1").accept(MediaType.APPLICATION_PROBLEM_JSON).exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.code").isEqualTo("AUTH_005");
    }

    @Test
    void protectedMutation_withCustomerToken_shouldBeForbidden() {
        client.put().uri("/api/restaurants/1").accept(MediaType.APPLICATION_PROBLEM_JSON)
                .header("Authorization", bearer("ROLE_CUSTOMER")).exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("AUTH_010");
    }

    @Test
    void missingGatewayRoute_shouldUseCommonErrorContract() {
        client.get().uri("/api/unknown").exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.code").isEqualTo("SYS_404")
                .jsonPath("$.errors").isEmpty()
                .jsonPath("$.traceId").isNotEmpty();
    }

    private static HttpServer startOrderStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/orders", exchange -> {
                try (exchange) {
                    String traceParent = exchange.getRequestHeaders().getFirst("traceparent");
                    byte[] body = ("""
                            {"code":"ORDER_ITEM_UNAVAILABLE","traceParent":"%s"}
                            """.formatted(traceParent)).getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/problem+json");
                    exchange.sendResponseHeaders(409, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not start the Order test stub", ex);
        }
    }

    private static String bearer(String role) {
        String token = Jwts.builder()
                .setSubject("test-user")
                .claim("role", role)
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET)))
                .compact();
        return "Bearer " + token;
    }
}
