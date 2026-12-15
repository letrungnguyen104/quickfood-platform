package com.quickfood.restaurantservice.config;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

public record RequestTrace(String traceId, String spanId, String flags) {
    public static final String TRACE_PARENT = "traceparent";
    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String ATTRIBUTE = RequestTrace.class.getName();
    private static final Pattern TRACE_V00 = Pattern.compile("00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})");

    public static RequestTrace start(String incoming) {
        var match = TRACE_V00.matcher(incoming == null ? "" : incoming);
        if (match.matches() && !match.group(1).equals("0".repeat(32)) && !match.group(2).equals("0".repeat(16))) {
            return new RequestTrace(match.group(1), newId().substring(0, 16), match.group(3));
        }
        return new RequestTrace(newId(), newId().substring(0, 16), "00");
    }

    public static String currentTraceId() {
        return MDC.get("traceId");
    }

    public static String currentTraceParent() {
        return MDC.get(TRACE_PARENT);
    }

    public String traceParent() {
        return "00-" + traceId + "-" + spanId + "-" + flags;
    }

    private static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
