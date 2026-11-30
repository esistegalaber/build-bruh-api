package com.egalaber.buildbruh.api.fault;

import org.springframework.http.HttpStatus;

public class InvalidRequestException extends BuildBruhException {
    public InvalidRequestException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "invalid-request", "Your request was not valid.");
    }
}
