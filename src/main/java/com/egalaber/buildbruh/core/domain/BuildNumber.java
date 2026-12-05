package com.egalaber.buildbruh.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import java.io.Serializable;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "build_number",
        indexes = {@Index(name = "idx_project_branch", columnList = "team_id,project,branch", unique = true)})
@Getter
@Setter
public class BuildNumber extends TeamOwned implements Serializable {

    public BuildNumber() {}

    public BuildNumber(String project, String branch) {
        this.project = project;
        this.branch = branch;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Optimistic lock: a write based on a stale read fails. Internal, not in the API models. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "project")
    private String project;

    @Column(name = "branch")
    private String branch;

    @Column(name = "number")
    private Long number = 0L;

    @Transient
    public void increment() {
        this.number++;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BuildNumber that = (BuildNumber) o;
        return Objects.equals(getProject(), that.getProject())
                && Objects.equals(getBranch(), that.getBranch())
                && Objects.equals(getNumber(), that.getNumber());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getProject(), getBranch(), getNumber());
    }

    @Override
    public String toString() {
        return "BuildNumber{" + "id="
                + id + ", project='"
                + project + '\'' + ", branch='"
                + branch + '\'' + ", counter="
                + number + '}';
    }
}
