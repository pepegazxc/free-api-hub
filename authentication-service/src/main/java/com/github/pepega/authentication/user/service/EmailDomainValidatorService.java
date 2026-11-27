package com.github.pepega.authentication.user.service;

import com.github.pepega.authentication.exception.exceptions.EmailValidateException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.IDN;


@Service
@Slf4j
@RequiredArgsConstructor
public class EmailDomainValidatorService {

    private final DnsLookUpService dnsLookUpService;

    public boolean isEmailDomainValid(String email) {
        if (email == null || !email.contains("@")) {
            log.warn("Email doesn't contain a domain={}", email);
            return false;
        }
        String rawDomain = email.substring(email.indexOf('@') + 1).trim().toLowerCase();
        if (rawDomain.isEmpty()) {
            log.warn("Email domain is empty={}", email);
            return false;
        }

        int dotAfterDomain = rawDomain.lastIndexOf('.');
        if (dotAfterDomain <= 0 && dotAfterDomain >= rawDomain.length() - 1){
            log.warn("Email domain doesn't have a valid TLD={}", email);
            return false;
        }

        try {
            String asciiDomain = IDN.toASCII(rawDomain);
            return dnsLookUpService.checkMxRecordCached(asciiDomain);
        } catch (IllegalArgumentException e) {
            log.warn("Something went wrong while checking email domain. Email={}, message={}", email, e.getMessage(), e);
            return false;
        }
    }

}
