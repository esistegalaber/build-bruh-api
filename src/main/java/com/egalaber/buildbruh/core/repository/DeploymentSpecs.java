package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Deployment;
import com.egalaber.buildbruh.core.domain.Deployment_;
import com.egalaber.buildbruh.core.domain.Server_;
import java.util.Map;
import org.springframework.data.jpa.domain.Specification;
import tools.jackson.databind.json.JsonMapper;

public class DeploymentSpecs {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private DeploymentSpecs() {}

    public static Specification<Deployment> allDeployments() {
        return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    }

    public static Specification<Deployment> onServer(String serverName) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get(Deployment_.server).get(Server_.NAME), serverName);
    }

    /**
     * Deployments whose own {@code data} contains all keys and values of the filter, at any depth (PostgreSQL's
     * {@code @>}). Values match exactly, with their types, and an array matches when the deployment's array contains
     * its elements.
     */
    public static Specification<Deployment> dataContains(Map<String, Object> data) {
        String json = JSON.writeValueAsString(data);
        return (root, query, criteriaBuilder) -> criteriaBuilder.isTrue(criteriaBuilder.function(
                JsonbContainsFunctionContributor.NAME,
                Boolean.class,
                root.get(Deployment_.DATA),
                criteriaBuilder.literal(json)));
    }
}
