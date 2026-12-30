
package com.example.demo.config;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Configuration
public class AdminSessionInterceptor
        implements HandlerInterceptor, WebMvcConfigurer {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("adminId") == null) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"message\":\"Admin login required!\"}"
            );

            return false;
        }

        return true;
    }

@Override
public void addInterceptors(InterceptorRegistry registry) {

    registry.addInterceptor(this)
            .addPathPatterns(
                    // Admin book management
                    "/api/books/admin/**",

                    // Admin borrowing management
                    "/api/borrow/pending",
                    "/api/borrow/approve/**",
                    "/api/borrow/reject/**",
                    "/api/borrow/confirm-return/**",
                    "/api/borrow/pending-returns",
                    "/api/borrow/overdue",

                    // Admin fine management
                    "/api/borrow/unpaid-fines",
                    "/api/borrow/pay-fine/**",
                    "/api/borrow/admin/**",

                    // Admin analytics
                    "/api/analytics/**"
            );
}
}