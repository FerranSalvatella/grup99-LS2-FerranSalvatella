package com.tecnocampus.LS2.protube_back.services;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidVideoUploadException extends RuntimeException {

    public InvalidVideoUploadException(String message) {
        super(message);
    }
}
