package com.elevate.health_care.features.clinic.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.service.ClinicAdminProfileService;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.clinic.dto.AddressDto;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.dto.CreateClinicRequest;
import com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse;
import com.elevate.health_care.features.clinic.dto.UpdateClinicRequest;
import com.elevate.health_care.features.clinic.entity.Address;
import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.entity.DoctorClinicAffiliation;
import com.elevate.health_care.features.clinic.mapper.ClinicMapper;
import com.elevate.health_care.features.clinic.repository.ClinicRepository;
import com.elevate.health_care.features.clinic.repository.DoctorClinicAffiliationRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class ClinicServiceImplTest {

    @Mock
    private ClinicRepository clinicRepository;

    @Mock
    private DoctorClinicAffiliationRepository affiliationRepository;

    @Mock
    private UserDirectoryService userDirectoryService;

    @Mock
    private ClinicAdminProfileService clinicAdminProfileService;

    private ClinicMapper clinicMapper;
    private ClinicServiceImpl clinicService;

    @BeforeEach
    void setUp() {
        clinicMapper = Mappers.getMapper(ClinicMapper.class);
        clinicService = new ClinicServiceImpl(
                clinicRepository,
                affiliationRepository,
                clinicMapper,
                userDirectoryService,
                clinicAdminProfileService
        );
    }

    @Test
    void createClinic_savesAndReturnsResponseWithDefaultStatus() {
        CreateClinicRequest request = new CreateClinicRequest(
                "Health City",
                new AddressDto("100 Main St", "Cairo", "Cairo", "11511", "Egypt", BigDecimal.valueOf(30.0), BigDecimal.valueOf(31.2)),
                "+201000000000",
                List.of("WiFi", "Parking"),
                List.of("https://photos.example.com/1.jpg"),
                List.of("Cardiology"),
                List.of(),
                "Africa/Cairo"
        );

        when(clinicRepository.save(any(Clinic.class))).thenAnswer(invocation -> {
            Clinic c = invocation.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        ClinicResponse response = clinicService.createClinic(request);

        assertNotNull(response.id());
        assertEquals("Health City", response.name());
        assertEquals(ApprovalStatus.PENDING, response.approvalStatus());
        assertEquals(BigDecimal.ZERO, response.ratingAvg());
        assertEquals("Africa/Cairo", response.timezone());
    }

    @Test
    void getClinicById_whenFound_returnsResponse() {
        UUID clinicId = UUID.randomUUID();
        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Test Clinic");
        clinic.setTimezone("UTC");

        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));

        ClinicResponse response = clinicService.getClinicById(clinicId);

        assertEquals(clinicId, response.id());
        assertEquals("Test Clinic", response.name());
    }

    @Test
    void getClinicById_whenNotFound_throwsEntityNotFoundException() {
        UUID clinicId = UUID.randomUUID();
        when(clinicRepository.findById(clinicId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> clinicService.getClinicById(clinicId));
    }

    @Test
    void updateClinic_whenAuthorizedClinicAdmin_updatesSuccessfully() {
        UUID clinicId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();

        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Old Name");
        clinic.setAddress(new Address());

        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        when(clinicAdminProfileService.getClinicId(adminId)).thenReturn(clinicId);
        when(clinicRepository.save(any(Clinic.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateClinicRequest request = new UpdateClinicRequest(
                "New Name", null, "+201234567890", null, null, null, null, "UTC"
        );

        ClinicResponse response = clinicService.updateClinic(clinicId, request, adminId);

        assertEquals("New Name", response.name());
        assertEquals("+201234567890", response.phone());
    }

    @Test
    void updateClinic_whenWrongClinicAdmin_throwsAccessDeniedException() {
        UUID clinicId = UUID.randomUUID();
        UUID wrongClinicId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();

        Clinic clinic = new Clinic();
        clinic.setId(clinicId);

        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        when(clinicAdminProfileService.getClinicId(adminId)).thenReturn(wrongClinicId);

        UpdateClinicRequest request = new UpdateClinicRequest("New Name", null, null, null, null, null, null, null);

        assertThrows(AccessDeniedException.class, () -> clinicService.updateClinic(clinicId, request, adminId));
    }

    @Test
    void inviteDoctor_whenValidDoctor_createsInvitedAffiliation() {
        UUID clinicId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        String doctorEmail = "doctor@example.com";

        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Test Clinic");

        AppUser doctor = new AppUser();
        doctor.setId(doctorId);
        doctor.setEmail(doctorEmail);
        doctor.setName("Dr. Smith");
        doctor.setRoles(Set.of(UserRoles.DOCTOR));

        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        when(userDirectoryService.findUserByEmail(doctorEmail)).thenReturn(Optional.of(doctor));
        when(affiliationRepository.findByDoctorIdAndClinicId(doctorId, clinicId)).thenReturn(Optional.empty());
        when(affiliationRepository.save(any(DoctorClinicAffiliation.class))).thenAnswer(invocation -> {
            DoctorClinicAffiliation a = invocation.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });

        DoctorAffiliationResponse response = clinicService.inviteDoctor(clinicId, doctorEmail);

        assertEquals(doctorId, response.doctorId());
        assertEquals(clinicId, response.clinicId());
        assertEquals(AffiliationStatus.INVITED, response.status());
    }

    @Test
    void inviteDoctor_whenUserNotDoctor_throwsIllegalArgumentException() {
        UUID clinicId = UUID.randomUUID();
        String patientEmail = "patient@example.com";

        Clinic clinic = new Clinic();
        clinic.setId(clinicId);

        AppUser patient = new AppUser();
        patient.setId(UUID.randomUUID());
        patient.setEmail(patientEmail);
        patient.setRoles(Set.of(UserRoles.PATIENT));

        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        when(userDirectoryService.findUserByEmail(patientEmail)).thenReturn(Optional.of(patient));

        assertThrows(IllegalArgumentException.class, () -> clinicService.inviteDoctor(clinicId, patientEmail));
    }

    @Test
    void respondToInvite_accept_setsStatusActive() {
        UUID affiliationId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID clinicId = UUID.randomUUID();

        DoctorClinicAffiliation affiliation = new DoctorClinicAffiliation();
        affiliation.setId(affiliationId);
        affiliation.setDoctorId(doctorId);
        affiliation.setClinicId(clinicId);
        affiliation.setStatus(AffiliationStatus.INVITED);
        affiliation.setInvitedAt(Instant.now());

        when(affiliationRepository.findById(affiliationId)).thenReturn(Optional.of(affiliation));
        when(affiliationRepository.save(any(DoctorClinicAffiliation.class))).thenAnswer(i -> i.getArgument(0));

        DoctorAffiliationResponse response = clinicService.respondToInvite(affiliationId, doctorId, true);

        assertEquals(AffiliationStatus.ACTIVE, response.status());
        assertNotNull(response.respondedAt());
    }

    @Test
    void respondToInvite_reject_setsStatusRemoved() {
        UUID affiliationId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID clinicId = UUID.randomUUID();

        DoctorClinicAffiliation affiliation = new DoctorClinicAffiliation();
        affiliation.setId(affiliationId);
        affiliation.setDoctorId(doctorId);
        affiliation.setClinicId(clinicId);
        affiliation.setStatus(AffiliationStatus.INVITED);
        affiliation.setInvitedAt(Instant.now());

        when(affiliationRepository.findById(affiliationId)).thenReturn(Optional.of(affiliation));
        when(affiliationRepository.save(any(DoctorClinicAffiliation.class))).thenAnswer(i -> i.getArgument(0));

        DoctorAffiliationResponse response = clinicService.respondToInvite(affiliationId, doctorId, false);

        assertEquals(AffiliationStatus.REMOVED, response.status());
    }

    @Test
    void removeDoctorFromRoster_setsStatusToRemoved() {
        UUID clinicId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();

        DoctorClinicAffiliation affiliation = new DoctorClinicAffiliation();
        affiliation.setId(UUID.randomUUID());
        affiliation.setDoctorId(doctorId);
        affiliation.setClinicId(clinicId);
        affiliation.setStatus(AffiliationStatus.ACTIVE);

        when(affiliationRepository.findByDoctorIdAndClinicId(doctorId, clinicId)).thenReturn(Optional.of(affiliation));

        clinicService.removeDoctorFromRoster(clinicId, doctorId);

        assertEquals(AffiliationStatus.REMOVED, affiliation.getStatus());
        verify(affiliationRepository).save(affiliation);
    }
}
