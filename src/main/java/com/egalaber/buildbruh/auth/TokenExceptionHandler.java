package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.model.IExceptionInfo;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Answers the token endpoints' errors with the user contract's {@code IExceptionInfo}. It comes before the public
 * API's handler, which answers Spring's own request errors (an unreadable body, a missing or malformed parameter) in
 * another shape.
 */
@RestControllerAdvice(assignableTypes = TokenEndpointImpl.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class TokenExceptionHandler {

    @ExceptionHandler(TokenRequestException.class)
    ResponseEntity<IExceptionInfo> handleRequest(TokenRequestException e) {
        return ResponseEntity.status(e.status()).body(new IExceptionInfo(e.description(), e.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<IExceptionInfo> handleMissingParameter(MissingServletRequestParameterException e) {
        return handleRequest(TokenRequestException.invalid("The parameter " + e.getParameterName() + " is missing"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<IExceptionInfo> handleMalformedParameter(MethodArgumentTypeMismatchException e) {
        return handleRequest(TokenRequestException.invalid("The parameter " + e.getName() + " is not valid"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<IExceptionInfo> handleUnreadableBody() {
        return handleRequest(TokenRequestException.invalid("The request body is missing or not valid JSON"));
    }
}
