package com.egalaber.buildbruh

import com.egalaber.buildbruh.dsl.BuildBruhState
import groovy.transform.TypeChecked
import java.sql.Connection
import java.sql.DriverManager
import org.testcontainers.containers.JdbcDatabaseContainer

/**
 * What the API's specs add to build-bruh-dsl's {@link BuildBruhState}: the default state (the Teams test-team and
 * other-team, each with a token), the two Teams as chain starters, and the connection to the test database.
 * <p>
 * Implemented by {@link BaseBuildBruhSpec} and {@link BaseRestSpec}. A spec with more data overrides
 * {@code buildBruhState()} and chains its calls after the Team they belong to (README, "Specs and their database state"):
 * {@code testTeam().build('backend', 'main', 1).server('srv'); otherTeam().server('x')}.
 */
trait SpecState extends BuildBruhState {

    /** Declares the Team test-team with the token {@code specs} ({@link SpecCredentials#TEST_TOKEN_SECRET}). */
    BuildBruhState testTeam() {
        team('test-team').token('specs', secret: SpecCredentials.TEST_TOKEN_SECRET)
    }

    /** Declares the Team other-team with the token {@code specs} ({@link SpecCredentials#OTHER_TEAM_TOKEN_SECRET}). */
    BuildBruhState otherTeam() {
        team('other-team').token('specs', secret: SpecCredentials.OTHER_TEAM_TOKEN_SECRET)
    }

    /** The credentials only: both Teams with their tokens, and no data. */
    @TypeChecked
    void buildBruhState() {
        testTeam()
        otherTeam()
    }

    /** A connection to the test database, which is started if no spec has started it yet. */
    Connection buildBruhConnection() {
        JdbcDatabaseContainer database = TestDatabase.DATABASE
        if (!database.running) {
            database.start()
        }
        DriverManager.getConnection(database.jdbcUrl, database.username, database.password)
    }
}
