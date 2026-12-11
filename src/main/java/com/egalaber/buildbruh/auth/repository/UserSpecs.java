package com.egalaber.buildbruh.auth.repository;

import com.egalaber.buildbruh.auth.domain.User;
import org.springframework.data.jpa.domain.Specification;

public class UserSpecs {
    private UserSpecs() {}

    public static Specification<User> byProvider(String provider) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("provider"), provider);
    }

    public static Specification<User> byProviderUserId(String providerUserId) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("providerUserId"), providerUserId);
    }
}
