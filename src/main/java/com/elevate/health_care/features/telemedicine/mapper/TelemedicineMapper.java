package com.elevate.health_care.features.telemedicine.mapper;

import com.elevate.health_care.features.telemedicine.dto.TelemedicineMessageResponse;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineSessionResponse;
import com.elevate.health_care.features.telemedicine.entity.TelemedicineMessage;
import com.elevate.health_care.features.telemedicine.entity.TelemedicineSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TelemedicineMapper {

    @Mapping(target = "doctorName", ignore = true)
    @Mapping(target = "patientName", ignore = true)
    TelemedicineSessionResponse toSessionResponse(TelemedicineSession session);

    @Mapping(target = "senderName", ignore = true)
    @Mapping(source = "read", target = "isRead")
    TelemedicineMessageResponse toMessageResponse(TelemedicineMessage message);
}
