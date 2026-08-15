package com.elevate.health_care.features.reservation.mapper;

import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patientId", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "price", ignore = true)
    @Mapping(target = "cancellationReason", ignore = true)
    @Mapping(target = "cancelledBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Reservation toEntity(CreateReservationRequest request);

    @Mapping(target = "patientName", ignore = true)
    @Mapping(target = "patientPhone", ignore = true)
    @Mapping(target = "dependentName", ignore = true)
    @Mapping(target = "doctorName", ignore = true)
    @Mapping(target = "clinicName", ignore = true)
    ReservationResponse toResponse(Reservation reservation);
}
