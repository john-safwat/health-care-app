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
}
