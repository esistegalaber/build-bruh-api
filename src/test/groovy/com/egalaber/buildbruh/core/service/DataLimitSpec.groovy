package com.egalaber.buildbruh.core.service

import com.egalaber.buildbruh.api.fault.DataTooLargeException
import groovy.json.JsonOutput
import spock.lang.Specification

/** The size limit of the JSON data (task store-data). */
class DataLimitSpec extends Specification {

    private static Map dataOfSize(int bytes) {
        Map data = [pad: 'x' * (bytes - 10)]
        assert JsonOutput.toJson(data).bytes.length == bytes
        data
    }

    def "No data, null data and data at the limit are accepted"() {
        when:
        DataLimit.check(data, 'build')

        then:
        noExceptionThrown()

        where:
        data << [null, [:], dataOfSize(DataLimit.MAX_BYTES)]
    }

    def "Data one byte over the limit is refused, naming 64 KiB and what carries the data"() {
        when:
        DataLimit.check(dataOfSize(DataLimit.MAX_BYTES + 1), 'build template')

        then:
        DataTooLargeException e = thrown()
        e.message.contains('64 KiB')
        e.message.contains('build template')
        e.status.value() == 400
        e.key == 'invalid-request'
    }

    def "The limit counts bytes, not characters"() {
        given: 'a string of 2-byte characters whose JSON is over 64 KiB in bytes but under it in characters'
        Map data = [pad: 'é' * (DataLimit.MAX_BYTES / 2 as int)]

        when:
        DataLimit.check(data, 'deployment')

        then:
        thrown(DataTooLargeException)
    }
}
