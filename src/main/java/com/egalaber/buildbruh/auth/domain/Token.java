package com.egalaber.buildbruh.auth.domain;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.io.Serializable;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * A Team's token. The secret is never stored: only its SHA-256 as hex, and the first characters after {@code bruh_} as
 * the prefix. The token stays valid until it is revoked, whatever happens to its creator.
 */
@Entity
@Table(
        name = "token",
        indexes = {@Index(name = "unq_token_secret_hash", columnList = "secret_hash", unique = true)})
@Getter
@Setter
public class Token implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** Optimistic lock: a write based on a stale read fails. Internal, not in the API models. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Basic(optional = false)
    @Column(name = "name", nullable = false)
    private String name;

    @Basic(optional = false)
    @Column(name = "prefix", nullable = false)
    private String prefix;

    @Basic(optional = false)
    @Column(name = "secret_hash", nullable = false)
    private String secretHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Basic(optional = false)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Basic()
    @Column(name = "revoked_at")
    private Instant revokedAt;

    /** Without the hash: nothing about the secret belongs in a log. */
    @Override
    public String toString() {
        return "Token{id=" + id + ", name='" + name + "', prefix='" + prefix + "'}";
    }
}
