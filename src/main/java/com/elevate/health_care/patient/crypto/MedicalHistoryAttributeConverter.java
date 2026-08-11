package com.elevate.health_care.patient.crypto;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * JPA {@link AttributeConverter} that encrypts the patient's {@code medical_history}
 * at rest via {@link AesGcmTextEncryptor} and decrypts it transparently on read.
 * Registered as a Spring bean (Spring Boot auto-registers {@code AttributeConverter}
 * beans with Hibernate) so the converter is constructor-injected; it is only applied
 * where {@code @Convert(converter = MedicalHistoryAttributeConverter.class)} is
 * declared — never auto-applied to other {@code String} columns.
 */
@Component
@Converter
@RequiredArgsConstructor
public class MedicalHistoryAttributeConverter implements AttributeConverter<String, String> {

    private final AesGcmTextEncryptor encryptor;

    @Override
    public String convertToDatabaseColumn(String plaintext) {
        return plaintext == null ? null : encryptor.encrypt(plaintext);
    }

    @Override
    public String convertToEntityAttribute(String ciphertext) {
        return ciphertext == null ? null : encryptor.decrypt(ciphertext);
    }
}
