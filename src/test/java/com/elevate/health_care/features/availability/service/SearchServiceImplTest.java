package com.elevate.health_care.features.availability.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import com.elevate.health_care.features.clinic.dto.AddressDto;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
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

@ExtendWith(MockitoExtension.class)
class SearchServiceImplTest {

    @Mock
    private DoctorProfileService doctorProfileService;
    @Mock
    private ClinicService clinicService;

    private SearchServiceImpl searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchServiceImpl(doctorProfileService, clinicService);
    }

    @Test
    void searchDoctors_returnsPaginatedResults() {
        UUID docId = UUID.randomUUID();
        DoctorSearchResult doc = new DoctorSearchResult(
                docId,
                "Dr. Heart",
                "heart@example.com",
                "+201000000000",
                "Expert cardiologist",
                List.of("CARDIOLOGY"),
                BigDecimal.valueOf(500),
                List.of()
        );

        DoctorSearchCriteria criteria = new DoctorSearchCriteria(
                "Heart", "CARDIOLOGY", null, null, BigDecimal.valueOf(100), BigDecimal.valueOf(1000), null
        );
        Pageable pageable = PageRequest.of(0, 10);

        when(doctorProfileService.searchDoctors(criteria, pageable))
                .thenReturn(new PageImpl<>(List.of(doc), pageable, 1));

        Page<DoctorSearchResult> results = searchService.searchDoctors(criteria, pageable);

        assertNotNull(results);
        assertEquals(1, results.getContent().size());
        DoctorSearchResult r = results.getContent().get(0);
        assertEquals(docId, r.doctorId());
        assertEquals("Dr. Heart", r.name());
        assertEquals(List.of("CARDIOLOGY"), r.specialties());
    }

    @Test
    void searchClinics_returnsPaginatedResults() {
        UUID clinicId = UUID.randomUUID();
        ClinicSearchResult clinic = new ClinicSearchResult(
                clinicId,
                "Cairo Care",
                new AddressDto("123 Street", "Cairo", "Cairo", "11511", "Egypt", null, null),
                "+201111111111",
                List.of("CARDIOLOGY"),
                List.of("WIFI"),
                BigDecimal.valueOf(4.9)
        );

        ClinicSearchCriteria criteria = new ClinicSearchCriteria("Cairo", "CARDIOLOGY", "Cairo");
        Pageable pageable = PageRequest.of(0, 10);

        when(clinicService.searchClinics(criteria, pageable))
                .thenReturn(new PageImpl<>(List.of(clinic), pageable, 1));

        Page<ClinicSearchResult> results = searchService.searchClinics(criteria, pageable);

        assertNotNull(results);
        assertEquals(1, results.getContent().size());
        ClinicSearchResult r = results.getContent().get(0);
        assertEquals(clinicId, r.clinicId());
        assertEquals("Cairo Care", r.name());
        assertEquals("Cairo", r.address().city());
    }
}
