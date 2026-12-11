package com.chargequeue.repository;

import com.chargequeue.entity.QueueEntry;
import com.chargequeue.entity.QueueStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface QueueEntryRepository extends JpaRepository<QueueEntry, Long> {
    List<QueueEntry> findByStationIdAndStatusOrderByPriorityScoreDescJoinedAtAscIdAsc(Long stationId, QueueStatus status);
    List<QueueEntry> findByStationIdAndStatusInOrderByPriorityScoreDescJoinedAtAscIdAsc(Long stationId, List<QueueStatus> statuses);
    List<QueueEntry> findByUserIdOrderByJoinedAtDesc(Long userId);
    Optional<QueueEntry> findFirstByUserIdAndStationIdAndStatusIn(Long userId, Long stationId, List<QueueStatus> statuses);
    long countByStatusIn(List<QueueStatus> statuses);
    long countByStationIdAndStatus(Long stationId, QueueStatus status);
    List<QueueEntry> findByStatusAndAllocatedAtBefore(QueueStatus status, LocalDateTime cutoff);
    List<QueueEntry> findByStatus(QueueStatus status);
}
