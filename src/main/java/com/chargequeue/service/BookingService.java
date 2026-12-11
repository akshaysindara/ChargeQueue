package com.chargequeue.service;

import com.chargequeue.algorithm.ChargingTimeCalculator;
import com.chargequeue.dto.BookingDtos;
import com.chargequeue.dto.RecommendationDtos;
import com.chargequeue.entity.*;
import com.chargequeue.exception.BadRequestException;
import com.chargequeue.exception.ConflictException;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.BookingRepository;
import com.chargequeue.repository.ChargerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ChargerRepository chargerRepository;
    private final VehicleService vehicleService;
    private final UserService userService;
    private final StationService stationService;
    private final ChargingTimeCalculator chargingTimeCalculator;
    private final NotificationService notificationService;
    private final WebSocketBroadcastService broadcastService;
    private final EntityMapper mapper;

    /**
     * Concurrency-safe slot booking using PESSIMISTIC_WRITE lock on the charger row
     * inside a database transaction to prevent double-booking under simultaneous requests.
     */
    @Transactional
    public BookingDtos.BookingResponse createBooking(Long userId, BookingDtos.CreateBookingRequest req) {
        User user = userService.getUserById(userId);
        Vehicle vehicle = vehicleService.getOwnedVehicle(req.getVehicleId(), userId);
        ChargingStation station = stationService.findEntityById(req.getStationId());

        if (station.getStatus() != StationStatus.OPEN) {
            throw new BadRequestException("Cannot book slot: station is currently " + station.getStatus());
        }

        // Acquire pessimistic write lock on the charger row
        Charger charger = chargerRepository.findByIdForUpdate(req.getChargerId())
                .orElseThrow(() -> new ResourceNotFoundException("Charger not found."));

        if (!charger.getStation().getId().equals(station.getId())) {
            throw new BadRequestException("Selected charger does not belong to the selected station.");
        }
        if (charger.getStatus() == ChargerStatus.OUT_OF_SERVICE) {
            throw new BadRequestException("Selected charger is currently out of service.");
        }
        if (charger.getConnectorType() != vehicle.getSupportedConnectorType()) {
            throw new BadRequestException("Vehicle connector (" + vehicle.getSupportedConnectorType()
                    + ") is incompatible with charger connector (" + charger.getConnectorType() + ").");
        }

        LocalDateTime startTime = req.getStartTime();
        if (startTime.isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new BadRequestException("Booking start time cannot be in the past.");
        }

        BigDecimal currentPct = req.getCurrentBatteryPct() != null ? req.getCurrentBatteryPct() : vehicle.getCurrentBatteryPct();
        BigDecimal targetPct = req.getTargetBatteryPct() != null ? req.getTargetBatteryPct() : vehicle.getDesiredBatteryPct();
        if (targetPct.compareTo(currentPct) <= 0) {
            throw new BadRequestException("Target battery percentage must be greater than current battery percentage.");
        }

        double effectiveMaxPower = charger.getChargerType() == ChargerType.DC && vehicle.getMaxDcPowerKw().doubleValue() > 0
                ? Math.min(charger.getPowerRatingKw().doubleValue(), vehicle.getMaxDcPowerKw().doubleValue())
                : (vehicle.getMaxAcPowerKw().doubleValue() > 0
                ? Math.min(charger.getPowerRatingKw().doubleValue(), vehicle.getMaxAcPowerKw().doubleValue())
                : charger.getPowerRatingKw().doubleValue());

        RecommendationDtos.ChargingTimeResponse est = chargingTimeCalculator.calculate(
                vehicle.getBatteryCapacityKwh().doubleValue(),
                currentPct.doubleValue(),
                targetPct.doubleValue(),
                Math.max(3.3, effectiveMaxPower),
                null
        );

        int durationMinutes = Math.max(15, est.getEstimatedMinutes());
        LocalDateTime endTime = startTime.plusMinutes(durationMinutes);

        // Check overlapping active bookings under lock
        List<Booking> conflicts = bookingRepository.findOverlappingBookings(charger.getId(), startTime, endTime);
        if (!conflicts.isEmpty()) {
            throw new ConflictException("This charger is already reserved during the requested time window. Please choose another slot or join the waiting queue.");
        }

        // If booking is for immediate arrival (within next 20 mins), also verify charger isn't currently occupied
        if (startTime.isBefore(LocalDateTime.now().plusMinutes(20)) && charger.getStatus() == ChargerStatus.OCCUPIED) {
            throw new ConflictException("This charger is currently occupied. Please book a later slot or join the waiting queue.");
        }

        BigDecimal estEnergy = BigDecimal.valueOf(est.getEnergyRequiredKwh()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal estCost = estEnergy.multiply(charger.getPricePerKwh()).setScale(2, RoundingMode.HALF_UP);

        Booking booking = Booking.builder()
                .bookingReference("CQ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .user(user)
                .vehicle(vehicle)
                .station(station)
                .charger(charger)
                .startTime(startTime)
                .endTime(endTime)
                .estimatedDurationMinutes(durationMinutes)
                .estimatedEnergyKwh(estEnergy)
                .estimatedCost(estCost)
                .status(BookingStatus.CONFIRMED)
                .build();

        Booking saved = bookingRepository.save(booking);

        // Reserve port immediately if booking starts within 30 minutes
        if (startTime.isBefore(LocalDateTime.now().plusMinutes(30)) && charger.getStatus() == ChargerStatus.AVAILABLE) {
            charger.setStatus(ChargerStatus.RESERVED);
            chargerRepository.save(charger);
        }

        stationService.refreshStationAvailability(station.getId());
        notificationService.sendNotification(
                user,
                "Booking Confirmed: " + saved.getBookingReference(),
                String.format("Slot reserved at %s (Charger %s) for %s.",
                        station.getName(), charger.getChargerCode(), startTime.toString().replace("T", " ")),
                "BOOKING_CONFIRMED"
        );
        broadcastService.broadcastStationUpdate(station.getId(), "BOOKING_CREATED",
                "Charger " + charger.getChargerCode() + " reserved.");

        return mapper.toBookingResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.BookingResponse> getMyBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByStartTimeDesc(userId)
                .stream()
                .map(mapper::toBookingResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingDtos.BookingResponse getBookingById(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new BadRequestException("You do not have access to this booking.");
        }
        return mapper.toBookingResponse(booking);
    }

    @Transactional
    public BookingDtos.BookingResponse cancelBooking(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new BadRequestException("You can only cancel your own bookings.");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BadRequestException("Booking cannot be cancelled because it is already " + booking.getStatus());
        }

        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);

        Charger charger = chargerRepository.findByIdForUpdate(booking.getCharger().getId()).orElse(null);
        if (charger != null && charger.getStatus() == ChargerStatus.RESERVED) {
            charger.setStatus(ChargerStatus.AVAILABLE);
            chargerRepository.save(charger);
        }

        stationService.refreshStationAvailability(booking.getStation().getId());
        notificationService.sendNotification(
                booking.getUser(),
                "Booking Cancelled",
                "Booking " + booking.getBookingReference() + " has been cancelled and the port released.",
                "BOOKING_CANCELLED"
        );
        broadcastService.broadcastStationUpdate(booking.getStation().getId(), "BOOKING_CANCELLED",
                "Booking " + booking.getBookingReference() + " cancelled.");

        return mapper.toBookingResponse(saved);
    }
}
