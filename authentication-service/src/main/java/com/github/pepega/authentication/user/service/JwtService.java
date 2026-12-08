package com.github.pepega.authentication.user.service;

import com.github.pepega.authentication.exception.exceptions.TokenRotateException;
import com.github.pepega.authentication.exception.exceptions.UserNotFoundException;
import com.github.pepega.authentication.exception.exceptions.UserStatusException;
import com.github.pepega.authentication.security.jwt.JwtIssuer;
import com.github.pepega.authentication.security.jwt.JwtVerifier;
import com.github.pepega.authentication.security.model.TokenPayload;
import com.github.pepega.authentication.security.model.TokenType;
import com.github.pepega.authentication.user.dto.AuthTokens;
import com.github.pepega.authentication.user.entity.UserEntity;
import com.github.pepega.authentication.user.model.ProfileStatus;
import com.github.pepega.authentication.user.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class JwtService {

    private final JwtIssuer jwtIssuer;
    private final RedisService redisService;
    private final JwtVerifier jwtVerifier;
    private final UsersRepository usersRepository;

    public AuthTokens saveTokenForRegistered(UserEntity user){
        UUID userId = user.getId();
        String accessToken = jwtIssuer.generateAccessToken(userId);
        String refreshToken = jwtIssuer.generateRefreshToken(userId);

        redisService.saveRefreshToken(userId, refreshToken);
        log.info("Saved refresh token userId={}", userId);

        return new AuthTokens(
                accessToken, refreshToken
        );
    }

    public AuthTokens saveTokenForAuthenticatedUser(UserEntity user){
        UUID userId = user.getId();
        String accessToken = jwtIssuer.generateAccessToken(userId);
        String refreshToken = jwtIssuer.generateRefreshToken(userId);

        redisService.rotateRefreshToken(userId, refreshToken);
        log.info("Saved new refresh token for authenticated user={}", userId);

        return new AuthTokens(
                accessToken, refreshToken
        );
    }

    public AuthTokens rotateTokens(String refreshToken){
        TokenPayload payload = jwtVerifier.parse(refreshToken, TokenType.REFRESH_TOKEN);
        UUID userId = payload.userId();
        log.info("Rotating tokens for user={}, token jti={}", userId, payload.jti());

        UserEntity user = usersRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId.toString()));

        if (user.getStatus() == ProfileStatus.BLOCKED) {
            redisService.deleteToken(userId);
            throw new UserStatusException("User status is Blocked");
        }

        String newAccessToken = jwtIssuer.generateAccessToken(userId);
        String newRefreshToken = jwtIssuer.generateRefreshToken(userId);


        boolean result = redisService.rotateRefreshToken(
                    userId, newRefreshToken, refreshToken
            );
        if (Boolean.FALSE.equals(result)){
            redisService.deleteToken(userId);
            throw new TokenRotateException();
        }

        return new AuthTokens(
                newAccessToken, newRefreshToken
        );
    }

    public void revokeToken(String cookieAccessToken){
        TokenPayload accessTokenPayload = jwtVerifier.parse(cookieAccessToken, TokenType.ACCESS_TOKEN);
        UUID userId = accessTokenPayload.userId();
        UUID jti = accessTokenPayload.jti();
        long ttl = jwtVerifier.getExpirationTime(cookieAccessToken) - System.currentTimeMillis();
        log.info("Revoking token for user={}, jti={}", userId, jti);

        boolean result = redisService.revokeToken(userId, jti, ttl);

        if (Boolean.FALSE.equals(result)) {
            log.warn("Something went wrong while revoking tokens. User={}, jti={}", userId, jti);
            redisService.deleteToken(userId);
        }
    }
}
