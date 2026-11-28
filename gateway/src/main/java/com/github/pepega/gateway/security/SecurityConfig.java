package com.github.pepega.gateway.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.util.WebUtils;

@Configuration
public class SecurityConfig {
    private static final String JWT_TOKEN_NAME="access_token";

    @Bean
    SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception{
        httpSecurity
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(request -> request
                        .requestMatchers(
                                HttpMethod.POST,
                                "api/v1/auth/registration"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(cookieTokenResolver())
                        .jwt(jwt -> {})
                );

        return httpSecurity.build();
    }

    @Bean
    BearerTokenResolver cookieTokenResolver(){
        DefaultBearerTokenResolver defaultBearerTokenResolver = new DefaultBearerTokenResolver();

        return (HttpServletRequest request) ->
        {
            Cookie cookie = WebUtils.getCookie(request, JWT_TOKEN_NAME);
            if (cookie != null && cookie.getValue().isBlank())
                return cookie.getValue();

            return defaultBearerTokenResolver.resolve(request);
        };
    }
}
