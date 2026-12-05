package com.egalaber.buildbruh.core.repository;

import org.hibernate.boot.model.FunctionContributions;
import org.hibernate.boot.model.FunctionContributor;
import org.hibernate.type.StandardBasicTypes;

/**
 * Registers {@value #NAME}, which renders PostgreSQL's jsonb containment operator: {@code jsonb_contains_op(a, b)}
 * becomes {@code a @> cast(b as jsonb)}. Only the operator, not the {@code jsonb_contains()} function behind it, can
 * use a GIN index. Registered through {@code META-INF/services}.
 */
public class JsonbContainsFunctionContributor implements FunctionContributor {
    /** The name to call through {@code CriteriaBuilder.function(...)}: the first argument contains the second (JSON text). */
    public static final String NAME = "jsonb_contains_op";

    @Override
    public void contributeFunctions(FunctionContributions functionContributions) {
        functionContributions
                .getFunctionRegistry()
                .patternDescriptorBuilder(NAME, "(?1 @> cast(?2 as jsonb))")
                .setExactArgumentCount(2)
                .setInvariantType(functionContributions
                        .getTypeConfiguration()
                        .getBasicTypeRegistry()
                        .resolve(StandardBasicTypes.BOOLEAN))
                .register();
    }
}
