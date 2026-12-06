package com.egalaber.buildbruh.api.fault

import java.lang.reflect.Method
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.web.method.annotation.ExceptionHandlerMethodResolver
import spock.lang.Specification

class BuildBruhExceptionHandlerSpec extends Specification {

    // TC3
    def "An ObjectOptimisticLockingFailureException is answered with 409 and the key conflict"() {
        given:
        BuildBruhExceptionHandler handler = new BuildBruhExceptionHandler()
        ObjectOptimisticLockingFailureException failure = new ObjectOptimisticLockingFailureException('Row was updated', new RuntimeException())

        when: 'the handler that Spring would pick for it gets it'
        Method method = new ExceptionHandlerMethodResolver(BuildBruhExceptionHandler).resolveMethodByThrowable(failure)
        method?.setAccessible(true)
        ResponseEntity<?> response = method?.invoke(handler, failure) as ResponseEntity<?>

        then: 'there is one'
        method != null

        and:
        response.statusCode == HttpStatus.CONFLICT
        response.body.key.value == 'conflict'
        response.body.message == 'The data was changed at the same time, try again'
    }
}
