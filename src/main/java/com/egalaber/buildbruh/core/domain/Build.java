package com.egalaber.buildbruh.core.domain;

import jakarta.persistence.Basic;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import lombok.Getter;
import lombok.Setter;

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

    @Basic(optional = false)
    @Column(name = "project")
    private String project;

    @Basic(optional = false)
    @Column(name = "branch")
    private String branch;

    @Basic(optional = false)
    @Column(name = "build_number")
    private Long buildNumber;

    @OneToMany(mappedBy = "build", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private Set<BuildLabel> labels = new TreeSet<>();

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
