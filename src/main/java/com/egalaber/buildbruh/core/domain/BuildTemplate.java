package com.egalaber.buildbruh.core.domain;

import jakarta.persistence.Basic;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "build_template")
@Getter
@Setter
public class BuildTemplate extends TeamOwned implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Basic(optional = false)
    @Column(name = "project")
    private String project;

    @Basic(optional = false)
    @Column(name = "branch")
    private String branch;

    @Basic
    @Column(name = "build_number")
    private Long buildNumber;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "build_template_labels", joinColumns = @JoinColumn(name = "build_template_id"))
    private Map<String, String> labels = new TreeMap<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BuildTemplate that = (BuildTemplate) o;
        return Objects.equals(getProject(), that.getProject())
                && Objects.equals(getBranch(), that.getBranch())
                && Objects.equals(getBuildNumber(), that.getBuildNumber())
                && Objects.equals(getLabels(), that.getLabels());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getProject(), getBranch(), getBuildNumber(), getLabels());
    }
}
