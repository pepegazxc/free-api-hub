package com.github.pepega.authentication.integration;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import com.github.pepega.authentication.unit.service.user.EmailDomainValidatorTest;

@SpringBootTest(classes = EmailDomainValidatorTest.class)
@Tag("network")
public class EmailDomainValidatorTest {
}
