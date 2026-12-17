package com.egalaber.buildbruh.dsl

/** A mistake in a declaration, found before anything is written. The message names the culprit. */
class DeclarationException extends IllegalArgumentException {

    DeclarationException(String message) {
        super(message)
    }
}
