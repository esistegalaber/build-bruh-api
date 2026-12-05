package com.egalaber.buildbruh.auth.repository;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.Token;
import org.springframework.data.jpa.domain.Specification;

public class TokenSpecs {
    private TokenSpecs() {}

    public static Specification<Token> byTeam(Team team) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("team"), team);
    }

    public static Specification<Token> bySecretHash(String secretHash) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("secretHash"), secretHash);
    }

    public static Specification<Token> notRevoked() {
        return (root, query, criteriaBuilder) -> criteriaBuilder.isNull(root.get("revokedAt"));
    }
}
