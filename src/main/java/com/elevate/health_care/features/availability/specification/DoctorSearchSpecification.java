package com.elevate.health_care.features.availability.specification;

import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class DoctorSearchSpecification {

    private DoctorSearchSpecification() {}

    public static Specification<DoctorProfile> withCriteria(DoctorSearchCriteria criteria) {
        return (root, query, cb) -> {
            if (query != null) {
                query.distinct(true);
            }
            List<Predicate> predicates = new ArrayList<>();

            if (criteria == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // Keyword filter: doctor name or bio
            if (criteria.query() != null && !criteria.query().isBlank()) {
                String pattern = "%" + criteria.query().trim().toLowerCase() + "%";
                var userJoin = root.join("user", jakarta.persistence.criteria.JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(cb.lower(userJoin.get("name")), pattern),
                        cb.like(cb.lower(root.get("bio")), pattern)
                ));
            }

            // Specialty filter
            if (criteria.specialty() != null && !criteria.specialty().isBlank()) {
                predicates.add(cb.isMember(criteria.specialty().trim(), root.get("specialties")));
            }

            // Min Price
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("pricePerVisit"), criteria.minPrice()));
            }

            // Max Price
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("pricePerVisit"), criteria.maxPrice()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
