package com.elevate.health_care.features.availability.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.clinic.entity.Address;
import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.entity.DoctorClinicAffiliation;
import com.elevate.health_care.features.clinic.repository.ClinicRepository;
import com.elevate.health_care.features.clinic.repository.DoctorClinicAffiliationRepository;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class SearchServiceImplTest {

    @Mock
    private DoctorProfileRepository doctorProfileRepository;
    @Mock
    private ClinicRepository clinicRepository;
    @Mock
    private DoctorClinicAffiliationRepository affiliationRepository;
    @Mock
    private AvailabilityService availabilityService;

    private SearchServiceImpl searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchServiceImpl(
                doctorProfileRepository,
                clinicRepository,
                affiliationRepository,
                availabilityService
        );
    }

    @Test
    void searchDoctors_returnsPaginatedResults() {
        UUID docId = UUID.randomUUID();
        DoctorProfile doc = new DoctorProfile();
        doc.setId(docId);
        doc.setBio("Expert cardiologist");
        doc.setSpecialties(List.of("CARDIOLOGY"));
        doc.setPricePerVisit(BigDecimal.valueOf(500));

        AppUser user = new AppUser();
        user.setId(docId);
        user.setName("Dr. Heart");
        user.setEmail("heart@example.com");
        user.setPhone("+201000000000");
        doc.setUser(user);

        UUID clinicId = UUID.randomUUID();
        DoctorClinicAffiliation aff = new DoctorClinicAffiliation();
        aff.setDoctorId(docId);
        aff.setClinicId(clinicId);
        aff.setStatus(AffiliationStatus.ACTIVE);

        when(doctorProfileRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(doc)));
        when(affiliationRepository.findByDoctorIdAndStatus(docId, AffiliationStatus.ACTIVE))
                .thenReturn(List.of(aff));

        DoctorSearchCriteria criteria = new DoctorSearchCriteria(
                "Heart", "CARDIOLOGY", null, null, BigDecimal.valueOf(100), BigDecimal.valueOf(1000), null
        );
        Pageable pageable = PageRequest.of(0, 10);

        Page<DoctorSearchResult> results = searchService.searchDoctors(criteria, pageable);

        assertNotNull(results);
        assertEquals(1, results.getContent().size());
        DoctorSearchResult r = results.getContent().get(0);
        assertEquals(docId, r.doctorId());
        assertEquals("Dr. Heart", r.name());
        assertEquals(List.of("CARDIOLOGY"), r.specialties());
        assertEquals(List.of(clinicId), r.affiliatedClinicIds());
    }

    @Test
    void searchClinics_returnsPaginatedResults() {
        UUID clinicId = UUID.randomUUID();
        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Cairo Care");
        clinic.setPhone("+201111111111");
        clinic.setSpecialties(List.of("CARDIOLOGY"));
        clinic.setFacilities(List.of("WIFI"));
        clinic.setRatingAvg(BigDecimal.valueOf(4.9));

        Address addr = new Address();
        addr.setCity("Cairo");
        clinic.setAddress(addr);

        when(clinicRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(clinic)));

        ClinicSearchCriteria criteria = new ClinicSearchCriteria("Cairo", "CARDIOLOGY", "Cairo");
        Pageable pageable = PageRequest.of(0, 10);

        Page<ClinicSearchResult> results = searchService.searchClinics(criteria, pageable);

        assertNotNull(results);
        assertEquals(1, results.getContent().size());
        ClinicSearchResult r = results.getContent().get(0);
        assertEquals(clinicId, r.clinicId());
        assertEquals("Cairo Care", r.name());
        assertEquals("Cairo", r.address().city());
    }
}
