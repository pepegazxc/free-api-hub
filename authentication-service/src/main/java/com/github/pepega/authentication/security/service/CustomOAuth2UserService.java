package com.github.pepega.authentication.security.service;

import com.github.pepega.authentication.user.entity.UserEntity;
import com.github.pepega.authentication.user.entity.UserIdentities;
import com.github.pepega.authentication.user.model.ProviderName;
import com.github.pepega.authentication.user.repository.UserIdentitiesRepository;
import com.github.pepega.authentication.user.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UsersRepository usersRepository;
    private final UserIdentitiesRepository userIdentitiesRepository;
    private final HashService hashService;
    private final StringEncryptor encryptor;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        log.info("Processing user registration via OAuth2 provider");
        OAuth2User oAuth2User = super.loadUser(request);
        Map<String, Object> userMap = oAuth2User.getAttributes();

        String yandexId = (String) userMap.get("id");
        String email = (String) userMap.get("default_email");
        String firstName = (String) userMap.get("first_name");

        byte[] hashEmail = hashService.hash(email);
        byte[] cipherEmail = Base64.getDecoder().decode(encryptor.encrypt(email));
        String hashPassword = passwordEncoder.encode(UUID.randomUUID().toString());

        UserEntity user = processOauth2User(ProviderName.YANDEX, yandexId, firstName, hashEmail, cipherEmail, hashPassword);

        return oAuth2User;
    }

    private UserEntity processOauth2User(ProviderName providerName, String providerId, String firstName, byte[] hashEmail, byte[] cipherEmail, String hashPassword){
        Optional<UserIdentities> existingUser =
                userIdentitiesRepository.findByProviderAndProviderUserId(providerName, providerId);

        if (existingUser.isPresent()){
            log.info("Found existing user with provider={}. User provider id={}", providerName, providerId);
            return existingUser.get().getUser();
        }

        UserEntity user = usersRepository.findByHashEmail(hashEmail)
                        .orElseGet(() -> {
                UserEntity newUser = UserEntity.register(
                firstName,
                hashEmail,
                cipherEmail,
                hashPassword
                );
                return usersRepository.saveAndFlush(newUser);
                        });

        UserIdentities userIdentities = UserIdentities.registerYandex(
                user,
                providerId
        );
        userIdentitiesRepository.saveAndFlush(userIdentities);
        log.info("Registered new user via OAuth2. Provider={}, user provider id={}, user id={}", providerName, providerId, user.getId());

        return user;
    }
}
