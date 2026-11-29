package com.tecnocampus.LS2.protube_back.services;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class NotVideoOwnerException extends RuntimeException {

    public NotVideoOwnerException() {
        super("You can only edit your own videos");
    }
}
