package com.elevate.health_care.features.admin.repository;

import com.elevate.health_care.features.admin.entity.AdminProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for {@link AdminProfile}. No custom query methods yet.
 */
@Repository
public interface AdminProfileRepository extends JpaRepository<AdminProfile, UUID> {
}