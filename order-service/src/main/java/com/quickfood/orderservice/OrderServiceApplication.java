package com.quickfood.orderservice;

import com.quickfood.orderservice.config.RequestTrace;
import feign.RequestInterceptor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class OrderServiceApplication {
    @Bean
    RequestInterceptor propagateRequestTrace() {
        return template -> {
            String traceParent = RequestTrace.currentTraceParent();
            if (traceParent != null) {
                template.header(RequestTrace.TRACE_PARENT, traceParent);
            }
        };
    }

	public static void main(String[] args) {
		SpringApplication.run(OrderServiceApplication.class, args);
	}

}
