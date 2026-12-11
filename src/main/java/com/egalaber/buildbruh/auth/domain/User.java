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

/** A person who signed in with an identity provider, identified by the provider and their id there, as text. */
@Entity
@Table(
        name = "app_user",
        indexes = {@Index(name = "unq_app_user_provider_user", columnList = "provider, provider_user_id", unique = true)
        })
@Getter
@Setter
public class User implements Serializable {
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
    @Column(name = "provider_user_id", nullable = false)
    private String providerUserId;

    @Basic(optional = false)
    @Column(name = "login", nullable = false)
    private String login;

    @Basic()
    @Column(name = "name")
    private String name;

    @Basic()
    @Column(name = "avatar_url")
    private String avatarUrl;

    @Basic(optional = false)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Basic(optional = false)
    @Column(name = "last_sign_in_at", nullable = false)
    private Instant lastSignInAt;
}
