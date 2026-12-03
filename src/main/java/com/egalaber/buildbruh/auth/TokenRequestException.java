package com.egalaber.buildbruh.auth;

import org.springframework.http.HttpStatus;

/** A token request that is not allowed or not valid; answered with an {@code IExceptionInfo} of its status. */
class TokenRequestException extends RuntimeException {

    private final HttpStatus status;
    private final String description;

    private TokenRequestException(HttpStatus status, String description, String message) {
        super(message);
        this.status = status;
        this.description = description;
    }

    static TokenRequestException invalid(String message) {
        return new TokenRequestException(HttpStatus.BAD_REQUEST, "Your request was not valid.", message);
    }

    static TokenRequestException forbidden(String message) {
        return new TokenRequestException(HttpStatus.FORBIDDEN, "You are not a member of this organisation.", message);
    }

    static TokenRequestException notFound(String message) {
        return new TokenRequestException(HttpStatus.NOT_FOUND, "No such data", message);
    }

    HttpStatus status() {
        return status;
    }

    String description() {
        return description;
    }
}
