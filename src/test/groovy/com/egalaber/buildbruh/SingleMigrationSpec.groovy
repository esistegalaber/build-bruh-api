package com.egalaber.buildbruh

import spock.lang.Specification

/** The schema is built by one Flyway migration: a later change adds the next one beside it. */
class SingleMigrationSpec extends Specification {

    // TC2 (guard)
    def "The migration folder holds only V1__Schema.sql"() {
        given:
        File root = new File(System.getProperty('basedir') ?: System.getProperty('user.dir'))
        File folder = new File(root, 'src/main/resources/db/migration')

        when:
        List<String> files = []
        folder.traverse(type: groovy.io.FileType.FILES) { files << folder.toPath().relativize(it.toPath()).toString() }

        then:
        folder.directory

        and:
        files.sort() == ['V1__Schema.sql']
    }
}
