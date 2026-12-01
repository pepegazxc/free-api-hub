package com.github.pepega.authentication.user.web;

import com.github.pepega.authentication.security.cookie.AuthCookieFactory;
import com.github.pepega.authentication.user.dto.AuthTokens;
import com.github.pepega.authentication.user.dto.LoginRequest;
import com.github.pepega.authentication.user.dto.RegistrationRequest;
import com.github.pepega.authentication.user.service.AuthService;
import com.github.pepega.authentication.user.service.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.PublicKey;
import java.util.Base64;

@RestController
@Slf4j
@RequestMapping("api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {
    private static final String COOKIE_ACCESS_TOKEN_NAME="access_token";
    private static final String COOKIE_REFRESH_TOKEN_NAME="refresh_token";

    private final AuthService authService;
    private final AuthCookieFactory cookie;
    private final JwtService jwtService;
    private final PublicKey publicKey;

    @PostMapping("/login")
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest request){
        log.info("Authenticating user: {}", request.email());

        AuthTokens tokens = authService.login(request);

        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookie.accessCookie(tokens.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, cookie.refreshCookie(tokens.refreshToken()).toString())
                .build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = COOKIE_ACCESS_TOKEN_NAME, required = false) String accessToken
    ){
        if (accessToken == null || accessToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        authService.logout(accessToken);

        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookie.clearRefresh().toString())
                .header(HttpHeaders.SET_COOKIE, cookie.clearAccess().toString())
                .build();
    }

    @PostMapping("/registration")
    public ResponseEntity<Void> registration(@Valid @RequestBody RegistrationRequest request){
        log.info("Registering user: {}", request.email());

        AuthTokens tokens = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, cookie.accessCookie(tokens.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, cookie.refreshCookie(tokens.refreshToken()).toString())
                .build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<Void> refreshTokens(
            @CookieValue(name = COOKIE_REFRESH_TOKEN_NAME, required = false) String refreshToken
    ){
        if (refreshToken == null || refreshToken.isBlank()){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        AuthTokens newToken = jwtService.rotateTokens(refreshToken);

        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookie.accessCookie(newToken.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, cookie.refreshCookie(newToken.refreshToken()).toString())
                .build();
    }

    @GetMapping(value = "/public-key", produces = MediaType.TEXT_PLAIN_VALUE)
    public String getPublicKey(){
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

}
