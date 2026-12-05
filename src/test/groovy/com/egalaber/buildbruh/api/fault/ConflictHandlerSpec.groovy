package com.egalaber.buildbruh.api.fault

import jakarta.persistence.OptimisticLockException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import spock.lang.Specification

class ConflictHandlerSpec extends Specification {

    def "A JPA OptimisticLockException is answered with 409 and the key conflict too"() {
        when:
        ResponseEntity<?> response = new BuildBruhExceptionHandler().handleConflict(new OptimisticLockException('stale'))

        then:
        response.statusCode == HttpStatus.CONFLICT
        response.body.key.value == 'conflict'
        response.body.message == 'The data was changed at the same time, try again'
    }
}
