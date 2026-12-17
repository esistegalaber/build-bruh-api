package com.egalaber.buildbruh.dsl

import java.sql.Connection
import spock.lang.Shared
import spock.lang.Specification

/**
 * The base of a spec that needs database state: it declares the state once, in `setupSpec`, through
 * {@link BuildBruhState#buildBruhState()}, and before every test resets the database and writes that state on a connection
 * from {@link BuildBruhState#buildBruhConnection()}, which it closes after use. It neither commits the connection nor
 * changes its auto-commit mode. A spec's own `setup()` runs after the state is written.
 */
abstract class AbstractBuildBruhSpec extends Specification implements BuildBruhState {

    /** The declaration and the last write, shared by every test of the spec. */
    @Shared
    DeclaredState buildBruhShared

    def setupSpec() {
        buildBruhState()
        DeclaredState declared = getBuildBruhDeclared()
        declared.declaration.validate()
        buildBruhShared = declared
    }

    def setup() {
        setBuildBruhDeclared(buildBruhShared)
        Connection connection = buildBruhConnection()
        try {
            DatabaseReset.reset(connection)
            buildBruhShared.written(new StateWriter(connection).write(buildBruhShared.declaration))
        } finally {
            connection.close()
        }
    }
}
