package com.elevate.health_care.features.specialty.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.specialty.dto.CreateSpecialtyRequest;
import com.elevate.health_care.features.specialty.dto.SpecialtyDetailResponse;
import com.elevate.health_care.features.specialty.dto.SpecialtyResponse;
import com.elevate.health_care.features.specialty.dto.UpdateSpecialtyRequest;
import com.elevate.health_care.features.specialty.entity.Specialty;
import com.elevate.health_care.features.specialty.mapper.SpecialtyMapper;
import com.elevate.health_care.features.specialty.repository.SpecialtyRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SpecialtyServiceImplTest {

    @Mock
    private SpecialtyRepository specialtyRepository;

    private SpecialtyMapper specialtyMapper;
    private SpecialtyServiceImpl specialtyService;

    @BeforeEach
    void setUp() {
        specialtyMapper = Mappers.getMapper(SpecialtyMapper.class);
        specialtyService = new SpecialtyServiceImpl(specialtyRepository, specialtyMapper);
    }

    @Test
    void listActiveSpecialties_englishLocale_returnsEnglishNames() {
        Specialty s = new Specialty();
        s.setId(UUID.randomUUID());
        s.setCode("CARDIOLOGY");
        s.setNameEn("Cardiology");
        s.setNameAr("أمراض القلب");
        s.setDescriptionEn("Heart care");
        s.setDescriptionAr("رعاية القلب");
        s.setActive(true);

        when(specialtyRepository.findByIsActiveTrue()).thenReturn(List.of(s));

        List<SpecialtyResponse> result = specialtyService.listActiveSpecialties(Locale.ENGLISH);

        assertEquals(1, result.size());
        assertEquals("Cardiology", result.get(0).name());
        assertEquals("Heart care", result.get(0).description());
    }

    @Test
    void listActiveSpecialties_arabicLocale_returnsArabicNames() {
        Specialty s = new Specialty();
        s.setId(UUID.randomUUID());
        s.setCode("CARDIOLOGY");
        s.setNameEn("Cardiology");
        s.setNameAr("أمراض القلب");
        s.setDescriptionEn("Heart care");
        s.setDescriptionAr("رعاية القلب");
        s.setActive(true);

        when(specialtyRepository.findByIsActiveTrue()).thenReturn(List.of(s));

        List<SpecialtyResponse> result = specialtyService.listActiveSpecialties(Locale.forLanguageTag("ar"));

        assertEquals(1, result.size());
        assertEquals("أمراض القلب", result.get(0).name());
        assertEquals("رعاية القلب", result.get(0).description());
    }

    @Test
    void getSpecialtyById_whenFound_returnsResponse() {
        UUID id = UUID.randomUUID();
        Specialty s = new Specialty();
        s.setId(id);
        s.setCode("DERMATOLOGY");
        s.setNameEn("Dermatology");
        s.setNameAr("الجلدية");
        s.setActive(true);

        when(specialtyRepository.findById(id)).thenReturn(Optional.of(s));

        SpecialtyResponse response = specialtyService.getSpecialtyById(id, Locale.ENGLISH);

        assertEquals(id, response.id());
        assertEquals("DERMATOLOGY", response.code());
        assertEquals("Dermatology", response.name());
    }

    @Test
    void getSpecialtyById_whenNotFound_throwsEntityNotFoundException() {
        UUID id = UUID.randomUUID();
        when(specialtyRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> specialtyService.getSpecialtyById(id, Locale.ENGLISH));
    }

    @Test
    void createSpecialty_whenNewCode_createsSuccessfully() {
        CreateSpecialtyRequest request = new CreateSpecialtyRequest(
                "NEUROLOGY",
                "Neurology",
                "المخ والأعصاب",
                "Brain and nerves",
                "المخ والأعصاب",
                "https://icons.example.com/neuro.svg",
                true
        );

        when(specialtyRepository.existsByCode("NEUROLOGY")).thenReturn(false);
        when(specialtyRepository.save(any(Specialty.class))).thenAnswer(invocation -> {
            Specialty entity = invocation.getArgument(0);
            entity.setId(UUID.randomUUID());
            return entity;
        });

        SpecialtyDetailResponse response = specialtyService.createSpecialty(request);

        assertNotNull(response.id());
        assertEquals("NEUROLOGY", response.code());
        assertEquals("Neurology", response.nameEn());
        assertEquals("المخ والأعصاب", response.nameAr());
    }

    @Test
    void createSpecialty_whenDuplicateCode_throwsIllegalArgumentException() {
        CreateSpecialtyRequest request = new CreateSpecialtyRequest(
                "CARDIOLOGY",
                "Cardiology",
                "أمراض القلب",
                null,
                null,
                null,
                true
        );

        when(specialtyRepository.existsByCode("CARDIOLOGY")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> specialtyService.createSpecialty(request));
    }

    @Test
    void updateSpecialty_updatesBilingualFields() {
        UUID id = UUID.randomUUID();
        Specialty s = new Specialty();
        s.setId(id);
        s.setCode("PEDIATRICS");
        s.setNameEn("Old Name");
        s.setNameAr("طب الأطفال القديم");

        when(specialtyRepository.findById(id)).thenReturn(Optional.of(s));
        when(specialtyRepository.save(any(Specialty.class))).thenAnswer(i -> i.getArgument(0));

        UpdateSpecialtyRequest updateRequest = new UpdateSpecialtyRequest(
                "Pediatrics",
                "طب الأطفال",
                "Children medical care",
                "رعاية الأطفال الطبية",
                "https://icon.svg",
                true
        );

        SpecialtyDetailResponse response = specialtyService.updateSpecialty(id, updateRequest);

        assertEquals("Pediatrics", response.nameEn());
        assertEquals("طب الأطفال", response.nameAr());
        assertEquals("Children medical care", response.descriptionEn());
    }
}
