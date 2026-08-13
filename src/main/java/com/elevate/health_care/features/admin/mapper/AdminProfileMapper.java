package com.elevate.health_care.features.admin.mapper;

import com.elevate.health_care.features.admin.dto.AdminProfileResponse;
import com.elevate.health_care.features.admin.dto.AdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.entity.AdminProfile;
import org.springframework.stereotype.Component;

/** Hand-written {@code AdminProfile} Entity &lt;-&gt; DTO mapper (CLAUDE.md §6). */
@Component
public class AdminProfileMapper {

    public AdminProfileResponse toResponse(AdminProfile profile) {
        return new AdminProfileResponse(
                profile.getId(),
                profile.getUser().getName(),
                profile.getUser().getEmail(),
                profile.getUser().getPhone(),
                profile.getDepartment(),
                profile.getPermissionsLevel());
    }

    /** Mutates the update-eligible fields of {@code profile} in place from {@code request}. */
    public void applyUpdate(AdminProfile profile, AdminProfileUpdateRequest request) {
        profile.setDepartment(request.department());
    }
}
