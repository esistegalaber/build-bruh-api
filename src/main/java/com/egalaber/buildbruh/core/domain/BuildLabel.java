package com.egalaber.buildbruh.core.domain;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.ConstraintMode;
import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "build_label",
        indexes = {@Index(name = "idx_build_label_value", columnList = "label_key")})
@Getter
@Setter
public class BuildLabel extends TeamOwned implements Serializable, Comparable<BuildLabel> {
    public BuildLabel() {}

    public BuildLabel(Build build, String key, String value) {
        this.build = build;
        this.key = key;
        this.value = value;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(targetEntity = Build.class, optional = false)
    @JoinColumn(
            name = "build_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_build", value = ConstraintMode.CONSTRAINT))
    @JsonBackReference
    private Build build;

    @Basic(optional = false)
    @Column(name = "label_key", nullable = false)
    private String key;

    @Basic(optional = false)
    @Column(name = "label_value", nullable = false)
    private String value;

    @Override
    public int compareTo(BuildLabel other) {
        return getKey().compareTo(other.getKey());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BuildLabel that = (BuildLabel) o;
        return Objects.equals(getBuild(), that.getBuild())
                && Objects.equals(getKey(), that.getKey())
                && Objects.equals(getValue(), that.getValue());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getBuild(), getKey(), getValue());
    }

    @Override
    public String toString() {
        return "BuildLabel{" + "id=" + id + ", key='" + key + '\'' + ", value='" + value + '\'' + '}';
    }
}
