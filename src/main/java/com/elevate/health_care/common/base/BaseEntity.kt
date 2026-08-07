package com.elevate.health_care.common.base

import jakarta.persistence.Column
import jakarta.persistence.EntityListeners
import jakarta.persistence.MappedSuperclass
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

// `@MappedSuperclass` carries the auditing columns onto every `@Entity` that extends
// this class. Hibernate needs a public/protected no-arg constructor; the Kotlin
// `all-open` compiler plugin (see `pom.xml`) opens Kotlin classes for subclassing and
// generates the synthetic no-arg constructor for `@MappedSuperclass` subclasses.
//
// No Lombok here — Lombok does not process Kotlin sources (see
// `docs/01-project-overview.md` §"Java / Kotlin coexistence"). Kotlin `var` fields
// expose public getters/setters directly.
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntity {
    @CreatedDate
    @CreationTimestamp
    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    var createdAt: Instant? = null

    @CreatedBy
    @Column(name = "CREATED_BY", nullable = false, updatable = false)
    var createdBy: String? = null

    @UpdateTimestamp
    @LastModifiedDate
    @Column(name = "UPDATED_AT")
    var updatedAt: Instant? = null

    @LastModifiedBy
    @Column(name = "UPDATED_BY")
    var updatedBy: String? = null
}