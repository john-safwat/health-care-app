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
    public List<DoctorSearchResult> searchDoctors(DoctorSearchCriteria criteria) {
        List<DoctorProfile> allDoctors = doctorProfileRepository.findAll();
        List<DoctorSearchResult> results = new ArrayList<>();

        for (DoctorProfile doctor : allDoctors) {
            String name = (doctor.getUser() != null) ? doctor.getUser().getName() : "";
            String email = (doctor.getUser() != null) ? doctor.getUser().getEmail() : "";
            String phone = (doctor.getUser() != null) ? doctor.getUser().getPhone() : "";
            List<String> specs = doctor.getSpecialties() != null ? doctor.getSpecialties() : List.of();

            // Filter: name / bio keyword query
            if (criteria != null && criteria.query() != null && !criteria.query().isBlank()) {
                String q = criteria.query().toLowerCase();
                boolean nameMatch = name != null && name.toLowerCase().contains(q);
                boolean bioMatch = doctor.getBio() != null && doctor.getBio().toLowerCase().contains(q);
                if (!nameMatch && !bioMatch) {
                    continue;
                }
            }

            // Filter: specialty
            if (criteria != null && criteria.specialty() != null && !criteria.specialty().isBlank()) {
                String reqSpec = criteria.specialty().trim();
                boolean specMatch = specs.stream().anyMatch(s -> s.equalsIgnoreCase(reqSpec));
                if (!specMatch) {
                    continue;
                }
            }

            // Filter: price range
            if (criteria != null && criteria.minPrice() != null) {
                if (doctor.getPricePerVisit() == null || doctor.getPricePerVisit().compareTo(criteria.minPrice()) < 0) {
                    continue;
                }
            }
            if (criteria != null && criteria.maxPrice() != null) {
                if (doctor.getPricePerVisit() == null || doctor.getPricePerVisit().compareTo(criteria.maxPrice()) > 0) {
                    continue;
                }
            }

            // Find affiliated clinics
            List<DoctorClinicAffiliation> affiliations = affiliationRepository
                    .findByDoctorIdAndStatus(doctor.getId(), AffiliationStatus.ACTIVE);
            List<UUID> clinicIds = affiliations.stream().map(DoctorClinicAffiliation::getClinicId).toList();

            // Filter: clinicId
            if (criteria != null && criteria.clinicId() != null) {
                if (!clinicIds.contains(criteria.clinicId())) {
                    continue;
                }
            }

            // Filter: city
            if (criteria != null && criteria.city() != null && !criteria.city().isBlank()) {
                String targetCity = criteria.city().trim().toLowerCase();
                boolean inCity = false;
                for (UUID cId : clinicIds) {
                    Clinic c = clinicRepository.findById(cId).orElse(null);
                    if (c != null && c.getAddress() != null && c.getAddress().getCity() != null) {
                        if (c.getAddress().getCity().toLowerCase().contains(targetCity)) {
                            inCity = true;
                            break;
                        }
                    }
                }
                if (!inCity) {
                    continue;
                }
            }

            // Filter: availability on date
            if (criteria != null && criteria.availableDate() != null) {
                List<AvailableSlotDto> slots = availabilityService.getAvailableSlots(
                        doctor.getId(),
                        criteria.clinicId(),
                        criteria.availableDate()
                );
                if (slots.isEmpty()) {
                    continue;
                }
            }

            results.add(new DoctorSearchResult(
                    doctor.getId(),
                    name,
                    email,
                    phone,
                    doctor.getBio(),
                    specs,
                    doctor.getPricePerVisit(),
                    clinicIds
            ));
        }

        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClinicSearchResult> searchClinics(ClinicSearchCriteria criteria) {
        List<Clinic> clinics = clinicRepository.findByApprovalStatus(ApprovalStatus.APPROVED);
        List<ClinicSearchResult> results = new ArrayList<>();

        for (Clinic clinic : clinics) {
            // Filter: query (name)
            if (criteria != null && criteria.query() != null && !criteria.query().isBlank()) {
                String q = criteria.query().toLowerCase();
                if (clinic.getName() == null || !clinic.getName().toLowerCase().contains(q)) {
                    continue;
                }
            }

            // Filter: specialty
            if (criteria != null && criteria.specialty() != null && !criteria.specialty().isBlank()) {
                String reqSpec = criteria.specialty().trim();
                List<String> specs = clinic.getSpecialties() != null ? clinic.getSpecialties() : List.of();
                boolean specMatch = specs.stream().anyMatch(s -> s.equalsIgnoreCase(reqSpec));
                if (!specMatch) {
                    continue;
                }
            }

            // Filter: city
            if (criteria != null && criteria.city() != null && !criteria.city().isBlank()) {
                String reqCity = criteria.city().trim().toLowerCase();
                if (clinic.getAddress() == null || clinic.getAddress().getCity() == null
                        || !clinic.getAddress().getCity().toLowerCase().contains(reqCity)) {
                    continue;
                }
            }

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

            results.add(new ClinicSearchResult(
                    clinic.getId(),
                    clinic.getName(),
                    addressDto,
                    clinic.getPhone(),
                    clinic.getSpecialties() != null ? clinic.getSpecialties() : List.of(),
                    clinic.getFacilities() != null ? clinic.getFacilities() : List.of(),
                    clinic.getRatingAvg()
            ));
        }

        return results;
    }
}
