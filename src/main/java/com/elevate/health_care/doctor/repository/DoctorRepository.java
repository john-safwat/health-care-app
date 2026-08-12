package com.elevate.health_care.doctor.repository;

import com.elevate.health_care.doctor.entity.Doctor;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, UUID>, JpaSpecificationExecutor<Doctor> {

    /**
     * {@code Optional<Doctor>} by the owning account; always consulted together
     * with the authenticated principal (never a caller-supplied id).
     */
    @EntityGraph(attributePaths = {"user", "specialties", "availability"})
    Optional<Doctor> findByUserId(UUID userId);

    /**
     * Paginated search query backing {@code GET /v1/doctors}. {@code user} and
     * {@code specialties} are fetched eagerly for the result mapping
     * ({@code DoctorSummaryResponse}) so listing N doctors does not trigger
     * N+1 lazy loads ({@code CLAUDE.md} §5.4/§16).
     */
    @EntityGraph(attributePaths = {"user"})
    Page<Doctor> findAll(Specification<Doctor> spec, Pageable pageable);
}
