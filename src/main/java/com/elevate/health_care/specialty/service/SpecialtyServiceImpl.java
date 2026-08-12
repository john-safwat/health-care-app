package com.elevate.health_care.specialty.service;

import com.elevate.health_care.common.exception.DuplicateResourceException;
import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.specialty.dto.request.SpecialtyRequest;
import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;
import com.elevate.health_care.specialty.entity.Specialty;
import com.elevate.health_care.specialty.mapper.SpecialtyMapper;
import com.elevate.health_care.specialty.repository.SpecialtyRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SpecialtyServiceImpl implements SpecialtyService {

    private final SpecialtyRepository specialtyRepository;
    private final SpecialtyMapper specialtyMapper;

    @Override
    @Transactional(readOnly = true)
    public List<SpecialtyResponse> list() {
        return specialtyRepository.findAll().stream()
                .map(specialtyMapper::toResponse)
                .sorted(Comparator.comparing(SpecialtyResponse::name))
                .toList();
    }

    @Override
    @Transactional
    public SpecialtyResponse create(SpecialtyRequest request) {
        String name = normalizeName(request.name());
        findByName(name).ifPresent(existing -> {
            throw new DuplicateResourceException(
                    MessageKeys.ERROR_SPECIALTY_ALREADY_EXISTS,
                    "A specialty with this name already exists.");
        });
        Specialty specialty = specialtyMapper.toEntity(request);
        specialty.setName(name);
        Specialty saved = saveWithDuplicateGuard(specialty);
        log.info("Specialty {} created", saved.getId());
        return specialtyMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public SpecialtyResponse update(UUID id, SpecialtyRequest request) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        MessageKeys.ERROR_SPECIALTY_NOT_FOUND, "Specialty not found."));
        String name = normalizeName(request.name());
        findByName(name).filter(existing -> !existing.getId().equals(id)).ifPresent(existing -> {
            throw new DuplicateResourceException(
                    MessageKeys.ERROR_SPECIALTY_ALREADY_EXISTS,
                    "A specialty with this name already exists.");
        });
        specialtyMapper.applyUpdate(specialty, request);
        specialty.setName(name);
        Specialty saved = saveWithDuplicateGuard(specialty);
        log.info("Specialty {} updated", saved.getId());
        return specialtyMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Specialty specialty = specialtyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        MessageKeys.ERROR_SPECIALTY_NOT_FOUND, "Specialty not found."));
        try {
            specialtyRepository.delete(specialty);
            specialtyRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException(
                    MessageKeys.ERROR_SPECIALTY_IN_USE,
                    "Specialty is in use by one or more doctors and cannot be deleted.");
        }
        log.info("Specialty {} deleted", id);
    }

    /**
     * The {@code UNIQUE} constraint on {@code specialty.name} guards against a
     * concurrent duplicate the pre-check cannot see; a violation there is the
     * same 409, not a raw {@link DataIntegrityViolationException} (same pattern
     * as {@code AuthServiceImpl}).
     */
    private Specialty saveWithDuplicateGuard(Specialty specialty) {
        try {
            return specialtyRepository.saveAndFlush(specialty);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException(
                    MessageKeys.ERROR_SPECIALTY_ALREADY_EXISTS,
                    "A specialty with this name already exists.");
        }
    }

    private Optional<Specialty> findByName(String name) {
        return specialtyRepository.findByName(name);
    }

    private String normalizeName(String name) {
        return name.trim();
    }
}
