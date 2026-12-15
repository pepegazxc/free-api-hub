package com.github.pepega.authentication.unit.service.user;

import com.github.pepega.authentication.user.service.DnsLookUpService;
import com.github.pepega.authentication.user.service.EmailDomainValidatorService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailDomainValidatorTest {

    @Mock
    DnsLookUpService dnsLookUpService;

    @InjectMocks
    EmailDomainValidatorService emailDomainValidatorService;

    @Test
    void success_shouldValidateEmailDomain(){
        String email = "email@gmail.com";

        when(dnsLookUpService.checkMxRecordCached(anyString())).thenReturn(true);

        boolean result = emailDomainValidatorService.isEmailDomainValid(email);

        assertTrue(result);
        verify(dnsLookUpService).checkMxRecordCached(anyString());
    }

    @Test
    void failed_shouldReturnFalseBecauseOfEmptyEmail(){
        String email = null;

        boolean result = emailDomainValidatorService.isEmailDomainValid(email);

        assertFalse(result);
    }

    @Test
    void failed_shouldReturnFalseBecauseOfEmailWithoutDomain(){
        String email = "emailemail.com";

        boolean result = emailDomainValidatorService.isEmailDomainValid(email);

        assertFalse(result);
    }

    @Test
    void failed_shouldReturnFalseBecauseOfInvalidTLD(){
        String email = "email@gmail.";

        boolean result = emailDomainValidatorService.isEmailDomainValid(email);

        assertFalse(result);
    }
}
