package com.quickfood.orderservice;

import com.quickfood.orderservice.entity.Order;
import com.quickfood.orderservice.repository.OrderRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration"
})
class OrderHttpContractTest {
    private static final AtomicReference<String> MENU_TRACE = new AtomicReference<>();
    private static final HttpServer MENU = startMenuStub();
    private static final String TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";

    @Autowired
    private TestRestTemplate http;
    @MockBean
    private OrderRepository orders;

    @DynamicPropertySource
    static void menuEndpoint(DynamicPropertyRegistry registry) {
        registry.add("app.services.menu-service.url", () -> "http://127.0.0.1:" + MENU.getAddress().getPort());
    }

    @BeforeEach
    void resetTrace() {
        MENU_TRACE.set(null);
    }

    @AfterAll
    static void stopStub() {
        MENU.stop(0);
    }

    @Test
    void createOrder_availableItem_shouldDecodeMenuEnvelopeAndForwardTrace() {
        when(orders.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(42L);
            return order;
        });
        var response = http.postForEntity("/api/orders", order(5), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).contains("\"success\":true", "\"id\":42", "\"totalAmount\":6.50");
        assertThat(response.getHeaders().getFirst("X-Trace-Id")).isEqualTo(TRACE_ID);
        assertThat(MENU_TRACE.get()).startsWith("00-" + TRACE_ID + "-");
        verify(orders).save(any(Order.class));
    }

    @Test
    void createOrder_soldOutItem_shouldReturnProblemAcrossHttp() {
        var response = http.postForEntity("/api/orders", order(6), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).contains("\"code\":\"ORDER_ITEM_UNAVAILABLE\"", "\"traceId\":\"" + TRACE_ID + "\"");
        verifyNoInteractions(orders);
    }

    private HttpEntity<String> order(int menuItemId) {
        var headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON));
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("traceparent", "00-" + TRACE_ID + "-00f067aa0ba902b7-01");
        return new HttpEntity<>("""
                {
                  "customerEmail":"customer@example.com","restaurantId":1,"deliveryAddress":"Example address",
                  "customerPhone":"123456789","items":[{"menuItemId":%s,"quantity":1}]
                }
                """.formatted(menuItemId), headers);
    }

    private static HttpServer startMenuStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/menus/items/", exchange -> {
                try (exchange) {
                    MENU_TRACE.set(exchange.getRequestHeaders().getFirst("traceparent"));
                    boolean available = exchange.getRequestURI().getPath().endsWith("/5");
                    int id = available ? 5 : 6;
                    byte[] body = ("""
                            {"success":true,"code":"SUCCESS","message":"Success",
                             "data":{"id":%s,"name":"Soup","price":5,"available":%s}}
                            """.formatted(id, available)).getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not start the Menu test stub", ex);
        }
    }
}
