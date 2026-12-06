package com.github.pepega.authentication.exception.exceptions;

import com.github.pepega.authentication.exception.model.ExceptionCode;
import org.springframework.http.HttpStatus;

public class EmptyProviderId extends AppException {
    public EmptyProviderId() {
        super(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong during registration. Please try again later",
                "Provider id can't be empty",
                "Provider id",
                ExceptionCode.PROVIDER_ID
        );
    }
}
