package com.egalaber.buildbruh.core.domain;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
        name = "build",
        indexes = {
            @Index(
                    name = "idx_build_project_branch_number",
                    columnList = "team_id,project,branch,build_number",
                    unique = true)
        })
@Getter
@Setter
public class Build extends TeamOwned implements Serializable {
    public Build() {}

    public Build(String project, String branch, Long buildNumber) {
        this.project = project;
        this.branch = branch;
        this.buildNumber = buildNumber;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Optimistic lock: a write based on a stale read fails. Internal, not in the API models. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Basic(optional = false)
    @Column(name = "project")
    private String project;

    @Basic(optional = false)
    @Column(name = "branch")
    private String branch;

    @Basic(optional = false)
    @Column(name = "build_number")
    private Long buildNumber;

    /** The free-form JSON data of CI. Not part of {@link #equals(Object)}: a build is identified by its number. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "data", nullable = false)
    private Map<String, Object> data = new HashMap<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Build build = (Build) o;
        return Objects.equals(getProject(), build.getProject())
                && Objects.equals(getBranch(), build.getBranch())
                && Objects.equals(getBuildNumber(), build.getBuildNumber());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getProject(), getBranch(), getBuildNumber());
    }

    @Override
    public String toString() {
        return "Build{" + "id="
                + id + ", project='"
                + project + '\'' + ", branch='"
                + branch + '\'' + ", buildNumber="
                + buildNumber + '}';
    }
}
