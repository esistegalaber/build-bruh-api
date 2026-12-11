package com.egalaber.buildbruh.auth;

import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Keeps the HTTP sessions' database transactions plain JDBC.
 * <p>
 * Spring Session JDBC loads a session inside a transaction of the application's transaction manager, here the
 * {@code JpaTransactionManager}, which opens a Hibernate session. Hibernate then asks {@link HibernateTenantResolver}
 * for the tenant, which reads the {@code SecurityContext}, which is stored in the session being loaded: the load
 * starts again, until the stack overflows. A transaction manager over the data source alone never opens a Hibernate
 * session. Spring Session uses a {@link TransactionOperations} bean of exactly this name, if there is one.
 */
@Configuration(proxyBeanMethods = false)
public class SessionStoreConfig {

    @Bean
    TransactionOperations springSessionTransactionOperations(DataSource dataSource) {
        return new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }
}
