package com.github.pepega.authentication.security.config;

import com.github.pepega.authentication.security.handler.AuthenticationOAuth2SuccessHandler;
import com.github.pepega.authentication.security.jwt.JwtAuthenticationFilter;
import com.github.pepega.authentication.security.jwt.JwtVerifier;
import com.github.pepega.authentication.security.service.CustomOAuth2UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;import org.springframework.security.web.authentication.HttpStatusEntryPoint;import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.util.WebUtils;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfiguration {
    private static final String JWT_TOKEN_NAME="access_token";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           JwtVerifier jwtVerifier,
                                           CustomOAuth2UserService customOAuth2UserService,
                                           AuthenticationOAuth2SuccessHandler successHandler) throws Exception{
        http
                .cors(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(true)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                HttpMethod.POST,
                                "api/v1/auth/registration",
                                "api/v1/auth/logout"
                        )
                        .permitAll()
                        .anyRequest().authenticated()
                )                .exceptionHandling(e -> e
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new JwtAuthenticationFilter(jwtVerifier),
                        UsernamePasswordAuthenticationFilter.class)
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(cookieBearerTokenResolver())
                        .jwt(jwt -> {})
                )
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService))
                        .successHandler(successHandler)
                );

        return http.build();
    }

    @Bean
    BearerTokenResolver cookieBearerTokenResolver(){
        DefaultBearerTokenResolver defaultBearerTokenResolver = new DefaultBearerTokenResolver();

        return (HttpServletRequest request) -> {
            Cookie cookie = WebUtils.getCookie(request, JWT_TOKEN_NAME);
            if (cookie != null && cookie.getValue().isBlank())
                return cookie.getValue();

            return defaultBearerTokenResolver.resolve(request);
        };
    }

    @Bean
    PasswordEncoder passwordEncoder(){
        return new Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);
    }
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception{
        return config.getAuthenticationManager();
    }
}
