package com.elevate.health_care.features.auth.service;

import com.elevate.health_care.common.config.CacheConfig;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserDirectoryServiceImpl implements UserDirectoryService {

    private final AuthRepository authRepository;
    private final CacheManager cacheManager;

    @Override
    @Cacheable(cacheNames = CacheConfig.CACHE_USER_DIRECTORY, key = "#userId", unless = "#result == null")
    public Optional<UserSummaryResponse> getUserSummary(UUID userId) {
        return authRepository.findById(userId).map(this::toSummaryResponse);
    }

    @Override
    public Map<UUID, UserSummaryResponse> getUserSummaries(Collection<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }

        Cache cache = (cacheManager != null) ? cacheManager.getCache(CacheConfig.CACHE_USER_DIRECTORY) : null;
        Map<UUID, UserSummaryResponse> result = new HashMap<>();
        List<UUID> missingIds = new ArrayList<>();

        if (cache != null) {
            for (UUID id : userIds) {
                UserSummaryResponse cached = cache.get(id, UserSummaryResponse.class);
                if (cached != null) {
                    result.put(id, cached);
                } else {
                    missingIds.add(id);
                }
            }
        } else {
            missingIds.addAll(userIds);
        }

        if (!missingIds.isEmpty()) {
            List<AppUser> fetched = authRepository.findAllById(missingIds);
            for (AppUser user : fetched) {
                UserSummaryResponse summary = toSummaryResponse(user);
                result.put(user.getId(), summary);
                if (cache != null) {
                    cache.put(user.getId(), summary);
                }
            }
        }

        return result;
    }

    @Override
    public Optional<AppUser> findUserByEmail(String email) {
        return authRepository.findByEmail(email);
    }

    @Override
    public Optional<AppUser> findUserById(UUID userId) {
        return authRepository.findById(userId);
    }

    @Override
    public Page<UserSummaryResponse> searchUsers(String role, String search, Pageable pageable) {
        Specification<AppUser> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null && !role.isBlank()) {
                try {
                    UserRoles userRole = UserRoles.valueOf(role.trim().toUpperCase());
                    predicates.add(cb.isMember(userRole, root.get("roles")));
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate nameLike = cb.like(cb.lower(root.get("name")), pattern);
                Predicate emailLike = cb.like(cb.lower(root.get("email")), pattern);
                predicates.add(cb.or(nameLike, emailLike));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return authRepository.findAll(spec, pageable).map(this::toSummaryResponse);
    }

    private UserSummaryResponse toSummaryResponse(AppUser user) {
        String roleStr = user.getRoles().isEmpty() ? "" : user.getRoles().iterator().next().name();
        return new UserSummaryResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                roleStr,
                user.getCreatedAt()
        );
    }
}
