package com.egalaber.buildbruh.dsl

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.HexFormat

/** How the API stores a token's secret: its SHA-256 as hex, and the 8 characters after `bruh_` as the prefix. */
class Tokens {

    static final String PREFIX = 'bruh_'
    static final int PREFIX_LENGTH = 8

    static String hash(String secret) {
        HexFormat.of().formatHex(MessageDigest.getInstance('SHA-256').digest(secret.getBytes(StandardCharsets.UTF_8)))
    }

    static String prefix(String secret) {
        secret.substring(PREFIX.length(), PREFIX.length() + PREFIX_LENGTH)
    }
}
