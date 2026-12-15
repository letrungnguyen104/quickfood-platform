package com.quickfood.apigateway;

import com.quickfood.apigateway.config.RequestTrace;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class GatewayTraceFilter implements WebFilter {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        RequestTrace trace = RequestTrace.start(exchange.getRequest().getHeaders().getFirst(RequestTrace.TRACE_PARENT));
        exchange.getAttributes().put(RequestTrace.ATTRIBUTE, trace);
        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(RequestTrace.TRACE_ID_HEADER, trace.traceId());
            return Mono.empty();
        });

        return chain.filter(exchange.mutate().request(builder ->
                builder.headers(headers -> headers.set(RequestTrace.TRACE_PARENT, trace.traceParent()))).build());
    }
}
