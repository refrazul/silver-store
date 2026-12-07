package com.silverstore.common.security;

import com.silverstore.common.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Límite de peticiones por IP (ventana fija de 1 minuto) para login y pedidos públicos.
 * En memoria: suficiente para una sola instancia. Con varias instancias, moverlo a Redis o al proxy.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private final Map<String, AtomicInteger> counters = new ConcurrentHashMap<>();
    private final int loginLimit;
    private final int ordersLimit;

    public RateLimitFilter(AppProperties props) {
        this.loginLimit = props.rateLimit().loginPerMinute();
        this.ordersLimit = props.rateLimit().publicOrdersPerMinute();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equals(request.getMethod())) {
            String path = request.getRequestURI();
            int limit = switch (path) {
                case "/api/v1/auth/login" -> loginLimit;
                case "/api/v1/orders" -> ordersLimit;
                default -> -1;
            };
            if (limit > 0) {
                String key = path + "|" + request.getRemoteAddr();
                int count = counters.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
                if (count > limit) {
                    response.setStatus(429);
                    response.setContentType("application/problem+json");
                    response.getWriter().write(
                            "{\"status\":429,\"code\":\"TOO_MANY_REQUESTS\",\"detail\":\"Demasiadas solicitudes, intenta en un minuto\"}");
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }

    @Scheduled(fixedRate = 60_000)
    void resetWindow() {
        counters.clear();
    }
}
