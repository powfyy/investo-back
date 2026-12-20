package com.github.powfyy.investo.common.internal;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
public class LogFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/management");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        var principal = request.getUserPrincipal();
        String clientId = principal == null ? "anonymousUser" : principal.getName();
        try (var context = new LogContext(clientId)) {
            log.info("START {} {}", request.getMethod(), request.getRequestURI());
            try {
                chain.doFilter(request, response);
            } finally {
                log.info("END {} {}", request.getMethod(), request.getRequestURI());
            }
        }
    }
}
