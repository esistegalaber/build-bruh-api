package com.egalaber.buildbruh.api.fault;


import org.springframework.http.HttpStatus;

public class DataNotFoundException extends BuildBruhException {
    public DataNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND, "not-found", "No such data");
    }
}
