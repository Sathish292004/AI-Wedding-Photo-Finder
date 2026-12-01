
package com.weddingphotofinder.auth.security;

import com.weddingphotofinder.auth.entity.User;
import com.weddingphotofinder.auth.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            CustomUserDetailsService userDetailsService,
            UserRepository userRepository) {

        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        // No Bearer token: continue to Spring Security.
        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7).trim();

        if (token.isEmpty()) {
            rejectRequest(response);
            return;
        }

        try {
            Claims claims = jwtService.extractClaims(token);

            String email = claims.getSubject();

            if (email == null || email.isBlank()) {
                rejectRequest(response);
                return;
            }

            // Do not replace an existing authentication.
            if (SecurityContextHolder.getContext()
                    .getAuthentication() != null) {

                filterChain.doFilter(request, response);
                return;
            }

            String normalizedEmail =
                    email.trim().toLowerCase();

            User user = userRepository.findByEmail(normalizedEmail)
                    .orElse(null);

            // Verify that the account exists and is active.
            if (user == null || !user.isEnabled()) {
                rejectRequest(response);
                return;
            }

            String tokenUserId =
                    claims.get("userId", String.class);

            String tokenRole =
                    claims.get("role", String.class);

            boolean validToken =
                    user.getRole() != null
                            && Objects.equals(
                            user.getId().toString(),
                            tokenUserId
                    )
                            && Objects.equals(
                            user.getRole().name(),
                            tokenRole
                    );

            if (!validToken) {
                rejectRequest(response);
                return;
            }

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(
                            normalizedEmail
                    );

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

            filterChain.doFilter(request, response);

        } catch (JwtException
                 | IllegalArgumentException
                 | UsernameNotFoundException ex) {

            log.debug("JWT authentication rejected: {}",
                    ex.getClass().getSimpleName());

            rejectRequest(response);
        }
    }

    private void rejectRequest(HttpServletResponse response)
            throws IOException {

        SecurityContextHolder.clearContext();

        response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                "Invalid or expired authentication token"
        );
    }
}
