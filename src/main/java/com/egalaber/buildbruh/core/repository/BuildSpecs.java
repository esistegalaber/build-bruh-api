package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Build;
import com.egalaber.buildbruh.core.domain.Build_;
import java.util.Map;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.lang.NonNull;
import tools.jackson.databind.json.JsonMapper;

public class BuildSpecs {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private BuildSpecs() {}

    public static Specification<Build> allBuilds() {
        return (root, criteriaQuery, criteriaBuilder) -> criteriaBuilder.and(criteriaBuilder.conjunction());
    }

    public static Specification<Build> noBuilds() {
        return (root, criteriaQuery, criteriaBuilder) -> criteriaBuilder.and(criteriaBuilder.disjunction());
    }

    public static Specification<Build> findSpecificBuild(
            @NonNull String project, @NonNull String branch, Long buildNumber) {
        return (root, criteriaQuery, criteriaBuilder) -> criteriaBuilder.and(
                criteriaBuilder.equal(root.get(Build_.PROJECT), project),
                criteriaBuilder.equal(root.get(Build_.BRANCH), branch),
                criteriaBuilder.equal(root.get(Build_.BUILD_NUMBER), buildNumber));
    }

    public static Specification<Build> ofProject(String project) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.and(criteriaBuilder.equal(root.get(Build_.PROJECT), project));
    }

    public static Specification<Build> onBranch(String branch) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.and(criteriaBuilder.equal(root.get(Build_.BRANCH), branch));
    }

    /**
     * Builds whose {@code data} contains all keys and values of the filter, at any depth (PostgreSQL's {@code @>}).
     * Values match exactly, with their types, and an array matches when the build's array contains its elements.
     */
    public static Specification<Build> dataContains(Map<String, Object> data) {
        String json = JSON.writeValueAsString(data);
        return (root, criteriaQuery, criteriaBuilder) -> criteriaBuilder.isTrue(criteriaBuilder.function(
                JsonbContainsFunctionContributor.NAME,
                Boolean.class,
                root.get(Build_.DATA),
                criteriaBuilder.literal(json)));
    }

    public static Specification<Build> minBuildNumber(Long minBuildNumber) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.and(criteriaBuilder.gt(root.get(Build_.BUILD_NUMBER), minBuildNumber));
    }

    public static Specification<Build> maxBuildNumber(Long maxBuildNumber) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.and(criteriaBuilder.lt(root.get(Build_.BUILD_NUMBER), maxBuildNumber));
    }
}
