package com.egalaber.buildbruh.auth;

/** The session has no signed-in user in Build Bruh: its stored user is gone, or it is not a GitHub sign-in. */
class NotSignedInException extends RuntimeException {

    NotSignedInException(String message) {
        super(message);
    }
}
