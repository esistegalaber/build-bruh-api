package com.egalaber.buildbruh.api.fault;

import org.springframework.http.HttpStatus;

/** The JSON {@code data} of a build, a deployment or a build template is over the size limit. */
public class DataTooLargeException extends BuildBruhException {
    public DataTooLargeException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "invalid-request", "Your request was not valid.");
    }
}
