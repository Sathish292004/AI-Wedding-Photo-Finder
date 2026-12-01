
package com.weddingphotofinder.gateway.security;

import io.jsonwebtoken.Claims;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();

        String path = request.getURI().getPath();

        System.out.println("GATEWAY REQUEST: " + path);

        // Public endpoints
        if (path.startsWith("/api/v1/auth/login")
                || path.startsWith("/api/v1/auth/activate-account")
                || path.startsWith("/api/v1/photographer-applications")) {

            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        // Allow requests without a token to continue.
        // Backend security will reject protected requests.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return chain.filter(exchange);
        }

        String token = authHeader.substring(7).trim();

        if (!jwtService.isTokenValid(token)) {

            System.out.println("GATEWAY: JWT validation failed");

            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        Claims claims = jwtService.extractClaims(token);

        String userId = claims.get("userId", String.class);
        String role = claims.get("role", String.class);

        if (userId == null || userId.isBlank()
                || role == null
                || (!role.equals("ADMIN") && !role.equals("PHOTOGRAPHER"))) {

            System.out.println("GATEWAY: Invalid claims - userId=" + userId
                    + ", role=" + role);

            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
