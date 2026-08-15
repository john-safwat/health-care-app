package com.elevate.health_care.features.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.config.CacheConfig;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

@ExtendWith(MockitoExtension.class)
class UserDirectoryServiceImplTest {

    @Mock
    private AuthRepository authRepository;
    @Mock
    private CacheManager cacheManager;
    @Mock
    private Cache cache;

    private UserDirectoryServiceImpl userDirectoryService;

    @BeforeEach
    void setUp() {
        userDirectoryService = new UserDirectoryServiceImpl(authRepository, cacheManager);
    }

    @Test
    void getUserSummary_findsUserAndReturnsResponse() {
        UUID userId = UUID.randomUUID();
        AppUser user = new AppUser();
        user.setId(userId);
        user.setName("Dr. Sarah");
        user.setEmail("sarah@example.com");
        user.setRoles(Set.of(UserRoles.DOCTOR));

        when(authRepository.findById(userId)).thenReturn(Optional.of(user));

        Optional<UserSummaryResponse> result = userDirectoryService.getUserSummary(userId);

        assertTrue(result.isPresent());
        assertEquals("Dr. Sarah", result.get().name());
        assertEquals("sarah@example.com", result.get().email());
        assertEquals("DOCTOR", result.get().role());
    }

    @Test
    void getUserSummaries_usesCacheForHitsAndFetchesMissesFromRepository() {
        UUID cachedId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();

        UserSummaryResponse cachedUser = new UserSummaryResponse(
                cachedId, "Cached Name", "cached@example.com", null, "PATIENT", Instant.now()
        );

        AppUser dbUser = new AppUser();
        dbUser.setId(missingId);
        dbUser.setName("DB Name");
        dbUser.setEmail("db@example.com");
        dbUser.setRoles(Set.of(UserRoles.DOCTOR));

        when(cacheManager.getCache(CacheConfig.CACHE_USER_DIRECTORY)).thenReturn(cache);
        when(cache.get(cachedId, UserSummaryResponse.class)).thenReturn(cachedUser);
        when(cache.get(missingId, UserSummaryResponse.class)).thenReturn(null);
        when(authRepository.findAllById(List.of(missingId))).thenReturn(List.of(dbUser));

        Map<UUID, UserSummaryResponse> result = userDirectoryService.getUserSummaries(List.of(cachedId, missingId));

        assertEquals(2, result.size());
        assertEquals("Cached Name", result.get(cachedId).name());
        assertEquals("DB Name", result.get(missingId).name());

        verify(cache).put(missingId, result.get(missingId));
    }
}
