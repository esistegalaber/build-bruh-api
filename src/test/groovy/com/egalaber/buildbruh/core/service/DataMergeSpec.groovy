package com.egalaber.buildbruh.core.service

import spock.lang.Specification

/** The deep merge of data (task merge-data). */
class DataMergeSpec extends Specification {

    // TC2
    def "Merging #rule: #patch into #base gives #merged"() {
        expect:
        DataMerge.merge(base, patch) == merged

        where:
        rule                                   | base                                | patch                       | merged
        'a null stores the key with null'      | [a: 1, b: 2]                        | [a: null]                   | [a: null, b: 2]
        'a null over an object'                | [a: [b: 1]]                         | [a: null]                   | [a: null]
        'a new key'                            | [a: 1]                              | [b: 2]                      | [a: 1, b: 2]
        'a scalar over a scalar'               | [a: 1]                              | [a: 'x']                    | [a: 'x']
        'an array replaces an array'           | [a: [1, 2, 3]]                      | [a: [9]]                    | [a: [9]]
        'an empty array replaces an array'     | [a: [1, 2, 3]]                      | [a: []]                     | [a: []]
        'an object replaces a scalar'          | [a: 1]                              | [a: [b: 2]]                 | [a: [b: 2]]
        'a scalar replaces an object'          | [a: [b: 2]]                         | [a: 1]                      | [a: 1]
        'an array replaces an object'          | [a: [b: 2]]                         | [a: [1]]                    | [a: [1]]
        'an object replaces an array'          | [a: [1]]                            | [a: [b: 2]]                 | [a: [b: 2]]
        'nested objects three levels deep'     | [a: [b: [c: 1, d: 2], e: 3], f: 4]  | [a: [b: [c: 9, g: 5]]]      | [a: [b: [c: 9, d: 2, g: 5], e: 3], f: 4]
        'an empty patch'                       | [a: [b: 1]]                         | [:]                         | [a: [b: 1]]
        'into empty data'                      | [:]                                 | [a: [b: 1]]                 | [a: [b: 1]]
    }
}
