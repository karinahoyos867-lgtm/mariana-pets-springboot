package com.marianapets.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final SecretKey claveSecreta;

    public JwtAuthenticationFilter(
            @Value("${app.jwt.secret}") String secreto) {

        this.claveSecreta = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secreto)
        );
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String ruta = request.getRequestURI();

        return ruta.equals("/")
                || ruta.startsWith("/api/auth/")
                || ruta.equals("/favicon.ico");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {
                
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String ruta = request.getRequestURI();

        boolean rutaProtegida =
                ruta.startsWith("/api/mascotas")
                || ruta.startsWith("/api/productos")
                || ruta.equals("/listar-mascotas")
                || ruta.equals("/registrar-mascota");

        if (!rutaProtegida) {
            filterChain.doFilter(request, response);
            return;
        }

        String encabezado = request.getHeader("Authorization");

        if (encabezado == null || !encabezado.startsWith("Bearer ")) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Se requiere autenticación"
            );
            return;
        }

        try {
            String token = encabezado.substring(7);

            Claims claims = Jwts.parser()
                    .verifyWith(claveSecreta)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String rol = claims.get("rol", String.class);

            if (!"ADMINISTRADORA".equals(rol)) {
                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "No tienes permisos para acceder"
                );
                return;
            }

            filterChain.doFilter(request, response);

        } catch (Exception e) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Token inválido o vencido"
            );
        }
    }
}