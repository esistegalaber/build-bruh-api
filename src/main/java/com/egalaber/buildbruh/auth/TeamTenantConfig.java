package com.egalaber.buildbruh.auth;

import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires {@link HibernateTenantResolver}, which wraps {@link TeamTenantResolver}, into Hibernate. */
@Configuration(proxyBeanMethods = false)
public class TeamTenantConfig {

    @Bean
    HibernatePropertiesCustomizer teamTenantCustomizer(TeamTenantResolver resolver) {
        return properties -> properties.put(
                AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, new HibernateTenantResolver(resolver));
    }
}
