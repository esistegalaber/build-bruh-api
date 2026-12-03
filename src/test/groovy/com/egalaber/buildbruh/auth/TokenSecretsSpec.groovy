package com.egalaber.buildbruh.auth

import com.egalaber.buildbruh.auth.domain.Token
import spock.lang.Specification

/** What a Token gives away about its secret: nothing. */
class TokenSecretsSpec extends Specification {

    def "toString names the token but leaves out the hash of its secret"() {
        given:
        Token token = new Token(id: 7L, name: 'CI', prefix: 'abcd1234', secretHash: 'f' * 64)

        expect:
        token.toString() == "Token{id=7, name='CI', prefix='abcd1234'}"
        !token.toString().contains('f' * 64)
    }
}
