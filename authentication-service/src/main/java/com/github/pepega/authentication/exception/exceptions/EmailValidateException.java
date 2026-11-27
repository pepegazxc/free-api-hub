package com.github.pepega.authentication.exception.exceptions;

import com.github.pepega.authentication.exception.model.ExceptionCode;
import org.springframework.http.HttpStatus;

public class EmailValidateException extends AppException{
    public EmailValidateException(String message) {
        super(
                HttpStatus.BAD_REQUEST,
                message + " Please check the email and try again",
                "Check the logs for more information",
                "Invalid email",
                ExceptionCode.INVALID_EMAIL
        );
    }
}
