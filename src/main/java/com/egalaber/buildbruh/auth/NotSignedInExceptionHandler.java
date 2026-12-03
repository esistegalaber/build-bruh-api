package com.egalaber.buildbruh.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Answers {@link NotSignedInException} with an empty 401, as the user contract says: no {@code IExceptionInfo}. For
 * the user and the token endpoints.
 */
@RestControllerAdvice(assignableTypes = {UserEndpointImpl.class, TokenEndpointImpl.class})
class NotSignedInExceptionHandler {

    @ExceptionHandler(NotSignedInException.class)
    ResponseEntity<Void> handleNotSignedIn() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
