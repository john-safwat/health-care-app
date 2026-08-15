package com.elevate.health_care.features.telemedicine.repository;

import com.elevate.health_care.features.telemedicine.entity.TelemedicineMessage;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TelemedicineMessageRepository extends JpaRepository<TelemedicineMessage, UUID> {

    Page<TelemedicineMessage> findBySessionIdOrderBySentAtAsc(UUID sessionId, Pageable pageable);

    List<TelemedicineMessage> findBySessionIdOrderBySentAtAsc(UUID sessionId);
}
