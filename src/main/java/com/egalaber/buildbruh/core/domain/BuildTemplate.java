package com.egalaber.buildbruh.core.domain;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(name = "build_template")
@Getter
@Setter
public class BuildTemplate extends TeamOwned implements Serializable {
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

    @Basic
    @Column(name = "build_number")
    private Long buildNumber;

    /** The data the selected build has to contain. Part of {@link #equals(Object)}: it is what the template selects by. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "data", nullable = false)
    private Map<String, Object> data = new HashMap<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BuildTemplate that = (BuildTemplate) o;
        return Objects.equals(getProject(), that.getProject())
                && Objects.equals(getBranch(), that.getBranch())
                && Objects.equals(getBuildNumber(), that.getBuildNumber())
                && Objects.equals(getData(), that.getData());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getProject(), getBranch(), getBuildNumber(), getData());
    }
}
