package com.chargequeue.repository;

import com.chargequeue.entity.ChargingSession;
import com.chargequeue.entity.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChargingSessionRepository extends JpaRepository<ChargingSession, Long> {
    List<ChargingSession> findByUserIdOrderByStartTimeDesc(Long userId);
    List<ChargingSession> findAllByOrderByStartTimeDesc();
    List<ChargingSession> findByStatus(SessionStatus status);
    Optional<ChargingSession> findFirstByChargerIdAndStatus(Long chargerId, SessionStatus status);
    long countByStatus(SessionStatus status);
}
