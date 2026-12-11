package com.chargequeue.repository;

import com.chargequeue.entity.Booking;
import com.chargequeue.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByStartTimeDesc(Long userId);
    List<Booking> findAllByOrderByCreatedAtDesc();
    long countByStatusIn(List<BookingStatus> statuses);

    @Query("SELECT b FROM Booking b WHERE b.charger.id = :chargerId " +
           "AND b.status IN ('PENDING', 'CONFIRMED') " +
           "AND b.startTime < :endTime AND b.endTime > :startTime")
    List<Booking> findOverlappingBookings(@Param("chargerId") Long chargerId,
                                          @Param("startTime") LocalDateTime startTime,
                                          @Param("endTime") LocalDateTime endTime);

    @Query("SELECT b FROM Booking b WHERE b.status IN ('PENDING', 'CONFIRMED') AND b.startTime < :cutoff")
    List<Booking> findExpiredUnstartedBookings(@Param("cutoff") LocalDateTime cutoff);
}
