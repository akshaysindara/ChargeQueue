package com.chargequeue.scheduler;

import com.chargequeue.config.QueueProperties;
import com.chargequeue.entity.*;
import com.chargequeue.repository.BookingRepository;
import com.chargequeue.repository.ChargerRepository;
import com.chargequeue.repository.QueueEntryRepository;
import com.chargequeue.service.QueueService;
import com.chargequeue.service.StationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class ReservationAndQueueScheduler {

    private final BookingRepository bookingRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final ChargerRepository chargerRepository;
    private final QueueService queueService;
    private final StationService stationService;
    private final QueueProperties queueProperties;

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void processExpirationsAndQueueAging() {
        LocalDateTime now = LocalDateTime.now();

        // 1. Expire unstarted bookings past grace window
        LocalDateTime bookingCutoff = now.minusMinutes(queueProperties.getBookingGraceMinutes());
        List<Booking> expiredBookings = bookingRepository.findExpiredUnstartedBookings(bookingCutoff);
        for (Booking b : expiredBookings) {
            b.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(b);
            Charger c = b.getCharger();
            if (c.getStatus() == ChargerStatus.RESERVED) {
                c.setStatus(ChargerStatus.AVAILABLE);
                chargerRepository.save(c);
                queueService.allocateNextEligible(b.getStation().getId(), c.getId());
            }
            stationService.refreshStationAvailability(b.getStation().getId());
        }

        // 2. Expire allocated queue entries if driver didn't start charging within hold window
        LocalDateTime allocCutoff = now.minusMinutes(queueProperties.getAllocationHoldMinutes());
        List<QueueEntry> expiredAllocations = queueEntryRepository.findByStatusAndAllocatedAtBefore(QueueStatus.ALLOCATED, allocCutoff);
        for (QueueEntry q : expiredAllocations) {
            q.setStatus(QueueStatus.EXPIRED);
            queueEntryRepository.save(q);
            if (q.getAllocatedCharger() != null) {
                Charger c = q.getAllocatedCharger();
                if (c.getStatus() == ChargerStatus.RESERVED) {
                    c.setStatus(ChargerStatus.AVAILABLE);
                    chargerRepository.save(c);
                    queueService.allocateNextEligible(q.getStation().getId(), c.getId());
                }
            }
            stationService.refreshStationAvailability(q.getStation().getId());
        }
    }
}
