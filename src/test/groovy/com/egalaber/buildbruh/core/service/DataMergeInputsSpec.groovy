package com.egalaber.buildbruh.core.service

import spock.lang.Specification

/** What the deep merge does with its inputs (task merge-data): missing data, and never changing what it reads. */
class DataMergeInputsSpec extends Specification {

    def "A missing base or patch is treated as empty data"() {
        expect:
        DataMerge.merge(null, [a: 1]) == [a: 1]
        DataMerge.merge([a: 1], null) == [a: 1]
        DataMerge.merge(null, null) == [:]
    }

    def "Merging changes neither the base nor the patch, and the result shares no nested object with them"() {
        given:
        Map base = [a: [b: 1], keep: [c: 2]]
        Map patch = [a: [d: 3], fresh: [e: 4]]

        when:
        Map merged = DataMerge.merge(base, patch)
        merged.a.b = 99
        merged.fresh.e = 99
        merged.keep.c = 99

        then:
        base == [a: [b: 1], keep: [c: 2]]
        patch == [a: [d: 3], fresh: [e: 4]]
    }
}
