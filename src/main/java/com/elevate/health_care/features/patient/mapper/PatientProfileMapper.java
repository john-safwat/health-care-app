package com.elevate.health_care.features.patient.mapper;

import com.elevate.health_care.features.patient.dto.DependentRequest;
import com.elevate.health_care.features.patient.dto.DependentResponse;
import com.elevate.health_care.features.patient.dto.InsuranceRequest;
import com.elevate.health_care.features.patient.dto.InsuranceResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileUpdateRequest;
import com.elevate.health_care.features.patient.entity.Dependent;
import com.elevate.health_care.features.patient.entity.InsurancePlan;
import com.elevate.health_care.features.patient.entity.PatientProfile;
import java.util.List;
import org.springframework.stereotype.Component;

/** Hand-written {@code PatientProfile} Entity &lt;-&gt; DTO mapper (CLAUDE.md §6). */
@Component
public class PatientProfileMapper {

    public PatientProfileResponse toResponse(PatientProfile profile) {
        List<DependentResponse> dependents = profile.getDependents() == null
                ? List.of()
                : profile.getDependents().stream().map(this::toDependentResponse).toList();
        return new PatientProfileResponse(
                profile.getId(),
                profile.getUser().getName(),
                profile.getUser().getEmail(),
                profile.getUser().getPhone(),
                profile.getDob(),
                profile.getAllergies(),
                toInsuranceResponse(profile.getInsurance()),
                dependents);
    }

    /** Mutates the update-eligible fields of {@code profile} in place from {@code request}. */
    public void applyUpdate(PatientProfile profile, PatientProfileUpdateRequest request) {
        profile.setDob(request.dob());
        profile.setAllergies(request.allergies());
        profile.setInsurance(toInsurancePlan(request.insurance()));
    }

    public DependentResponse toDependentResponse(Dependent dependent) {
        return new DependentResponse(
                dependent.getId(), dependent.getName(), dependent.getDob(), dependent.getRelationship());
    }

    public Dependent toDependentEntity(DependentRequest request) {
        Dependent dependent = new Dependent();
        applyDependentUpdate(dependent, request);
        return dependent;
    }

    public void applyDependentUpdate(Dependent dependent, DependentRequest request) {
        dependent.setName(request.name());
        dependent.setDob(request.dob());
        dependent.setRelationship(request.relationship());
    }

    private InsuranceResponse toInsuranceResponse(InsurancePlan plan) {
        if (plan == null) {
            return null;
        }
        return new InsuranceResponse(
                plan.getProviderName(), plan.getPolicyNumber(), plan.getGroupNumber(), plan.getValidUntil());
    }

    private InsurancePlan toInsurancePlan(InsuranceRequest request) {
        if (request == null) {
            return null;
        }
        InsurancePlan plan = new InsurancePlan();
        plan.setProviderName(request.providerName());
        plan.setPolicyNumber(request.policyNumber());
        plan.setGroupNumber(request.groupNumber());
        plan.setValidUntil(request.validUntil());
        return plan;
    }
}
