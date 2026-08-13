package com.elevate.health_care.features.doctor.mapper;

import com.elevate.health_care.features.doctor.dto.CredentialRequest;
import com.elevate.health_care.features.doctor.dto.CredentialResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileUpdateRequest;
import com.elevate.health_care.features.doctor.entity.Credential;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import java.util.List;
import org.springframework.stereotype.Component;

/** Hand-written {@code DoctorProfile} Entity &lt;-&gt; DTO mapper (CLAUDE.md §6). */
@Component
public class DoctorProfileMapper {

    public DoctorProfileResponse toResponse(DoctorProfile profile) {
        List<CredentialResponse> credentials = profile.getCredentials() == null
                ? List.of()
                : profile.getCredentials().stream().map(this::toCredentialResponse).toList();
        return new DoctorProfileResponse(
                profile.getId(),
                profile.getUser().getName(),
                profile.getUser().getEmail(),
                profile.getUser().getPhone(),
                profile.getBio(),
                profile.getSpecialties(),
                profile.getPricePerVisit(),
                credentials);
    }

    /** Mutates the update-eligible fields of {@code profile} in place from {@code request}. */
    public void applyUpdate(DoctorProfile profile, DoctorProfileUpdateRequest request) {
        profile.setBio(request.bio());
        profile.setSpecialties(request.specialties());
        profile.setPricePerVisit(request.pricePerVisit());
    }

    public CredentialResponse toCredentialResponse(Credential credential) {
        return new CredentialResponse(credential.getId(), credential.getTitle(), credential.getIssuer(),
                credential.getYear());
    }

    public Credential toCredentialEntity(CredentialRequest request) {
        Credential credential = new Credential();
        credential.setTitle(request.title());
        credential.setIssuer(request.issuer());
        credential.setYear(request.year());
        return credential;
    }
}
