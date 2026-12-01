package com.egalaber.buildbruh

import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.containers.JdbcDatabaseContainer
import org.testcontainers.mariadb.MariaDBContainer
import org.testcontainers.mysql.MySQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * The database started by Testcontainers for all Spring tests: MariaDB or MySQL, as the environment variable
 * {@code TEST_DB} says ({@code mariadb} or {@code mysql}; unset means {@code mariadb}).
 * Pulled in with {@code @ImportTestcontainers(TestDatabase)}; {@code @ServiceConnection} points the
 * datasource at the container, overriding {@code spring.datasource.*} from application.properties.
 * The field is static, so one container is shared by every test context in the JVM.
 * The images come from the {@code test.mariadb.image} and {@code test.mysql.image} Maven properties
 * (set in pom.xml, passed via Surefire).
 */
class TestDatabase {
    static final String MARIADB = 'mariadb'
    static final String MYSQL = 'mysql'

    @ServiceConnection
    static final JdbcDatabaseContainer DATABASE = choose(System.getenv('TEST_DB'))

    /**
     * The container for a {@code TEST_DB} value ({@code null} or blank: MariaDB).
     * @throws IllegalArgumentException for any other value, naming the allowed ones
     */
    static JdbcDatabaseContainer choose(String testDb) {
        switch (testDb?.trim() ?: MARIADB) {
            case MARIADB:
                return new MariaDBContainer(
                        DockerImageName.parse(System.getProperty('test.mariadb.image', 'mariadb:12.3')))
            case MYSQL:
                return new MySQLContainer(
                        DockerImageName.parse(System.getProperty('test.mysql.image', 'mysql:9.7')))
            default:
                throw new IllegalArgumentException(
                        "Unknown TEST_DB '${testDb}': use '${MARIADB}' or '${MYSQL}' (unset means '${MARIADB}')")
        }
    }
}
