package com.elevate.health_care.features.review.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.service.ReservationService;
import com.elevate.health_care.features.review.dto.CreateReviewRequest;
import com.elevate.health_care.features.review.dto.ReviewResponse;
import com.elevate.health_care.features.review.dto.ReviewSummaryResponse;
import com.elevate.health_care.features.review.entity.Review;
import com.elevate.health_care.features.review.mapper.ReviewMapper;
import com.elevate.health_care.features.review.repository.ReviewRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private ReservationService reservationService;
    @Mock
    private UserDirectoryService userDirectoryService;
    @Mock
    private ClinicService clinicService;

    private ReviewMapper reviewMapper;
    private ReviewServiceImpl reviewService;

    @BeforeEach
    void setUp() {
        reviewMapper = Mappers.getMapper(ReviewMapper.class);
        reviewService = new ReviewServiceImpl(
                reviewRepository,
                reservationService,
                reviewMapper,
                userDirectoryService,
                clinicService
        );
    }

    @Test
    void createReview_whenReservationCompleted_createsSuccessfully() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId, patientId, "Patient", "+201000000000",
                null, null, doctorId, "Doctor", null, null,
                ReservationType.IN_PERSON, ReservationStatus.COMPLETED,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                BigDecimal.valueOf(300), null, null, null, Instant.now(), Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);
        when(reviewRepository.existsByReservationId(reservationId)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(i -> {
            Review r = i.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        CreateReviewRequest request = new CreateReviewRequest(reservationId, 5, "Great doctor!", false);

        ReviewResponse response = reviewService.createReview(patientId, request);

        assertNotNull(response.id());
        assertEquals(patientId, response.patientId());
        assertEquals(doctorId, response.doctorId());
        assertEquals(5, response.rating());
        assertEquals("Great doctor!", response.comment());
    }

    @Test
    void createReview_whenReservationNotCompleted_throwsIllegalStateException() {
        UUID patientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId, patientId, "Patient", "+201000000000",
                null, null, UUID.randomUUID(), "Doctor", null, null,
                ReservationType.IN_PERSON, ReservationStatus.CONFIRMED,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                BigDecimal.valueOf(300), null, null, null, Instant.now(), Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);

        CreateReviewRequest request = new CreateReviewRequest(reservationId, 5, "Too early", false);

        assertThrows(IllegalStateException.class, () -> reviewService.createReview(patientId, request));
    }

    @Test
    void createReview_whenReservationNotOwnedByPatient_throwsEntityNotFoundException() {
        UUID patientId = UUID.randomUUID();
        UUID otherPatientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId, otherPatientId, "Patient", "+201000000000",
                null, null, UUID.randomUUID(), "Doctor", null, null,
                ReservationType.IN_PERSON, ReservationStatus.COMPLETED,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                BigDecimal.valueOf(300), null, null, null, Instant.now(), Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);

        CreateReviewRequest request = new CreateReviewRequest(reservationId, 5, "Unauthorized", false);

        assertThrows(EntityNotFoundException.class, () -> reviewService.createReview(patientId, request));
    }

    @Test
    void createReview_whenAlreadyReviewed_throwsIllegalStateException() {
        UUID patientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId, patientId, "Patient", "+201000000000",
                null, null, UUID.randomUUID(), "Doctor", null, null,
                ReservationType.IN_PERSON, ReservationStatus.COMPLETED,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                BigDecimal.valueOf(300), null, null, null, Instant.now(), Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);
        when(reviewRepository.existsByReservationId(reservationId)).thenReturn(true);

        CreateReviewRequest request = new CreateReviewRequest(reservationId, 5, "Duplicate", false);

        assertThrows(IllegalStateException.class, () -> reviewService.createReview(patientId, request));
    }

    @Test
    void getDoctorReviews_computesAverageAndMasksAnonymous() {
        UUID doctorId = UUID.randomUUID();

        Review r1 = new Review();
        r1.setId(UUID.randomUUID());
        r1.setDoctorId(doctorId);
        r1.setPatientId(UUID.randomUUID());
        r1.setRating(5);
        r1.setAnonymous(true);

        Review r2 = new Review();
        r2.setId(UUID.randomUUID());
        r2.setDoctorId(doctorId);
        r2.setPatientId(UUID.randomUUID());
        r2.setRating(4);
        r2.setAnonymous(false);

        UserSummaryResponse patient2 = new UserSummaryResponse(
                r2.getPatientId(), "Jane Doe", "jane@example.com", "+201000000000", "PATIENT", Instant.now()
        );

        UserSummaryResponse docUser = new UserSummaryResponse(
                doctorId, "Dr. Test", "doc@example.com", "+201000000000", "DOCTOR", Instant.now()
        );

        Pageable pageable = PageRequest.of(0, 10);
        when(reviewRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId, pageable))
                .thenReturn(new PageImpl<>(List.of(r1, r2), pageable, 2));
        when(reviewRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId)).thenReturn(List.of(r1, r2));
        when(reviewRepository.countByDoctorId(doctorId)).thenReturn(2L);
        when(userDirectoryService.getUserSummary(doctorId)).thenReturn(Optional.of(docUser));
        when(userDirectoryService.getUserSummary(r2.getPatientId())).thenReturn(Optional.of(patient2));

        ReviewSummaryResponse summary = reviewService.getDoctorReviews(doctorId, pageable);

        assertEquals(4.5, summary.averageRating());
        assertEquals(2, summary.totalReviews());
        assertEquals("Anonymous Patient", summary.reviews().getContent().get(0).patientName());
        assertEquals("Jane Doe", summary.reviews().getContent().get(1).patientName());
    }

    @Test
    void deleteReview_whenOwner_deletesSuccessfully() {
        UUID patientId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();

        Review review = new Review();
        review.setId(reviewId);
        review.setPatientId(patientId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        reviewService.deleteReview(patientId, reviewId);

        verify(reviewRepository).delete(review);
    }
}
