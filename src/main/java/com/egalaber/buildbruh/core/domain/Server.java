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
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "server",
        indexes = {@Index(name = "unq_server_name", columnList = "team_id,name", unique = true)})
@Getter
@Setter
public class Server extends TeamOwned implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** Optimistic lock: a write based on a stale read fails. Internal, not in the API models. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Basic(optional = false)
    @Column(name = "name", nullable = false)
    private String name;

    @Basic()
    @Column(name = "nick_name")
    private String nickName;

    @Basic()
    @Column(name = "description")
    private String description;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Server server = (Server) o;
        return Objects.equals(getName(), server.getName())
                && Objects.equals(getNickName(), server.getNickName())
                && Objects.equals(getDescription(), server.getDescription());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getName(), getNickName(), getDescription());
    }
}
