package com.example.hotel.filter;

import com.example.hotel.util.JwtUtil;
import com.example.hotel.service.HotelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private HotelService hotelService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Skip authentication for login endpoint and public endpoints
        String path = request.getRequestURI();
        String method = request.getMethod();

        // Public endpoints - no authentication required
        if (path.equals("/api/managers/login") ||
                path.equals("/api/reservations") ||
                path.equals("/api/reservations/") ||
                path.startsWith("/api/reservations/") ||
                (path.equals("/api/rooms") && method.equals("GET")) ||
                (path.startsWith("/api/rooms/") && method.equals("GET"))) {
            filterChain.doFilter(request, response);
            return;
        }

        // Check if the path requires authentication
        boolean requiresAuth = (path.startsWith("/api/rooms") &&
                (method.equals("POST") || method.equals("PUT") || method.equals("DELETE"))) ||
                path.equals("/api/create/manager") ||
                path.startsWith("/api/managers/");

        if (!requiresAuth) {
            filterChain.doFilter(request, response);
            return;
        }

        // Extract JWT token from Authorization header
        final String authorizationHeader = request.getHeader("Authorization");

        String username = null;
        String jwt = null;

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            jwt = authorizationHeader.substring(7);
            try {
                username = jwtUtil.extractUsername(jwt);
            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("{\"error\": \"Invalid token\"}");
                response.setContentType("application/json");
                return;
            }
        }

        if (username != null) {
            // Validate token
            if (jwtUtil.validateToken(jwt, username)) {
                // Token is valid, proceed with the request
                request.setAttribute("username", username);
                request.setAttribute("managerId", jwtUtil.extractManagerId(jwt));
                filterChain.doFilter(request, response);
                return;
            }
        }

        // If we reach here, authentication failed
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write("{\"error\": \"Authentication required\"}");
        response.setContentType("application/json");
    }
}