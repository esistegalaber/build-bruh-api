package com.egalaber.buildbruh;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Picks the migration set from the database the app is connected to (issue #53): PostgreSQL has its own set
 * ({@code db/migration/postgresql}), MariaDB and MySQL share one ({@code db/migration/mysql}). Operators configure
 * nothing; a {@code spring.flyway.locations} they set themselves is left alone.
 * <p>
 * Every schema change adds the same version to both sets.
 */
@Component
class FlywayLocations implements FlywayConfigurationCustomizer {

    static final String MYSQL = "classpath:db/migration/mysql";
    static final String POSTGRESQL = "classpath:db/migration/postgresql";

    private static final String LOCATIONS_PROPERTY = "spring.flyway.locations";

    private final Environment environment;

    FlywayLocations(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void customize(FluentConfiguration configuration) {
        if (operatorSetLocations()) {
            return;
        }
        configuration.locations(locationFor(productName(configuration.getDataSource())));
    }

    /** Whether the operator set the locations, in any form: plain, list, indexed ({@code [0]}), YAML list or environment variable. */
    private boolean operatorSetLocations() {
        return Binder.get(environment)
                .bind(LOCATIONS_PROPERTY, Bindable.listOf(String.class))
                .isBound();
    }

    /** The location for a JDBC {@code databaseProductName}: PostgreSQL's own set, the MariaDB/MySQL set otherwise. */
    static String locationFor(String databaseProductName) {
        return "PostgreSQL".equals(databaseProductName) ? POSTGRESQL : MYSQL;
    }

    private static String productName(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            return connection.getMetaData().getDatabaseProductName();
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot tell which database the app is connected to", e);
        }
    }
}
