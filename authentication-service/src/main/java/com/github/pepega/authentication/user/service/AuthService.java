package com.github.pepega.authentication.user.service;

import com.github.pepega.authentication.exception.exceptions.EmailAlreadyExistException;
import com.github.pepega.authentication.exception.exceptions.EmailValidateException;
import com.github.pepega.authentication.exception.exceptions.UsernameAlreadyExistException;
import com.github.pepega.authentication.security.service.HashService;import com.github.pepega.authentication.user.dto.AuthTokens;import com.github.pepega.authentication.user.dto.RegistrationRequest;
import com.github.pepega.authentication.user.entity.UserEntity;
import com.github.pepega.authentication.user.entity.UserIdentities;
import com.github.pepega.authentication.user.repository.UserIdentitiesRepository;
import com.github.pepega.authentication.user.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

    private final UsersRepository usersRepository;
    private final UserIdentitiesRepository userIdentitiesRepository;
    private final StringEncryptor encryptor;
    private final PasswordEncoder passwordEncoder;
    private final HashService hashService;
    private final JwtService jwtService;
    private final EmailDomainValidatorService domainValidatorService;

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

        UserIdentities userIdentities = UserIdentities.registerLocal(user);

        userIdentitiesRepository.saveAndFlush(userIdentities);
        usersRepository.saveAndFlush(user);
        log.info("User registered, userId={}", user.getId());

        return jwtService.saveTokens(user);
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
