package com.egalaber.buildbruh

import java.util.regex.Pattern
import spock.lang.Specification

/** Specs declare their state with build-bruh-dsl: the shared SQL test data and the annotation that loaded it are gone. */
class NoTestDataSqlSpec extends Specification {

    // The names are built from parts, so that this file doesn't contain what it looks for
    private static final String TEST_DATA = 'test' + 'data.sql'
    private static final String SHINY_SHOP = 'shiny-shop-' + TEST_DATA
    private static final Pattern SQL_ANNOTATION = Pattern.compile('@' + 'Sql\\b')
    private static final Set<String> SKIPPED_FOLDERS = ['target', '.git', '.idea', 'node_modules'] as Set
    private static final Set<String> SOURCE_EXTENSIONS = ['groovy', 'java', 'sql', 'properties', 'yaml', 'yml', 'xml'] as Set

    // TC5 (guard)
    def "No test data SQL file, reference to one or SQL annotation remains in the repository"() {
        given:
        File root = new File(System.getProperty('basedir') ?: System.getProperty('user.dir'))
        List<File> files = []
        root.traverse(excludeNameFilter: { String name -> name in SKIPPED_FOLDERS }, type: groovy.io.FileType.FILES) { files << it }

        when:
        List<String> testDataFiles = files.findAll { it.name in [TEST_DATA, SHINY_SHOP] }.collect { relative(root, it) }
        List<String> mentions = files.findAll { it.path.contains('/src/') && it.name.substring(it.name.lastIndexOf('.') + 1) in SOURCE_EXTENSIONS }
                .findAll { it.text.contains(TEST_DATA) || SQL_ANNOTATION.matcher(it.text).find() }
                .collect { relative(root, it) }

        then:
        !files.isEmpty()

        and:
        testDataFiles == []

        and:
        mentions == []
    }

    private static String relative(File root, File file) {
        root.toPath().relativize(file.toPath()).toString()
    }
}
