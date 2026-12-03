package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.Token;

/** A freshly created token with its secret, the only place the secret exists. */
public record CreatedToken(Token token, String secret) {}
