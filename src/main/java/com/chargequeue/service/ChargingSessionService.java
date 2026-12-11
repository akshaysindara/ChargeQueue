package com.chargequeue.service;

import com.chargequeue.algorithm.ChargingTimeCalculator;
import com.chargequeue.dto.RecommendationDtos;
import com.chargequeue.dto.SessionDtos;
import com.chargequeue.entity.*;
import com.chargequeue.exception.BadRequestException;
import com.chargequeue.exception.ConflictException;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.BookingRepository;
import com.chargequeue.repository.ChargerRepository;
import com.chargequeue.repository.ChargingSessionRepository;
import com.chargequeue.repository.QueueEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChargingSessionService {

    private final ChargingSessionRepository sessionRepository;
    private final BookingRepository bookingRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final ChargerRepository chargerRepository;
    private final VehicleService vehicleService;
    private final UserService userService;
    private final StationService stationService;
    private final QueueService queueService;
    private final ChargingTimeCalculator chargingTimeCalculator;
    private final NotificationService notificationService;
    private final WebSocketBroadcastService broadcastService;
    private final EntityMapper mapper;

    @Transactional
    public SessionDtos.ChargingSessionResponse startSession(Long userId, SessionDtos.StartSessionRequest req, boolean isAdmin) {
        Booking booking = null;
        QueueEntry queueEntry = null;
        User user;
        Vehicle vehicle;
        ChargingStation station;
        Charger charger;

        if (req.getBookingId() != null) {
            booking = bookingRepository.findById(req.getBookingId())
                    .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
            if (!isAdmin && !booking.getUser().getId().equals(userId)) {
                throw new BadRequestException("This booking does not belong to you.");
            }
            if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.PENDING) {
                throw new BadRequestException("Cannot start session: booking is " + booking.getStatus());
            }
            user = booking.getUser();
            vehicle = booking.getVehicle();
            station = booking.getStation();
            charger = chargerRepository.findByIdForUpdate(booking.getCharger().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Charger not found."));
        } else if (req.getQueueEntryId() != null) {
            queueEntry = queueEntryRepository.findById(req.getQueueEntryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Queue entry not found."));
            if (!isAdmin && !queueEntry.getUser().getId().equals(userId)) {
                throw new BadRequestException("This queue entry does not belong to you.");
            }
            if (queueEntry.getStatus() != QueueStatus.ALLOCATED || queueEntry.getAllocatedCharger() == null) {
                throw new BadRequestException("Queue entry has not been allocated a charger yet.");
            }
            user = queueEntry.getUser();
            vehicle = queueEntry.getVehicle();
            station = queueEntry.getStation();
            charger = chargerRepository.findByIdForUpdate(queueEntry.getAllocatedCharger().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Allocated charger not found."));
        } else {
            if (req.getVehicleId() == null || req.getStationId() == null || req.getChargerId() == null) {
                throw new BadRequestException("Provide either bookingId, queueEntryId, or (vehicleId, stationId, chargerId).");
            }
            user = userService.getUserById(userId);
            vehicle = vehicleService.getOwnedVehicle(req.getVehicleId(), userId);
            station = stationService.findEntityById(req.getStationId());
            charger = chargerRepository.findByIdForUpdate(req.getChargerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Charger not found."));
            if (charger.getStatus() != ChargerStatus.AVAILABLE) {
                throw new ConflictException("Charger is currently " + charger.getStatus() + " and cannot start a direct session.");
            }
        }

        if (charger.getStatus() == ChargerStatus.OCCUPIED || charger.getStatus() == ChargerStatus.OUT_OF_SERVICE) {
            throw new ConflictException("Charger " + charger.getChargerCode() + " is currently " + charger.getStatus());
        }
        if (charger.getConnectorType() != vehicle.getSupportedConnectorType()) {
            throw new BadRequestException("Vehicle connector is incompatible with charger " + charger.getChargerCode());
        }

        LocalDateTime now = LocalDateTime.now();
        RecommendationDtos.ChargingTimeResponse est = chargingTimeCalculator.calculate(
                vehicle.getBatteryCapacityKwh().doubleValue(),
                vehicle.getCurrentBatteryPct().doubleValue(),
                vehicle.getDesiredBatteryPct().doubleValue(),
                charger.getPowerRatingKw().doubleValue(),
                null
        );

        charger.setStatus(ChargerStatus.OCCUPIED);
        chargerRepository.save(charger);

        if (queueEntry != null) {
            queueEntry.setStatus(QueueStatus.COMPLETED);
            queueEntryRepository.save(queueEntry);
        }

        ChargingSession session = ChargingSession.builder()
                .booking(booking)
                .queueEntry(queueEntry)
                .user(user)
                .vehicle(vehicle)
                .station(station)
                .charger(charger)
                .startTime(now)
                .estimatedEndTime(now.plusMinutes(Math.max(10, est.getEstimatedMinutes())))
                .initialBatteryPct(vehicle.getCurrentBatteryPct())
                .targetBatteryPct(vehicle.getDesiredBatteryPct())
                .energyDeliveredKwh(BigDecimal.ZERO)
                .totalCost(BigDecimal.ZERO)
                .status(SessionStatus.IN_PROGRESS)
                .build();

        ChargingSession saved = sessionRepository.save(session);
        stationService.refreshStationAvailability(station.getId());
        broadcastService.broadcastStationUpdate(station.getId(), "SESSION_STARTED",
                "Charging session started on charger " + charger.getChargerCode());

        return mapper.toSessionResponse(saved);
    }

    @Transactional
    public SessionDtos.ChargingSessionResponse completeSession(
            Long sessionId, Long userId, boolean isAdmin, SessionDtos.CompleteSessionRequest req) {

        ChargingSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging session not found."));

        if (!isAdmin && !session.getUser().getId().equals(userId)) {
            throw new BadRequestException("You do not have permission to complete this session.");
        }
        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new BadRequestException("Charging session is already " + session.getStatus());
        }

        boolean interrupted = req != null && Boolean.TRUE.equals(req.getInterrupted());
        BigDecimal energy = (req != null && req.getEnergyDeliveredKwh() != null)
                ? req.getEnergyDeliveredKwh()
                : session.getVehicle().getBatteryCapacityKwh()
                    .multiply(session.getTargetBatteryPct().subtract(session.getInitialBatteryPct()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        if (interrupted && (req == null || req.getEnergyDeliveredKwh() == null)) {
            energy = energy.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
        }

        BigDecimal totalCost = energy.multiply(session.getCharger().getPricePerKwh()).setScale(2, RoundingMode.HALF_UP);

        session.setActualEndTime(LocalDateTime.now());
        session.setEnergyDeliveredKwh(energy);
        session.setTotalCost(totalCost);
        session.setStatus(interrupted ? SessionStatus.INTERRUPTED : SessionStatus.COMPLETED);
        ChargingSession saved = sessionRepository.save(session);

        // Update vehicle current battery %
        Vehicle vehicle = session.getVehicle();
        if (!interrupted) {
            vehicle.setCurrentBatteryPct(session.getTargetBatteryPct());
        }

        // Complete linked booking if present
        if (session.getBooking() != null) {
            Booking booking = session.getBooking();
            booking.setStatus(BookingStatus.COMPLETED);
            bookingRepository.save(booking);
        }

        // Release charger and trigger priority queue reallocation
        Charger charger = chargerRepository.findByIdForUpdate(session.getCharger().getId()).orElse(session.getCharger());
        charger.setStatus(ChargerStatus.AVAILABLE);
        chargerRepository.save(charger);

        Long stationId = session.getStation().getId();
        queueService.allocateNextEligible(stationId, charger.getId());
        stationService.refreshStationAvailability(stationId);

        notificationService.sendNotification(
                session.getUser(),
                interrupted ? "Charging Session Interrupted" : "Charging Session Completed",
                String.format("Delivered %.2f kWh at %s. Total cost: ₹%.2f.",
                        energy.doubleValue(), session.getStation().getName(), totalCost.doubleValue()),
                "SESSION_COMPLETED"
        );
        broadcastService.broadcastStationUpdate(stationId, "SESSION_COMPLETED",
                "Charger " + charger.getChargerCode() + " released after session completion.");

        return mapper.toSessionResponse(saved);
    }

    @Transactional(readOnly = true)
    public SessionDtos.ChargingSessionResponse getSessionById(Long sessionId, Long userId, boolean isAdmin) {
        ChargingSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging session not found."));
        if (!isAdmin && !session.getUser().getId().equals(userId)) {
            throw new BadRequestException("You do not have access to this session.");
        }
        return mapper.toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public List<SessionDtos.ChargingSessionResponse> getMySessions(Long userId) {
        return sessionRepository.findByUserIdOrderByStartTimeDesc(userId)
                .stream()
                .map(mapper::toSessionResponse)
                .toList();
    }
}
