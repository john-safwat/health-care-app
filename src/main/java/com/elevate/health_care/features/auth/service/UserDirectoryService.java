package com.elevate.health_care.features.auth.service;

import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.enitity.AppUser;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserDirectoryService {

    Optional<UserSummaryResponse> getUserSummary(UUID userId);

    Map<UUID, UserSummaryResponse> getUserSummaries(Collection<UUID> userIds);

    Optional<AppUser> findUserByEmail(String email);

    Optional<AppUser> findUserById(UUID userId);

    Page<UserSummaryResponse> searchUsers(String role, String search, Pageable pageable);
}
