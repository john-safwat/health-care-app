package com.elevate.health_care.doctor.entity;

import com.elevate.health_care.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * One weekly recurring availability slot for a {@link Doctor}: a day of the
 * week plus a start/end time of day. {@code DayOfWeek} + {@link LocalTime} are
 * genuinely date/time-of-day-only concepts (no absolute instant), so they are
 * stored as {@code day_of_week} (string enum) and {@code time} columns per
 * {@code CLAUDE.md} §13. A doctor may have multiple slots per day.
 *
 * <p>The schedule is replaced wholesale via {@code PUT /v1/doctors/me/availability}
 * (full-replace list semantics, idempotent) — this entity has no exposed
 * create/update/delete-by-id endpoints.
 */
@Getter
@Setter
@Entity
@Table(name = "doctor_availability")
public class DoctorAvailability extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;
}
