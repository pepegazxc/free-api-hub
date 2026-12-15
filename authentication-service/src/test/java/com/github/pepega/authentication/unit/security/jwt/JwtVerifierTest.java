package com.github.pepega.authentication.unit.security.jwt;

import com.github.pepega.authentication.exception.exceptions.InvalidTokenException;
import com.github.pepega.authentication.exception.exceptions.WrongTokenTypeException;
import com.github.pepega.authentication.security.jwt.JwtIssuer;
import com.github.pepega.authentication.security.jwt.JwtVerifier;
import com.github.pepega.authentication.security.model.TokenPayload;
import com.github.pepega.authentication.security.model.TokenType;
import io.jsonwebtoken.*;
import org.junit.jupiter.api.*;
import com.github.pepega.authentication.security.config.JwtProperties;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;


public class JwtVerifierTest {
    private static KeyPair validKeys;
    private static KeyPair foreignKeys;


    private JwtParser parser;
    private PublicKey publicKey;
    private JwtProperties properties;

    private JwtVerifier jwtVerifier;
    private JwtIssuer jwtIssuer;

    @BeforeAll
    static void generateKeys() throws Exception {
        KeyPairGenerator validGen = KeyPairGenerator.getInstance("RSA");
        validGen.initialize(2048);
        KeyPairGenerator foreignGen = KeyPairGenerator.getInstance("RSA");
        foreignGen.initialize(2048);

        validKeys = validGen.generateKeyPair();
        foreignKeys = foreignGen.generateKeyPair();
    }


    @BeforeEach
    void setUp(){
        properties = new JwtProperties("test", Duration.ofMinutes(15), Duration.ofDays(30), null , null);

        jwtVerifier = new JwtVerifier( properties, validKeys.getPublic());
        jwtIssuer = new JwtIssuer(validKeys.getPrivate(), properties);
    }


    public Claims parse(String token) {
        return  Jwts.parser()
                .verifyWith(publicKey)
                .requireIssuer("test")
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private JwtBuilder validToken() {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer("test")
                .subject("42")
                .claim("token_type", "ACCESS_TOKEN")
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofMinutes(15))));
    }

    private String sign(JwtBuilder builder) {
        return builder.signWith(validKeys.getPrivate(), Jwts.SIG.RS256).compact();
    }

    @Test
    public void accessToken_success_shouldCorrectlyVerifyToken() {
        String uuid = UUID.randomUUID().toString();
        String token = sign(validToken().subject(uuid).id(uuid));

        TokenPayload result = jwtVerifier.parse(token, TokenType.ACCESS_TOKEN);

        assertEquals(UUID.fromString(uuid), result.userId());
        assertEquals(UUID.fromString(uuid), result.jti());
    }

    @Test
    public void refreshToken_success_shouldCorrectlyVerifyToken() {
        String uuid = UUID.randomUUID().toString();
        String token = sign(validToken()
                .subject(uuid)
                .id(uuid)
                .claim("token_type", "REFRESH_TOKEN"));

        TokenPayload result = jwtVerifier.parse(token, TokenType.REFRESH_TOKEN);

        assertEquals(UUID.fromString(uuid), result.userId());
        assertEquals(UUID.fromString(uuid), result.jti());
    }

    @Test
    public void refreshToken_failed_shouldReturnExceptionBecauseOfIncorrectType() {
        String token = sign(validToken()
                .claim("token_type", "REFRESH_TOKEN"));

        assertThrows(WrongTokenTypeException.class,
                () -> jwtVerifier.parse(token, TokenType.ACCESS_TOKEN));
    }

    @Test
    public void accessToken_failed_shouldReturnExceptionBecauseOfExpirationDate() {
        String token = sign(validToken()
                .expiration(Date.from(Instant.now().minusSeconds(60))));

        assertThrows(InvalidTokenException.class,
                () -> jwtVerifier.parse(token, TokenType.ACCESS_TOKEN));
    }

    @Test
    public void accessToken_failed_shouldReturnExceptionBecauseOfIncorrectType() {
        String token = sign(validToken());

        assertThrows(WrongTokenTypeException.class,
                () -> jwtVerifier.parse(token, TokenType.REFRESH_TOKEN));
    }

    @Test
    public void accessToken_failed_shouldReturnExceptionBecauseOfForeignSignKey(){
        String token = sign(validToken()
                .issuer("evil"));

        assertThrows(InvalidTokenException.class,
                () -> jwtVerifier.parse(token, TokenType.ACCESS_TOKEN));
    }

    @Test
    public void accessToken_failed_shouldReturnExceptionBecauseOfIncorrectSubject(){
        String token = sign(validToken()
                .subject("evil"));

        assertThrows(InvalidTokenException.class,
                () -> jwtVerifier.parse(token, TokenType.ACCESS_TOKEN));
    }

    @Test
    public void accessToken_failed_shouldReturnExceptionBecauseOfInvalidToken(){
        String token = "test";

        assertThrows(InvalidTokenException.class,
                () -> jwtVerifier.parse(token, TokenType.ACCESS_TOKEN));
    }

    @Test
    public void accessToken_failed_shouldReturnExceptionBecauseOfWrongTokenType(){
        String token = sign(validToken()
                .claim("token_type", "ACCESS_TOKEN"));

        assertThrows(WrongTokenTypeException.class,
                () -> jwtVerifier.parse(token, TokenType.REFRESH_TOKEN));
    }

    @Test
    public void accessToken_failed_shouldReturnExceptionBecauseOfForeignSign(){
        String token = sign(validToken()
                .signWith(foreignKeys.getPrivate()));

        assertThrows(WrongTokenTypeException.class,
                () -> jwtVerifier.parse(token, TokenType.REFRESH_TOKEN));
    }
}
