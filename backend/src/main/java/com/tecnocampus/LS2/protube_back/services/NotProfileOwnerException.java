package com.tecnocampus.LS2.protube_back.services;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class NotProfileOwnerException extends RuntimeException {

    public NotProfileOwnerException() {
        super("You can only change your own profile");
    }
}
