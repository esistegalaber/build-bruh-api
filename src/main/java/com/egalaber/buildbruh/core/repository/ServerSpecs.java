package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Server;
import org.springframework.data.jpa.domain.Specification;

public class ServerSpecs {
    private ServerSpecs() {
    }

    public static Specification<Server> byName(String serverName) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("name"), serverName);
    }
}
