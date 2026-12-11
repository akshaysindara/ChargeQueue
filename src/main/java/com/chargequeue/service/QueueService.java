package com.chargequeue.service;

import com.chargequeue.algorithm.QueuePriorityCalculator;
import com.chargequeue.dto.QueueDtos;
import com.chargequeue.entity.*;
import com.chargequeue.exception.BadRequestException;
import com.chargequeue.exception.ConflictException;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.ChargerRepository;
import com.chargequeue.repository.ChargingStationRepository;
import com.chargequeue.repository.QueueEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

@Service
@RequiredArgsConstructor
public class QueueService {

    private final QueueEntryRepository queueEntryRepository;
    private final ChargingStationRepository stationRepository;
    private final ChargerRepository chargerRepository;
    private final VehicleService vehicleService;
    private final UserService userService;
    private final StationService stationService;
    private final QueuePriorityCalculator priorityCalculator;
    private final NotificationService notificationService;
    private final WebSocketBroadcastService broadcastService;
    private final EntityMapper mapper;

    private static final Comparator<QueueEntry> QUEUE_COMPARATOR = Comparator
            .comparing(QueueEntry::getPriorityScore, Comparator.reverseOrder())
            .thenComparing(QueueEntry::getJoinedAt)
            .thenComparing(QueueEntry::getId);

    @Transactional
    public QueueDtos.QueueEntryResponse joinQueue(Long userId, QueueDtos.JoinQueueRequest req) {
        User user = userService.getUserById(userId);
        Vehicle vehicle = vehicleService.getOwnedVehicle(req.getVehicleId(), userId);
        ChargingStation station = stationRepository.findById(req.getStationId())
                .orElseThrow(() -> new ResourceNotFoundException("Station not found."));

        if (station.getStatus() != StationStatus.OPEN) {
            throw new BadRequestException("Cannot join queue: station is currently " + station.getStatus());
        }

        boolean hasCompatibleCharger = chargerRepository.findByStationIdOrderByChargerCodeAsc(station.getId()).stream()
                .anyMatch(c -> c.getConnectorType() == vehicle.getSupportedConnectorType()
                        && c.getStatus() != ChargerStatus.OUT_OF_SERVICE);
        if (!hasCompatibleCharger) {
            throw new BadRequestException("This station has no operational chargers compatible with " + vehicle.getSupportedConnectorType());
        }

        Optional<QueueEntry> existing = queueEntryRepository.findFirstByUserIdAndStationIdAndStatusIn(
                userId, station.getId(), List.of(QueueStatus.WAITING, QueueStatus.ALLOCATED));
        if (existing.isPresent()) {
            throw new ConflictException("You already have an active queue entry at this station.");
        }

        BigDecimal currentPct = req.getCurrentBatteryPct() != null ? req.getCurrentBatteryPct() : vehicle.getCurrentBatteryPct();
        BigDecimal desiredPct = req.getDesiredBatteryPct() != null ? req.getDesiredBatteryPct() : vehicle.getDesiredBatteryPct();
        if (desiredPct.compareTo(currentPct) < 0) {
            throw new BadRequestException("Desired battery percentage cannot be lower than current battery percentage.");
        }

        BigDecimal requiredEnergy = vehicle.getBatteryCapacityKwh()
                .multiply(desiredPct.subtract(currentPct))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        LocalDateTime now = LocalDateTime.now();
        double score = priorityCalculator.calculatePriorityScore(
                currentPct.doubleValue(), requiredEnergy.doubleValue(), now, now);

        QueueEntry entry = QueueEntry.builder()
                .user(user)
                .vehicle(vehicle)
                .station(station)
                .preferredConnectorType(vehicle.getSupportedConnectorType())
                .batteryUrgencyPct(currentPct)
                .desiredBatteryPct(desiredPct)
                .requiredEnergyKwh(requiredEnergy)
                .priorityScore(score)
                .status(QueueStatus.WAITING)
                .joinedAt(now)
                .build();

        QueueEntry saved = queueEntryRepository.save(entry);
        recalculateStationQueue(station.getId());

        // If a compatible charger is already available right now, allocate immediately!
        chargerRepository.findByStationIdAndConnectorTypeAndStatus(
                        station.getId(), vehicle.getSupportedConnectorType(), ChargerStatus.AVAILABLE)
                .stream()
                .findFirst()
                .ifPresent(c -> allocateNextEligible(station.getId(), c.getId()));

        stationService.refreshStationAvailability(station.getId());
        broadcastService.broadcastStationUpdate(station.getId(), "QUEUE_UPDATED", "Driver joined the waiting queue.");

        QueueEntry refreshed = queueEntryRepository.findById(saved.getId()).orElse(saved);
        return mapper.toQueueEntryResponse(refreshed);
    }

    @Transactional(readOnly = true)
    public List<QueueDtos.QueueEntryResponse> getStationQueue(Long stationId) {
        stationService.findEntityById(stationId);
        return queueEntryRepository.findByStationIdAndStatusInOrderByPriorityScoreDescJoinedAtAscIdAsc(
                        stationId, List.of(QueueStatus.WAITING, QueueStatus.ALLOCATED))
                .stream()
                .map(mapper::toQueueEntryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<QueueDtos.QueueEntryResponse> getUserQueueEntries(Long userId) {
        return queueEntryRepository.findByUserIdOrderByJoinedAtDesc(userId)
                .stream()
                .map(mapper::toQueueEntryResponse)
                .toList();
    }

    @Transactional
    public void leaveQueue(Long userId, Long queueId, boolean isAdmin) {
        QueueEntry entry = queueEntryRepository.findById(queueId)
                .orElseThrow(() -> new ResourceNotFoundException("Queue entry not found."));
        if (!isAdmin && !entry.getUser().getId().equals(userId)) {
            throw new BadRequestException("You can only cancel your own queue entry.");
        }
        if (entry.getStatus() != QueueStatus.WAITING && entry.getStatus() != QueueStatus.ALLOCATED) {
            throw new BadRequestException("Queue entry is already " + entry.getStatus());
        }

        if (entry.getStatus() == QueueStatus.ALLOCATED && entry.getAllocatedCharger() != null) {
            Charger charger = entry.getAllocatedCharger();
            if (charger.getStatus() == ChargerStatus.RESERVED) {
                charger.setStatus(ChargerStatus.AVAILABLE);
                chargerRepository.save(charger);
                allocateNextEligible(entry.getStation().getId(), charger.getId());
            }
        }

        entry.setStatus(QueueStatus.CANCELLED);
        queueEntryRepository.save(entry);
        recalculateStationQueue(entry.getStation().getId());
        stationService.refreshStationAvailability(entry.getStation().getId());
        broadcastService.broadcastStationUpdate(entry.getStation().getId(), "QUEUE_UPDATED", "Queue entry cancelled.");
    }

    /**
     * Uses Java PriorityQueue over MySQL-persisted WAITING entries to select the highest-priority
     * driver compatible with the newly available charger.
     */
    @Transactional
    public Optional<QueueEntry> allocateNextEligible(Long stationId, Long availableChargerId) {
        Charger charger = chargerRepository.findByIdForUpdate(availableChargerId).orElse(null);
        if (charger == null || charger.getStatus() != ChargerStatus.AVAILABLE) {
            return Optional.empty();
        }

        List<QueueEntry> waiting = queueEntryRepository
                .findByStationIdAndStatusOrderByPriorityScoreDescJoinedAtAscIdAsc(stationId, QueueStatus.WAITING);
        if (waiting.isEmpty()) {
            return Optional.empty();
        }

        LocalDateTime now = LocalDateTime.now();
        PriorityQueue<QueueEntry> pq = new PriorityQueue<>(QUEUE_COMPARATOR);

        for (QueueEntry q : waiting) {
            // Filter strictly by connector compatibility so an incompatible vehicle is never allocated
            if (q.getPreferredConnectorType() == charger.getConnectorType()) {
                double updatedScore = priorityCalculator.calculatePriorityScore(
                        q.getBatteryUrgencyPct().doubleValue(),
                        q.getRequiredEnergyKwh().doubleValue(),
                        q.getJoinedAt(),
                        now);
                q.setPriorityScore(updatedScore);
                pq.offer(q);
            }
        }

        if (pq.isEmpty()) {
            return Optional.empty();
        }

        QueueEntry winner = pq.poll();
        winner.setStatus(QueueStatus.ALLOCATED);
        winner.setAllocatedCharger(charger);
        winner.setAllocatedAt(now);
        winner.setQueuePosition(0);
        winner.setEstimatedWaitMinutes(0);
        queueEntryRepository.save(winner);

        charger.setStatus(ChargerStatus.RESERVED);
        chargerRepository.save(charger);

        recalculateStationQueue(stationId);
        stationService.refreshStationAvailability(stationId);

        notificationService.sendNotification(
                winner.getUser(),
                "Charger Allocated!",
                String.format("Charger %s (%s) at %s is now reserved for you. Please start your session within 15 minutes.",
                        charger.getChargerCode(), charger.getConnectorType(), winner.getStation().getName()),
                "QUEUE_ALLOCATED"
        );
        broadcastService.broadcastStationUpdate(stationId, "QUEUE_ALLOCATED",
                "Charger " + charger.getChargerCode() + " allocated to priority queue driver.");

        return Optional.of(winner);
    }

    @Transactional
    public void recalculateStationQueue(Long stationId) {
        List<QueueEntry> waiting = queueEntryRepository
                .findByStationIdAndStatusOrderByPriorityScoreDescJoinedAtAscIdAsc(stationId, QueueStatus.WAITING);
        LocalDateTime now = LocalDateTime.now();
        PriorityQueue<QueueEntry> pq = new PriorityQueue<>(QUEUE_COMPARATOR);

        for (QueueEntry q : waiting) {
            double score = priorityCalculator.calculatePriorityScore(
                    q.getBatteryUrgencyPct().doubleValue(),
                    q.getRequiredEnergyKwh().doubleValue(),
                    q.getJoinedAt(),
                    now);
            q.setPriorityScore(score);
            pq.offer(q);
        }

        int pos = 1;
        while (!pq.isEmpty()) {
            QueueEntry q = pq.poll();
            q.setQueuePosition(pos);
            q.setEstimatedWaitMinutes(pos * 20);
            queueEntryRepository.save(q);
            pos++;
        }
    }
}
