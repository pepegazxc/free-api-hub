package com.github.pepega.authentication.user.service;

import com.github.pepega.authentication.exception.exceptions.EmailAlreadyExistException;
import com.github.pepega.authentication.exception.exceptions.EmailValidateException;
import com.github.pepega.authentication.exception.exceptions.UsernameAlreadyExistException;
import com.github.pepega.authentication.security.service.CustomUserDetails;
import com.github.pepega.authentication.security.service.HashService;import com.github.pepega.authentication.user.dto.AuthTokens;
import com.github.pepega.authentication.user.dto.LoginRequest;
import com.github.pepega.authentication.user.dto.RegistrationRequest;
import com.github.pepega.authentication.user.entity.UserEntity;
import com.github.pepega.authentication.user.entity.UserIdentities;
import com.github.pepega.authentication.user.repository.UserIdentitiesRepository;
import com.github.pepega.authentication.user.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService{

    private final UsersRepository usersRepository;
    private final UserIdentitiesRepository userIdentitiesRepository;
    private final StringEncryptor encryptor;
    private final PasswordEncoder passwordEncoder;
    private final HashService hashService;
    private final JwtService jwtService;
    private final EmailDomainValidatorService domainValidatorService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthTokens register(RegistrationRequest request){
        String normalizedEmail = normalizeString(request.email());

        byte[] cipherEmail = Base64.getDecoder().decode(encryptor.encrypt(normalizedEmail));
        byte[] hashEmail = hashService.hash(normalizedEmail);
        String normalizedUsername = normalizeString(request.username());

        checkForExistences(normalizedEmail ,hashEmail, normalizedUsername);

        UserEntity user = UserEntity.register(
                normalizedUsername,
                hashEmail,
                cipherEmail,
                passwordEncoder.encode(request.password())
        );
        usersRepository.saveAndFlush(user);

        UserIdentities userIdentities = UserIdentities.registerLocal(user);

        userIdentitiesRepository.saveAndFlush(userIdentities);
        log.info("User registered, userId={}", user.getId());

        authenticateUser(user);

        return jwtService.saveTokenForRegistered(user);
    }

    public AuthTokens login(LoginRequest request){
        String normalizedEmail = normalizeString(request.email());
        String hashEmail = Base64.getEncoder().encodeToString(hashService.hash(normalizedEmail));

       Authentication auth = authenticateUser(hashEmail, request.password());

        CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
        UserEntity user = userDetails.getUserEntity();

        return jwtService.saveTokenForAuthenticatedUser(user);
    }

    public void logout(String cookieAccessToken){
        SecurityContextHolder.clearContext();
        jwtService.revokeToken(cookieAccessToken);
    }

    private void authenticateUser(UserEntity user){
        CustomUserDetails userDetails = new CustomUserDetails(user);
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private Authentication authenticateUser(String email, String password){
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        password
                )
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        return authentication;
    }

    private String normalizeString(String value){
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private void checkForExistences(String email, byte[] hashEmail, String username){
        if(!domainValidatorService.isEmailDomainValid(email)) throw new EmailValidateException("Something went wrong while checking email domain");
        if(usersRepository.existsByHashEmail(hashEmail)) throw new EmailAlreadyExistException();
        if(usersRepository.existsByUsername(username)) throw new UsernameAlreadyExistException(username);
    }

}
