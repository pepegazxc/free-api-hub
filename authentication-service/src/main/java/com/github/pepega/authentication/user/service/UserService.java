package com.github.pepega.authentication.user.service;

import com.github.pepega.authentication.exception.exceptions.UserNotFoundException;
import com.github.pepega.authentication.security.service.CustomUserDetails;
import com.github.pepega.authentication.security.service.HashService;
import com.github.pepega.authentication.user.entity.UserEntity;
import com.github.pepega.authentication.user.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UsersRepository usersRepository;
    private final HashService hashService;

    @Transactional(readOnly = true)
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        byte[] emailHash = Base64.getDecoder().decode(email);

        UserEntity user = usersRepository.getUserEntitiesByHashEmail(emailHash)
                .orElseThrow(() -> new UserNotFoundException("Login user by email"));

        return new CustomUserDetails(user);
    }

    private String normalizeString(String value){
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
