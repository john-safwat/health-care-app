package com.elevate.health_care.features.specialty.repository;

import com.elevate.health_care.features.specialty.entity.Specialty;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SpecialtyRepository extends JpaRepository<Specialty, UUID> {

    Optional<Specialty> findByCode(String code);

    List<Specialty> findByIsActiveTrue();

    boolean existsByCode(String code);
}
