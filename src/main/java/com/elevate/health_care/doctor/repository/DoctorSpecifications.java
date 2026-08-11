package com.elevate.health_care.doctor.repository;

import com.elevate.health_care.doctor.dto.request.DoctorSearchCriteria;
import com.elevate.health_care.doctor.entity.Doctor;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Dynamic {@code WHERE} for {@code GET /v1/doctors}. Each present filter
 * contributes one predicate; an empty criteria set returns every doctor that is
 * not on leave (the default). See {@code CLAUDE.md} §5.4 — Specification keeps
 * the search query Spring-Data-native instead of hand-rolling JPQL per filter
 * combination.
 */
public final class DoctorSpecifications {

    private DoctorSpecifications() {
        // not instantiable
    }

    public static Specification<Doctor> from(DoctorSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (criteria.specialtyId() != null) {
                predicates.add(cb.equal(root.join("specialties").get("id"), criteria.specialtyId()));
            }
            if (criteria.gender() != null) {
                predicates.add(cb.equal(root.get("gender"), criteria.gender()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("consultationPrice"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("consultationPrice"), criteria.maxPrice()));
            }
            if (criteria.excludeOnLeave()) {
                predicates.add(cb.equal(root.get("onLeave"), false));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
