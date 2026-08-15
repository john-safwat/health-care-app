package com.elevate.health_care.features.clinic.service;

import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.dto.CreateClinicRequest;
import com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse;
import com.elevate.health_care.features.clinic.dto.UpdateClinicRequest;
import java.util.List;
import java.util.UUID;

public interface ClinicService {

    ClinicResponse createClinic(CreateClinicRequest request);

    ClinicResponse getClinicById(UUID id);

    ClinicResponse updateClinic(UUID id, UpdateClinicRequest request, UUID requestingClinicAdminId);

    DoctorAffiliationResponse inviteDoctor(UUID clinicId, String doctorEmail);

    DoctorAffiliationResponse respondToInvite(UUID affiliationId, UUID doctorId, boolean accept);

    void removeDoctorFromRoster(UUID clinicId, UUID doctorId);

    List<DoctorAffiliationResponse> listAffiliatedDoctors(UUID clinicId);

    List<DoctorAffiliationResponse> listDoctorAffiliations(UUID doctorId);

    java.util.Map<UUID, ClinicResponse> getClinicsByIds(java.util.Collection<UUID> clinicIds);

    long countClinics();

    long countPendingClinics();

    org.springframework.data.domain.Page<ClinicResponse> listClinics(com.elevate.health_care.features.clinic.entity.ApprovalStatus status, org.springframework.data.domain.Pageable pageable);

    ClinicResponse approveClinic(UUID clinicId);

    ClinicResponse rejectClinic(UUID clinicId, String reason);

    org.springframework.data.domain.Page<com.elevate.health_care.features.availability.dto.ClinicSearchResult> searchClinics(
            com.elevate.health_care.features.availability.dto.ClinicSearchCriteria criteria,
            org.springframework.data.domain.Pageable pageable);
}
