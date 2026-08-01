package com.example.chat.security;

import com.example.chat.dto.UserContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redis;

    public JwtAuthInterceptor(JwtUtil jwtUtil, StringRedisTemplate redis) {
        this.jwtUtil = jwtUtil;
        this.redis = redis;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            writeError(response, 401, "UNAUTHORIZED", "Missing bearer token.");
            return false;
        }
        String token = header.substring(7);
        try {
            Claims claims = jwtUtil.parse(token);
            if (Boolean.TRUE.equals(redis.hasKey(JwtUtil.blacklistKey(token)))) {
                throw new IllegalArgumentException("blacklisted");
            }
            Long userId = Long.valueOf(claims.getSubject());
            String username = claims.get("username", String.class);
            String nickname = claims.get("nickname", String.class);
            request.setAttribute("userId", userId);
            request.setAttribute("username", username);
            request.setAttribute("nickname", nickname);
            request.setAttribute("token", token);
            request.setAttribute("user", new UserContext(userId, username, nickname));
            return true;
        } catch (Exception e) {
            writeError(response, 401, "UNAUTHORIZED", "Invalid or expired token.");
            return false;
        }
    }

    private void writeError(HttpServletResponse response, int status, String code, String message) throws Exception {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(String.format("{\"code\":\"%s\",\"message\":\"%s\"}", code, message));
    }
}
