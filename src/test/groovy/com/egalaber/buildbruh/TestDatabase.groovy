package com.egalaber.buildbruh

import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.containers.JdbcDatabaseContainer
import org.testcontainers.mariadb.MariaDBContainer
import org.testcontainers.mysql.MySQLContainer
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * The database started by Testcontainers for all Spring tests: MariaDB, MySQL or PostgreSQL, as the environment
 * variable {@code TEST_DB} says ({@code mariadb}, {@code mysql} or {@code postgresql}; unset means {@code postgresql}).
 * Pulled in with {@code @ImportTestcontainers(TestDatabase)}; {@code @ServiceConnection} points the
 * datasource at the container, overriding {@code spring.datasource.*} from application.properties.
 * The field is static, so one container is shared by every test context in the JVM.
 * The images come from the {@code test.mariadb.image}, {@code test.mysql.image} and
 * {@code test.postgresql.image} Maven properties
 * (set in pom.xml, passed via Surefire); there is no fallback in this class.
 */
class TestDatabase {
    static final String MARIADB = 'mariadb'
    static final String MYSQL = 'mysql'
    static final String POSTGRESQL = 'postgresql'

    @ServiceConnection
    static final JdbcDatabaseContainer DATABASE = choose(System.getenv('TEST_DB'))

    /**
     * The container for a {@code TEST_DB} value ({@code null} or blank: PostgreSQL).
     * @throws IllegalArgumentException for any other value, naming the allowed ones
     */
    static JdbcDatabaseContainer choose(String testDb) {
        switch (testDb?.trim() ?: POSTGRESQL) {
            case MARIADB:
                return new MariaDBContainer(image('test.mariadb.image'))
            case MYSQL:
                return new MySQLContainer(image('test.mysql.image'))
            case POSTGRESQL:
                return new PostgreSQLContainer(image('test.postgresql.image'))
            default:
                throw new IllegalArgumentException(
                        "Unknown TEST_DB '${testDb}': use '${MARIADB}', '${MYSQL}' or '${POSTGRESQL}' (unset means '${POSTGRESQL}')")
        }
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
