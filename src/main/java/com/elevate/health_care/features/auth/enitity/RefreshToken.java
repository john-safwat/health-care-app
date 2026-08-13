package com.elevate.health_care.features.auth.enitity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/**
 * A single issued refresh token, tracked server-side so it can be invalidated before its natural
 * JWT expiry — rotated out on {@code /refresh}, revoked on {@code /logout}, or rejected outright
 * if a caller presents an already-rotated token (reuse detection, see {@code AuthServiceImpl}).
 *
 * <p>The JWT string itself is never stored — only a SHA-256 hash of it ({@link #tokenHash}), the
 * same rationale as hashing passwords: a database leak shouldn't hand out valid bearer
 * credentials directly. The hash is deterministic (unlike {@code BCryptPasswordEncoder}) so a
 * presented token can be looked up by exact match rather than iterating every stored row.
 *
 * <p>Created via Hibernate {@code ddl-auto} like every other table in this project — there is no
 * Flyway migration yet (see {@code docs/02-database-schema.md}).
 *
 * <p>Identity equality is by database {@code id} only (CLAUDE.md §5.2).
 */
@Getter
@Setter
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked", nullable = false)
    private boolean revoked = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RefreshToken other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
