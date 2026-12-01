package com.github.pepega.authentication.user.service;

import com.github.pepega.authentication.exception.exceptions.RefreshTokenAlreadySavedException;
import com.github.pepega.authentication.security.config.JwtProperties;
import com.github.pepega.authentication.security.service.HashService;import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class RedisService {
    private static final String REFRESH_TOKEN_PREFIX="refresh_token:";
    private static final String BACKLIST_TOKEN_PREFIX="backlist:";

    private final RedisTemplate<String, byte[]> redisTemplate;
    private final RedisScript<Long> rotateTokenScript;
    private final RedisScript<Long> logoutScript;
    private final JwtProperties jwtProperties;
    private final HashService hashService;

    public void saveRefreshToken(UUID userId, String token){
        String key = REFRESH_TOKEN_PREFIX + userId;
        byte[] hashedToken = hashService.hash(token);

        Boolean saved = redisTemplate.opsForValue()
                .setIfAbsent(key, hashedToken, jwtProperties.refreshTtl());
        if(Boolean.FALSE.equals(saved)){
            throw new RefreshTokenAlreadySavedException();
        }
        log.info("Saved refresh token userId={}", userId);
    }

    public void rotateRefreshToken(UUID userId, String refreshToken){
        String key = REFRESH_TOKEN_PREFIX + userId;

        byte[] hashToken = hashService.hash(refreshToken);

        redisTemplate.opsForValue().set(key, hashToken, jwtProperties.refreshTtl());
        log.info("Saved new refresh token for authenticated user={}", userId);
    }

    public boolean rotateRefreshToken(UUID userId, String newToken,String oldToken){
        String key = REFRESH_TOKEN_PREFIX + userId;

       byte[] oldHashToken = hashService.hash(oldToken);
       byte[] newHashToken = hashService.hash(newToken);

       Long result = redisTemplate.execute(
               rotateTokenScript,
               List.of(key),
               oldHashToken, newHashToken, jwtProperties.refreshTtl().toMillis()
       );

       return Long.valueOf(1).equals(result);
    }

    public boolean revokeToken(UUID userId, UUID jti, long ttl){
        String refreshKey = REFRESH_TOKEN_PREFIX + userId;
        String backlistKey = BACKLIST_TOKEN_PREFIX + jti;

        Long result = redisTemplate.execute(
                logoutScript,
                List.of(refreshKey, backlistKey),
                ttl
        );

        return Long.valueOf(1).equals(result);
    }

    public void deleteToken(UUID userId){
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);
    }
}
