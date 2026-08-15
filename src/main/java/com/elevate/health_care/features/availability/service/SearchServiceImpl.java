package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.features.availability.dto.AvailableSlotDto;
import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import com.elevate.health_care.features.clinic.dto.AddressDto;
import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.entity.DoctorClinicAffiliation;
import com.elevate.health_care.features.clinic.repository.ClinicRepository;
import com.elevate.health_care.features.clinic.repository.DoctorClinicAffiliationRepository;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final ClinicRepository clinicRepository;
    private final DoctorClinicAffiliationRepository affiliationRepository;
    private final AvailabilityService availabilityService;

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<DoctorSearchResult> searchDoctors(
            DoctorSearchCriteria criteria, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<DoctorProfile> spec =
                com.elevate.health_care.features.availability.specification.DoctorSearchSpecification.withCriteria(criteria);

        org.springframework.data.domain.Page<DoctorProfile> doctorsPage = doctorProfileRepository.findAll(spec, pageable);

        return doctorsPage.map(doctor -> {
            String name = (doctor.getUser() != null) ? doctor.getUser().getName() : "";
            String email = (doctor.getUser() != null) ? doctor.getUser().getEmail() : "";
            String phone = (doctor.getUser() != null) ? doctor.getUser().getPhone() : "";
            List<String> specs = doctor.getSpecialties() != null ? doctor.getSpecialties() : List.of();

            List<DoctorClinicAffiliation> affiliations = affiliationRepository
                    .findByDoctorIdAndStatus(doctor.getId(), AffiliationStatus.ACTIVE);
            List<UUID> clinicIds = affiliations.stream().map(DoctorClinicAffiliation::getClinicId).toList();

            return new DoctorSearchResult(
                    doctor.getId(),
                    name,
                    email,
                    phone,
                    doctor.getBio(),
                    specs,
                    doctor.getPricePerVisit(),
                    clinicIds
            );
        });
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ClinicSearchResult> searchClinics(
            ClinicSearchCriteria criteria, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<Clinic> spec =
                com.elevate.health_care.features.availability.specification.ClinicSearchSpecification.withCriteria(criteria);

        org.springframework.data.domain.Page<Clinic> clinicsPage = clinicRepository.findAll(spec, pageable);

        return clinicsPage.map(clinic -> {
            AddressDto addressDto = null;
            if (clinic.getAddress() != null) {
                addressDto = new AddressDto(
                        clinic.getAddress().getStreet(),
                        clinic.getAddress().getCity(),
                        clinic.getAddress().getState(),
                        clinic.getAddress().getPostalCode(),
                        clinic.getAddress().getCountry(),
                        clinic.getAddress().getLat(),
                        clinic.getAddress().getLng()
                );
            }

            return new ClinicSearchResult(
                    clinic.getId(),
                    clinic.getName(),
                    addressDto,
                    clinic.getPhone(),
                    clinic.getSpecialties() != null ? clinic.getSpecialties() : List.of(),
                    clinic.getFacilities() != null ? clinic.getFacilities() : List.of(),
                    clinic.getRatingAvg()
            );
        });
    }
}
