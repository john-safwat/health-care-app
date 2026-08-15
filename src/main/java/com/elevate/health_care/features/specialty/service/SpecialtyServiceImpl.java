package com.elevate.health_care.features.specialty.service;

import com.elevate.health_care.common.config.CacheConfig;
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
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SpecialtyServiceImpl implements SpecialtyService {

    private final SpecialtyRepository specialtyRepository;
    private final SpecialtyMapper specialtyMapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.CACHE_SPECIALTIES, key = "'active_' + (#locale != null ? #locale.language : 'default')")
    public List<SpecialtyResponse> listActiveSpecialties(Locale locale) {
        List<Specialty> active = specialtyRepository.findByIsActiveTrue();
        return active.stream()
                .map(s -> specialtyMapper.toLocalizedResponse(s, locale))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.CACHE_SPECIALTIES, key = "'id_' + #id + '_' + (#locale != null ? #locale.language : 'default')")
    public SpecialtyResponse getSpecialtyById(UUID id, Locale locale) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(EntityNotFoundException::new);
        return specialtyMapper.toLocalizedResponse(specialty, locale);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.CACHE_SPECIALTIES, key = "'code_' + #code + '_' + (#locale != null ? #locale.language : 'default')")
    public SpecialtyResponse getSpecialtyByCode(String code, Locale locale) {
        Specialty specialty = specialtyRepository.findByCode(code)
                .orElseThrow(EntityNotFoundException::new);
        return specialtyMapper.toLocalizedResponse(specialty, locale);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_SPECIALTIES, allEntries = true)
    public SpecialtyDetailResponse createSpecialty(CreateSpecialtyRequest request) {
        if (specialtyRepository.existsByCode(request.code())) {
            throw new IllegalArgumentException("Specialty with code already exists: " + request.code());
        }

        Specialty specialty = specialtyMapper.toEntity(request);
        if (request.isActive() != null) {
            specialty.setActive(request.isActive());
        } else {
            specialty.setActive(true);
        }

        Specialty saved = specialtyRepository.save(specialty);
        return specialtyMapper.toDetailResponse(saved);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_SPECIALTIES, allEntries = true)
    public SpecialtyDetailResponse updateSpecialty(UUID id, UpdateSpecialtyRequest request) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(EntityNotFoundException::new);

        specialtyMapper.applyUpdate(specialty, request);
        Specialty updated = specialtyRepository.save(specialty);
        return specialtyMapper.toDetailResponse(updated);
    }
}
