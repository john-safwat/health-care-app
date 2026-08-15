package com.elevate.health_care.features.payment.mapper;

import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "patientName", ignore = true)
    PaymentResponse toResponse(Payment payment);
}
