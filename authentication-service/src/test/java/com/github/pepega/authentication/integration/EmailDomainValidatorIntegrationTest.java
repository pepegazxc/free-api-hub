package com.github.pepega.authentication.integration;

import com.github.pepega.authentication.user.service.DnsLookUpService;
import com.github.pepega.authentication.user.service.EmailDomainValidatorService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = {EmailDomainValidatorService.class, DnsLookUpService.class})
@Tag("network")
public class EmailDomainValidatorIntegrationTest {

    @Autowired
    private EmailDomainValidatorService domainValidator;

    @Test
    void success_shouldReturnTrueForValidEmailDomain(){
        boolean result = domainValidator.isEmailDomainValid("example@yandex.ru");

        assertTrue(result);
    }

    @Test
    void failed_shouldReturnFalseForInvalidEmailDomain(){
        boolean result = domainValidator.isEmailDomainValid("example@example.ru");

        assertFalse(result
        );
    }
}
