package com.egalaber.buildbruh.auth.domain;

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
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * A group of people, one per GitHub organisation or GitLab group, identified by the provider and the organisation's or
 * group's id there.
 */
@Entity
@Table(
        name = "team",
        indexes = {@Index(name = "unq_team_provider_id", columnList = "provider, provider_id", unique = true)})
@Getter
@Setter
public class Team implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** Optimistic lock: a write based on a stale read fails. Internal, not in the API models. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Basic(optional = false)
    @Column(name = "provider", nullable = false)
    private String provider;

    @Basic(optional = false)
    @Column(name = "provider_id", nullable = false)
    private Long providerId;

    @Basic(optional = false)
    @Column(name = "login", nullable = false)
    private String login;

    @Basic()
    @Column(name = "avatar_url")
    private String avatarUrl;

    @Basic(optional = false)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
