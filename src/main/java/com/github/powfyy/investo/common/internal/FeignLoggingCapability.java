package com.github.powfyy.investo.common.internal;

import feign.Capability;
import feign.Client;
import feign.Request;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.concurrent.TimeUnit;

/**
 * Расширение FeignClient для логирования внешних запросов.
 */
@Slf4j
@Component
public class FeignLoggingCapability implements Capability {

    @Override
    public Client enrich(Client client) {
        return (request, options) -> {
            long startTime = System.nanoTime();
            try {
                return client.execute(request, options);
            } finally {
                long diffTime = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
                log.info("{} {}{} выполнен за {} ms", request.httpMethod(),
                    getClientName(request), getRequestPath(request), diffTime);
            }
        };
    }

    private String getClientName(Request request) {
        RequestTemplate template = request.requestTemplate();
        if (template != null && template.feignTarget() != null) {
            return template.feignTarget().name();
        }
        return "unknown-client";
    }

    private String getRequestPath(Request request) {
        try {
            String path = URI.create(request.url()).getRawPath();
            return path == null || path.isEmpty() ? "/" : path;
        } catch (IllegalArgumentException e) {
            return "/unknown-path";
        }
    }
}
