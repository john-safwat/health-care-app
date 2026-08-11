package com.elevate.health_care.patient.mapper;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.patient.dto.response.PatientResponse;
import com.elevate.health_care.patient.entity.Patient;
import org.springframework.stereotype.Component;

@Component
public class PatientMapper {

    public PatientResponse toResponse(Patient patient) {
        AppUser user = patient.getUser();
        return new PatientResponse(
                patient.getId(),
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                patient.getDateOfBirth(),
                patient.getGender(),
                patient.getAddress(),
                patient.getInsuranceProvider(),
                patient.getPolicyNumber(),
                patient.getMedicalHistory());
    }
}
