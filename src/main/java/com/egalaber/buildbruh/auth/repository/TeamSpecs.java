package com.egalaber.buildbruh.auth.repository;

import com.egalaber.buildbruh.auth.domain.Team;
import org.springframework.data.jpa.domain.Specification;

public class TeamSpecs {
    private TeamSpecs() {}

    public static Specification<Team> byProvider(String provider) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("provider"), provider);
    }

    public static Specification<Team> byProviderId(String providerId) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("providerId"), providerId);
    }
}
