package com.bingo.games.app.bingo.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private final JwtDecoder decoder;

    public JwtAuthenticationFilter(JwtDecoder decoder) {
        this.decoder = decoder;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            if (token.split("\\.", -1).length == 3
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                try {
                    Jwt jwt = decoder.decode(token);
                    if (!"access".equals(jwt.getClaimAsString("token_use"))) {
                        throw new JwtException("Tipo de token inválido");
                    }
                    if (jwt.getIssuedAt() == null || jwt.getExpiresAt() == null
                            || jwt.getIssuedAt().isAfter(Instant.now())
                            || jwt.getSubject() == null) {
                        throw new JwtException("Claims temporais inválidas");
                    }
                    UUID.fromString(jwt.getSubject());
                    var authentication = new JwtAuthenticationToken(
                            jwt, List.of(new SimpleGrantedAuthority("ROLE_OWNER")));
                    var context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authentication);
                    SecurityContextHolder.setContext(context);
                } catch (JwtException | IllegalArgumentException exception) {
                    SecurityContextHolder.clearContext();
                    ApiErrors.write(response, 401, "UNAUTHORIZED", "Token ausente ou inválido");
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }
}
