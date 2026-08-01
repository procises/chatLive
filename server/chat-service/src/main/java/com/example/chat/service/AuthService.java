package com.example.chat.service;

import com.example.chat.dto.AuthResponse;
import com.example.chat.dto.LoginRequest;
import com.example.chat.dto.RegisterRequest;
import com.example.chat.dto.UserDto;
import com.example.chat.entity.User;
import com.example.chat.exception.ChatException;
import com.example.chat.repository.UserRepository;
import com.example.chat.security.JwtUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redis;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtUtil jwtUtil, StringRedisTemplate redis) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.redis = redis;
    }

    public AuthResponse register(RegisterRequest request) {
        String username = request.username() == null ? "" : request.username().trim();
        String password = request.password() == null ? "" : request.password();
        String nickname = request.nickname() == null ? "" : request.nickname().trim();

        if (username.length() < 3 || username.length() > 32 || username.contains(" ")) {
            throw new ChatException(400, "INVALID_ACCOUNT", "Username must be 3-32 characters without spaces.");
        }
        if (password.length() < 6 || password.length() > 72) {
            throw new ChatException(400, "INVALID_ACCOUNT", "Password must be 6-72 characters.");
        }
        if (nickname.isEmpty() || nickname.length() > 32) {
            throw new ChatException(400, "INVALID_ACCOUNT", "Nickname must be 1-32 characters.");
        }
        if (users.findByUsername(username).isPresent()) {
            throw new ChatException(409, "USERNAME_EXISTS", "Username already exists.");
        }
        User user = users.save(new User(username, passwordEncoder.encode(password), nickname));
        return new AuthResponse(jwtUtil.generate(user), new UserDto(user.getId(), user.getUsername(), user.getNickname()));
    }

    public AuthResponse login(LoginRequest request) {
        String username = request.username() == null ? "" : request.username().trim();
        String password = request.password() == null ? "" : request.password();
        User user = users.findByUsername(username).orElse(null);
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ChatException(401, "BAD_CREDENTIALS", "Invalid username or password.");
        }
        return new AuthResponse(jwtUtil.generate(user), new UserDto(user.getId(), user.getUsername(), user.getNickname()));
    }

    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        long ttl = jwtUtil.ttlSeconds(token);
        if (ttl > 0) {
            redis.opsForValue().set(JwtUtil.blacklistKey(token), "1", Duration.ofSeconds(ttl));
        }
    }
}
