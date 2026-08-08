package com.elevate.health_care.common.base;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * {@link MappedSuperclass} that carries the auditing columns onto every {@code @Entity} that
 * extends it. {@link AuditingEntityListener} (enabled via {@code @EnableJpaAuditing} on
 * {@code HealthCareApplication}) populates the columns automatically; concrete
 * {@code @Entity} subclasses should {@code extends BaseEntity} so each feature table gains
 * the same audit trail for free.
 *
 * <p>Lombok follows the standard shape from {@code CLAUDE.md} §5.2: a protected no-arg
 * constructor (so Hibernate can instantiate the concrete subclass), getters and setters for
 * every column, and a package-visible all-args constructor for tests and builders (not
 * generated here because the project has no such consumer yet — add {@code @AllArgsConstructor} when one appears).
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @CreatedDate
    @CreationTimestamp
    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    @CreatedBy
    @Column(name = "CREATED_BY", nullable = false, updatable = false)
    private String createdBy;

    @UpdateTimestamp
    @LastModifiedDate
    @Column(name = "UPDATED_AT")
    private Instant updatedAt;

    @LastModifiedBy
    @Column(name = "UPDATED_BY")
    private String updatedBy;
}
