package com.github.pepega.authentication.security.handler;

import com.github.pepega.authentication.security.cookie.AuthCookieFactory;
import com.github.pepega.authentication.security.jwt.JwtIssuer;
import com.github.pepega.authentication.security.service.CustomUserDetails;
import com.github.pepega.authentication.user.entity.UserEntity;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class AuthenticationOAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtIssuer jwtIssuer;
    private final AuthCookieFactory cookieFactory;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        CustomUserDetails savedUser = (CustomUserDetails) authentication.getPrincipal();
        UserEntity user = savedUser.getUserEntity();

        String accessToken = jwtIssuer.generateAccessToken(user.getId());
        String refreshToken = jwtIssuer.generateRefreshToken(user.getId());

        response.addHeader(HttpHeaders.SET_COOKIE, cookieFactory.accessCookie(accessToken).toString());
        response.addHeader(HttpHeaders.SET_COOKIE, cookieFactory.refreshCookie(refreshToken).toString());

        getRedirectStrategy().sendRedirect(request, response, "/");
    }
}
