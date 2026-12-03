package com.egalaber.buildbruh

import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.containers.JdbcDatabaseContainer
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * The PostgreSQL database started by Testcontainers for all Spring tests.
 * Pulled in with {@code @ImportTestcontainers(TestDatabase)}; {@code @ServiceConnection} points the
 * datasource at the container, overriding {@code spring.datasource.*} from application.properties.
 * The field is static, so one container is shared by every test context in the JVM.
 * The image comes from the {@code test.postgresql.image} Maven property
 * (set in pom.xml, passed via Surefire); there is no fallback in this class.
 * A leftover {@code TEST_DB} environment variable from earlier versions is ignored.
 */
class TestDatabase {

    @ServiceConnection
    static final JdbcDatabaseContainer DATABASE = choose(System.getenv('TEST_DB'))

    /**
     * The PostgreSQL container, whatever {@code TEST_DB} says: the argument is ignored.
     */
    static JdbcDatabaseContainer choose(String ignoredTestDb) {
        new PostgreSQLContainer(image('test.postgresql.image'))
    }

    /** The image the pom names (passed to Surefire as a system property); no fallback, so the pom stays the one place. */
    private static DockerImageName image(String property) {
        String image = System.getProperty(property)
        if (!image?.trim()) {
            throw new IllegalStateException(
                    "The system property '${property}' is not set: it comes from the pom (Surefire's systemPropertyVariables)")
        }
        DockerImageName.parse(image.trim())
    }
}
