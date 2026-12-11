package com.chargequeue.service;

import com.chargequeue.dto.*;
import com.chargequeue.entity.*;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final ChargingStationRepository stationRepository;
    private final ChargerRepository chargerRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final ChargingSessionRepository sessionRepository;
    private final StationService stationService;
    private final EntityMapper mapper;

    public AdminDtos.AdminDashboardResponse getDashboardMetrics() {
        long totalStations = stationRepository.count();
        long openStations = stationRepository.findByStatus(StationStatus.OPEN).size();

        long totalChargers = chargerRepository.count();
        long availableChargers = chargerRepository.countByStatus(ChargerStatus.AVAILABLE);
        long occupiedChargers = chargerRepository.countByStatus(ChargerStatus.OCCUPIED);
        long reservedChargers = chargerRepository.countByStatus(ChargerStatus.RESERVED);
        long outOfServiceChargers = chargerRepository.countByStatus(ChargerStatus.OUT_OF_SERVICE);

        long totalUsers = userRepository.count();
        long totalDrivers = userRepository.countByRoleName(RoleName.ROLE_DRIVER);
        long totalVehicles = vehicleRepository.count();

        long activeBookings = bookingRepository.countByStatusIn(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED));
        long waitingQueueCount = queueEntryRepository.countByStatusIn(List.of(QueueStatus.WAITING, QueueStatus.ALLOCATED));
        long activeSessions = sessionRepository.countByStatus(SessionStatus.IN_PROGRESS);
        long completedSessions = sessionRepository.countByStatus(SessionStatus.COMPLETED);

        Map<String, Long> chargersByStatus = new LinkedHashMap<>();
        chargersByStatus.put("AVAILABLE", availableChargers);
        chargersByStatus.put("OCCUPIED", occupiedChargers);
        chargersByStatus.put("RESERVED", reservedChargers);
        chargersByStatus.put("OUT_OF_SERVICE", outOfServiceChargers);

        Map<String, Long> bookingsByStatus = new LinkedHashMap<>();
        for (BookingStatus bs : BookingStatus.values()) {
            bookingsByStatus.put(bs.name(), bookingRepository.countByStatusIn(List.of(bs)));
        }

        List<AdminDtos.StationUtilizationItem> utilization = stationRepository.findAll().stream()
                .map(s -> {
                    StationDtos.StationResponse st = stationService.enrichStation(s);
                    int activePorts = st.getOccupiedChargers() + st.getReservedChargers();
                    int operational = Math.max(1, st.getTotalChargers() - st.getOutOfServiceChargers());
                    double utilPct = Math.round((activePorts * 100.0 / operational) * 10.0) / 10.0;
                    return AdminDtos.StationUtilizationItem.builder()
                            .stationId(st.getId())
                            .stationName(st.getName())
                            .city(st.getCity())
                            .totalChargers(st.getTotalChargers())
                            .availableChargers(st.getAvailableChargers())
                            .occupiedChargers(st.getOccupiedChargers())
                            .reservedChargers(st.getReservedChargers())
                            .queueCount(st.getActiveQueueCount())
                            .utilizationPct(utilPct)
                            .build();
                })
                .toList();

        return AdminDtos.AdminDashboardResponse.builder()
                .totalStations(totalStations)
                .openStations(openStations)
                .totalChargers(totalChargers)
                .availableChargers(availableChargers)
                .occupiedChargers(occupiedChargers)
                .reservedChargers(reservedChargers)
                .outOfServiceChargers(outOfServiceChargers)
                .totalUsers(totalUsers)
                .totalDrivers(totalDrivers)
                .totalVehicles(totalVehicles)
                .activeBookings(activeBookings)
                .waitingQueueCount(waitingQueueCount)
                .activeSessions(activeSessions)
                .completedSessions(completedSessions)
                .bookingsByStatus(bookingsByStatus)
                .chargersByStatus(chargersByStatus)
                .stationUtilization(utilization)
                .build();
    }

    public List<AuthDtos.UserProfileResponse> getAllUsers() {
        return userRepository.findAll().stream().map(mapper::toUserProfile).toList();
    }

    public List<VehicleDtos.VehicleResponse> getAllVehicles() {
        return vehicleRepository.findAll().stream().map(mapper::toVehicleResponse).toList();
    }

    public List<BookingDtos.BookingResponse> getAllBookings() {
        return bookingRepository.findAllByOrderByCreatedAtDesc().stream().map(mapper::toBookingResponse).toList();
    }

    public List<SessionDtos.ChargingSessionResponse> getAllSessions() {
        return sessionRepository.findAllByOrderByStartTimeDesc().stream().map(mapper::toSessionResponse).toList();
    }

    public List<QueueDtos.QueueEntryResponse> getAllActiveQueues() {
        return queueEntryRepository.findByStatus(QueueStatus.WAITING).stream()
                .map(mapper::toQueueEntryResponse)
                .toList();
    }
}
