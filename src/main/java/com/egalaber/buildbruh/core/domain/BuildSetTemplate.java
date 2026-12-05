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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "build_set_template",
        indexes = {@Index(name = "unq_env_name", columnList = "team_id,name", unique = true)})
@Getter
@Setter
public class BuildSetTemplate extends TeamOwned implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Optimistic lock: a write based on a stale read fails. Internal, not in the API models. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Basic(optional = false)
    private String name;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "build_set_template_id", nullable = false)
    private List<BuildTemplate> buildTemplates = new ArrayList<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BuildSetTemplate that = (BuildSetTemplate) o;
        return Objects.equals(getName(), that.getName())
                && Objects.equals(getBuildTemplates(), that.getBuildTemplates());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getName(), getBuildTemplates());
    }

    @Override
    public String toString() {
        return "BuildSetTemplate{" + "id=" + id + ", name='" + name + '\'' + ", buildTemplates=" + buildTemplates + '}';
    }
}
