package com.elevate.health_care.features.clinic.repository;

import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.entity.Clinic;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface ClinicRepository extends JpaRepository<Clinic, UUID>, JpaSpecificationExecutor<Clinic> {

    List<Clinic> findByApprovalStatus(ApprovalStatus approvalStatus);

    Page<Clinic> findByApprovalStatus(ApprovalStatus approvalStatus, Pageable pageable);

    long countByApprovalStatus(ApprovalStatus approvalStatus);
}
