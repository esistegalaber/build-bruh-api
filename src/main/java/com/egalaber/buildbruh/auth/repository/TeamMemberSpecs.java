package com.egalaber.buildbruh.auth.repository;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.TeamMember;
import com.egalaber.buildbruh.auth.domain.User;
import java.util.Collection;
import org.springframework.data.jpa.domain.Specification;

public class TeamMemberSpecs {
    private TeamMemberSpecs() {}

    public static Specification<TeamMember> byTeam(Team team) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("team"), team);
    }

    public static Specification<TeamMember> byUser(User user) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("user"), user);
    }

    public static Specification<TeamMember> ofProvider(String provider) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("team").get("provider"), provider);
    }

    /** The Team's provider id is none of these; an empty collection excludes nothing. */
    public static Specification<TeamMember> providerIdNotIn(Collection<String> providerIds) {
        return (root, query, criteriaBuilder) -> providerIds.isEmpty()
                ? criteriaBuilder.conjunction()
                : criteriaBuilder.not(root.get("team").get("providerId").in(providerIds));
    }
}
