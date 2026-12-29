package com.example.demo.security;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AdminAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getRequestURI();

        return path.equals("/admin-login.html")
                || path.equals("/api/admin/login")
                || path.equals("/api/admin/session")
                || path.equals("/api/admin/logout");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        boolean adminPage = path.equals("/admin.html");

        boolean adminApi = path.startsWith("/api/admin/");

        boolean analyticsApi = path.startsWith("/api/analytics/");

        boolean bookAdminApi = path.startsWith("/api/books/admin/");

        if (!adminPage && !adminApi
                && !analyticsApi && !bookAdminApi) {

            filterChain.doFilter(request, response);
            return;
        }

        HttpSession session = request.getSession(false);

        boolean authenticated = session != null
                && session.getAttribute("adminId") != null;

        if (!authenticated) {

            if (adminPage) {
                response.sendRedirect("/admin-login.html");
            } else {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");

                response.getWriter().write(
                        "{\"message\":\"Admin login required!\"}"
                );
            }

            return;
        }

        filterChain.doFilter(request, response);
    }
}