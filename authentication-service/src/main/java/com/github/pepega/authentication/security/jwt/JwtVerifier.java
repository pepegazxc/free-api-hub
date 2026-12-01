package com.github.pepega.authentication.security.jwt;

import com.github.pepega.authentication.exception.exceptions.InvalidTokenException;
import com.github.pepega.authentication.exception.exceptions.WrongTokenTypeException;
import com.github.pepega.authentication.security.model.TokenPayload;
import com.github.pepega.authentication.security.model.TokenType;
import com.github.pepega.authentication.security.config.JwtProperties;
import io.jsonwebtoken.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.PublicKey;
import java.util.Date;
import java.util.UUID;

@Component
@Slf4j
public class JwtVerifier {

    private final JwtParser parser;

    public JwtVerifier(JwtProperties properties, PublicKey publicKey) {
        this.parser = Jwts.parser()
                .verifyWith(publicKey)
                .requireIssuer(properties.issuer())
                .build();
    }


    public TokenPayload parse(String token, TokenType expectedType){
        try{
            Claims claims = parser.parseSignedClaims(token).getPayload();

            String type = claims.get(TokenType.CLAIM, String.class);
            if (!expectedType.name().equals(type)){
                throw new WrongTokenTypeException("Wrong token type");
            }
            if (claims.getExpiration() == null || claims.getId() == null) {
                throw new InvalidTokenException("Missing exp or jti");
            }

            return new TokenPayload(
                    UUID.fromString(claims.getSubject()),
                    expectedType,
                    UUID.fromString(claims.getId())
            );
        } catch (JwtException | IllegalArgumentException e){
            log.error("Jwt token exception occurred: message={}", e.getMessage(), e);
            throw new InvalidTokenException("Invalid token");
        }
    }

    public long getExpirationTime(String token){
        try{
            Claims claims = parser.parseSignedClaims(token).getPayload();
            Date expiration = claims.getExpiration();
            return expiration != null ? expiration.getTime(): 0L;
        }catch (ExpiredJwtException e){
            log.warn("Jwt token already expired", e.getMessage(), e);
            return 0L;
        }
    }


}
