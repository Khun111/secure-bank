package com.example.authentication.service;

import com.example.authentication.util.JwtUtil;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Date;
import java.util.Map;

@Service
public class TokenService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final JwtUtil jwtUtil;

    public TokenService(RedisTemplate<String, Object> redisTemplate, JwtUtil jwtUtil) {
        this.redisTemplate = redisTemplate;
        this.jwtUtil = jwtUtil;
    }

    // ---- Refresh Token Handling ----
    public void storeRefreshToken(String username, String refreshToken) {
        Date expiry = jwtUtil.getExpiry(refreshToken);
        long ttl = (expiry.getTime() - System.currentTimeMillis()) / 1000;
        redisTemplate.opsForValue().set("refresh:" + username, refreshToken, Duration.ofSeconds(ttl));
    }

    public boolean validateRefreshToken(String username, String refreshToken) {
        Object stored = redisTemplate.opsForValue().get("refresh:" + username);
        return stored != null && stored.equals(refreshToken) && !jwtUtil.isExpired(refreshToken);
    }

    public Map<String, String> generateTokens(String username, Map<String, Object> claims) {
        String accessToken = jwtUtil.generateAccessToken(username, claims);
        String refreshToken = jwtUtil.generateRefreshToken(username, claims);
        storeRefreshToken(username, refreshToken);
        return Map.of("accessToken", accessToken, "refreshToken", refreshToken);
    }

    // ---- Access Token Blacklist ----
    public void blacklistAccessToken(String token) {
        String jti = jwtUtil.getJti(token);
        Date expiry = jwtUtil.getExpiry(token);
        long ttl = (expiry.getTime() - System.currentTimeMillis()) / 1000;
        redisTemplate.opsForValue().set("blacklist:" + jti, "1", Duration.ofSeconds(ttl));
    }

    public boolean isAccessTokenBlacklisted(String token) {
        return redisTemplate.hasKey("blacklist:" + jwtUtil.getJti(token));
    }

    // ---- OTP Handling ----
    public void storeOtp(String email, String otp, long seconds) {
        System.out.println("Storing OTP for email: " + email); // Debugging line
        redisTemplate.opsForValue().set("otp:" + email, otp, Duration.ofSeconds(seconds));
    }

    public String getOtp(String email) {
        Object otp = redisTemplate.opsForValue().get("otp:" + email);
        return otp != null ? otp.toString() : null;
    }

    public void deleteOtp(String email) {
        redisTemplate.delete("otp:" + email);
    }
}
