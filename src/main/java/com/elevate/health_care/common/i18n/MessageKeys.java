package com.elevate.health_care.common.i18n;

/**
 * Message-bundle keys for system (error/validation/envelope) messages, kept as
 * constants so a typo in code fails a compile/test rather than silently falling
 * back to the default message at runtime. Keys must exist in every bundle under
 * {@code src/main/resources/i18n/} (see {@code docs/05-localization.md}).
 */
public final class MessageKeys {

    public static final String ERROR_UNEXPECTED = "error.unexpected";
    public static final String ERROR_UNAUTHORIZED = "error.unauthorized";
    public static final String ERROR_FORBIDDEN = "error.forbidden";
    public static final String ERROR_VALIDATION = "error.validation";
    public static final String HOME_HELLO = "home.hello";
    public static final String ERROR_USER_NOT_FOUND = "error.userNotFound";
    public static final String ERROR_INVALID_PASSWORD = "error.invalidPassword";
    public static final String AUTH_SIGNUP_SUCCESS = "auth.signup.success";
    public static final String AUTH_LOGIN_SUCCESS = "auth.login.success";
    public static final String AUTH_REFRESH_SUCCESS = "auth.refresh.success";
    public static final String ERROR_EMAIL_ALREADY_REGISTERED = "error.emailAlreadyRegistered";
    public static final String ERROR_PHONE_ALREADY_REGISTERED = "error.phoneAlreadyRegistered";
    public static final String ERROR_ACCOUNT_ALREADY_EXISTS = "error.accountAlreadyExists";
    public static final String ERROR_INVALID_REFRESH_TOKEN = "error.invalidRefreshToken";
    public static final String ERROR_PATIENT_PROFILE_NOT_FOUND = "error.patientProfileNotFound";
    public static final String PATIENT_PROFILE_FETCHED = "patient.profile.fetched";
    public static final String PATIENT_PROFILE_UPDATED = "patient.profile.updated";
    public static final String ERROR_DOCTOR_NOT_FOUND = "error.doctorNotFound";
    public static final String ERROR_SPECIALTY_NOT_FOUND = "error.specialtyNotFound";
    public static final String ERROR_SPECIALTY_ALREADY_EXISTS = "error.specialtyAlreadyExists";
    public static final String ERROR_SPECIALTY_IN_USE = "error.specialtyInUse";
    public static final String DOCTOR_PROFILE_FETCHED = "doctor.profile.fetched";
    public static final String DOCTOR_PROFILE_UPDATED = "doctor.profile.updated";
    public static final String DOCTOR_AVAILABILITY_FETCHED = "doctor.availability.fetched";
    public static final String DOCTOR_AVAILABILITY_UPDATED = "doctor.availability.updated";
    public static final String DOCTOR_FOUND = "doctor.found";
    public static final String DOCTOR_SEARCH_RESULTS = "doctor.search.results";
    public static final String SPECIALTIES_FETCHED = "specialty.list.fetched";
    public static final String SPECIALTY_CREATED = "specialty.created";
    public static final String SPECIALTY_UPDATED = "specialty.updated";
    public static final String DOCTOR_AVAILABILITY_INVALID_RANGE = "doctor.availability.invalidRange";

    private MessageKeys() {
        // not instantiable
    }
}
