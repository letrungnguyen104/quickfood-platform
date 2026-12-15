package com.quickfood.restaurantservice.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration(proxyBeanMethods = false)
public class RequestTraceConfiguration {
    @Bean
    FilterRegistrationBean<OncePerRequestFilter> requestTraceFilter() {
        var registration = new FilterRegistrationBean<OncePerRequestFilter>(new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilterAsyncDispatch() {
                return false;
            }

            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                RequestTrace trace = (RequestTrace) request.getAttribute(RequestTrace.ATTRIBUTE);
                if (trace == null) {
                    trace = RequestTrace.start(request.getHeader(RequestTrace.TRACE_PARENT));
                    request.setAttribute(RequestTrace.ATTRIBUTE, trace);
                }
                response.setHeader(RequestTrace.TRACE_ID_HEADER, trace.traceId());
                try (var traceId = MDC.putCloseable("traceId", trace.traceId());
                     var traceParent = MDC.putCloseable(RequestTrace.TRACE_PARENT, trace.traceParent())) {
                    chain.doFilter(request, response);
                }
            }
        });
        registration.setName("requestTraceFilter");
        registration.setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.ASYNC);
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
