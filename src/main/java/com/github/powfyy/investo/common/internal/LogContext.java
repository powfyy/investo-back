package com.github.powfyy.investo.common.internal;

import org.slf4j.MDC;

import java.util.Map;
import java.util.UUID;

public final class LogContext implements AutoCloseable {

    private final Map<String, String> previous = MDC.getCopyOfContextMap();

    public LogContext(String clientId) {
        MDC.put("RequestID", UUID.randomUUID().toString());
        MDC.put("ClientID", clientId);
    }

    @Override
    public void close() {
        MDC.setContextMap(previous);
    }
}
