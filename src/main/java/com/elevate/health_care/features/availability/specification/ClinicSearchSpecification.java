package com.elevate.health_care.features.availability.specification;

import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.entity.Clinic;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class ClinicSearchSpecification {

    private ClinicSearchSpecification() {}

    public static Specification<Clinic> withCriteria(ClinicSearchCriteria criteria) {
        return (root, query, cb) -> {
            if (query != null) {
                query.distinct(true);
            }
            List<Predicate> predicates = new ArrayList<>();

            // Always only search approved clinics
            predicates.add(cb.equal(root.get("approvalStatus"), ApprovalStatus.APPROVED));

            if (criteria == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // Keyword filter: clinic name or description
            if (criteria.query() != null && !criteria.query().isBlank()) {
                String pattern = "%" + criteria.query().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            // Specialty filter
            if (criteria.specialty() != null && !criteria.specialty().isBlank()) {
                predicates.add(cb.isMember(criteria.specialty().trim(), root.get("specialties")));
            }

            // City filter
            if (criteria.city() != null && !criteria.city().isBlank()) {
                String cityPattern = "%" + criteria.city().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("address").get("city")), cityPattern));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
