package com.chargequeue.mapper;

import com.chargequeue.dto.*;
import com.chargequeue.entity.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EntityMapper {

    public AuthDtos.UserProfileResponse toUserProfile(User user) {
        return AuthDtos.UserProfileResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .mobileNumber(user.getMobileNumber())
                .role(user.getRole().getName().name())
                .enabled(user.getEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public VehicleDtos.VehicleResponse toVehicleResponse(Vehicle v) {
        return VehicleDtos.VehicleResponse.builder()
                .id(v.getId())
                .userId(v.getUser().getId())
                .registrationNumber(v.getRegistrationNumber())
                .manufacturer(v.getManufacturer())
                .model(v.getModel())
                .vehicleCategory(v.getVehicleCategory())
                .batteryCapacityKwh(v.getBatteryCapacityKwh())
                .currentBatteryPct(v.getCurrentBatteryPct())
                .desiredBatteryPct(v.getDesiredBatteryPct())
                .supportedConnectorType(v.getSupportedConnectorType())
                .maxAcPowerKw(v.getMaxAcPowerKw())
                .maxDcPowerKw(v.getMaxDcPowerKw())
                .efficiencyKwhPer100Km(v.getEfficiencyKwhPer100Km())
                .updatedAt(v.getUpdatedAt())
                .build();
    }

    public StationDtos.ChargerResponse toChargerResponse(Charger c) {
        return StationDtos.ChargerResponse.builder()
                .id(c.getId())
                .stationId(c.getStation().getId())
                .chargerCode(c.getChargerCode())
                .connectorType(c.getConnectorType())
                .chargerType(c.getChargerType())
                .powerRatingKw(c.getPowerRatingKw())
                .status(c.getStatus())
                .pricePerKwh(c.getPricePerKwh())
                .build();
    }

    public StationDtos.StationResponse toStationResponse(ChargingStation s, List<Charger> chargers, StationAvailability avail) {
        int total = avail != null ? avail.getTotalChargers() : chargers.size();
        int available = avail != null ? avail.getAvailableChargers()
                : (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.AVAILABLE).count();
        int occupied = avail != null ? avail.getOccupiedChargers()
                : (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.OCCUPIED).count();
        int reserved = avail != null ? avail.getReservedChargers()
                : (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.RESERVED).count();
        int oos = avail != null ? avail.getOutOfServiceChargers()
                : (int) chargers.stream().filter(c -> c.getStatus() == ChargerStatus.OUT_OF_SERVICE).count();
        int queueCount = avail != null ? avail.getActiveQueueCount() : 0;
        int waitMins = avail != null ? avail.getEstimatedWaitMinutes() : 0;

        double maxPower = chargers.stream()
                .mapToDouble(c -> c.getPowerRatingKw().doubleValue())
                .max()
                .orElse(0.0);

        return StationDtos.StationResponse.builder()
                .id(s.getId())
                .name(s.getName())
                .operatorName(s.getOperatorName())
                .address(s.getAddress())
                .city(s.getCity())
                .district(s.getDistrict())
                .state(s.getState())
                .postalCode(s.getPostalCode())
                .latitude(s.getLatitude())
                .longitude(s.getLongitude())
                .contactInfo(s.getContactInfo())
                .operatingHours(s.getOperatingHours())
                .status(s.getStatus())
                .facilities(s.getFacilities())
                .basePricePerKwh(s.getBasePricePerKwh())
                .isSampleData(s.getIsSampleData())
                .totalChargers(total)
                .availableChargers(available)
                .occupiedChargers(occupied)
                .reservedChargers(reserved)
                .outOfServiceChargers(oos)
                .activeQueueCount(queueCount)
                .estimatedWaitMinutes(waitMins)
                .maxPowerKw(maxPower)
                .chargers(chargers.stream().map(this::toChargerResponse).toList())
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    public BookingDtos.BookingResponse toBookingResponse(Booking b) {
        return BookingDtos.BookingResponse.builder()
                .id(b.getId())
                .bookingReference(b.getBookingReference())
                .userId(b.getUser().getId())
                .userName(b.getUser().getFullName())
                .vehicleId(b.getVehicle().getId())
                .vehicleLabel(b.getVehicle().getManufacturer() + " " + b.getVehicle().getModel() + " (" + b.getVehicle().getRegistrationNumber() + ")")
                .stationId(b.getStation().getId())
                .stationName(b.getStation().getName())
                .stationCity(b.getStation().getCity())
                .chargerId(b.getCharger().getId())
                .chargerCode(b.getCharger().getChargerCode())
                .connectorType(b.getCharger().getConnectorType().name())
                .chargerPowerKw(b.getCharger().getPowerRatingKw())
                .startTime(b.getStartTime())
                .endTime(b.getEndTime())
                .estimatedDurationMinutes(b.getEstimatedDurationMinutes())
                .estimatedEnergyKwh(b.getEstimatedEnergyKwh())
                .estimatedCost(b.getEstimatedCost())
                .status(b.getStatus())
                .createdAt(b.getCreatedAt())
                .build();
    }

    public QueueDtos.QueueEntryResponse toQueueEntryResponse(QueueEntry q) {
        return QueueDtos.QueueEntryResponse.builder()
                .id(q.getId())
                .userId(q.getUser().getId())
                .userName(q.getUser().getFullName())
                .vehicleId(q.getVehicle().getId())
                .vehicleLabel(q.getVehicle().getManufacturer() + " " + q.getVehicle().getModel() + " (" + q.getVehicle().getRegistrationNumber() + ")")
                .stationId(q.getStation().getId())
                .stationName(q.getStation().getName())
                .preferredConnectorType(q.getPreferredConnectorType())
                .batteryUrgencyPct(q.getBatteryUrgencyPct())
                .desiredBatteryPct(q.getDesiredBatteryPct())
                .requiredEnergyKwh(q.getRequiredEnergyKwh())
                .priorityScore(q.getPriorityScore())
                .queuePosition(q.getQueuePosition())
                .estimatedWaitMinutes(q.getEstimatedWaitMinutes())
                .status(q.getStatus())
                .allocatedChargerId(q.getAllocatedCharger() != null ? q.getAllocatedCharger().getId() : null)
                .allocatedChargerCode(q.getAllocatedCharger() != null ? q.getAllocatedCharger().getChargerCode() : null)
                .joinedAt(q.getJoinedAt())
                .allocatedAt(q.getAllocatedAt())
                .build();
    }

    public SessionDtos.ChargingSessionResponse toSessionResponse(ChargingSession cs) {
        return SessionDtos.ChargingSessionResponse.builder()
                .id(cs.getId())
                .bookingId(cs.getBooking() != null ? cs.getBooking().getId() : null)
                .queueEntryId(cs.getQueueEntry() != null ? cs.getQueueEntry().getId() : null)
                .userId(cs.getUser().getId())
                .userName(cs.getUser().getFullName())
                .vehicleId(cs.getVehicle().getId())
                .vehicleLabel(cs.getVehicle().getManufacturer() + " " + cs.getVehicle().getModel())
                .stationId(cs.getStation().getId())
                .stationName(cs.getStation().getName())
                .chargerId(cs.getCharger().getId())
                .chargerCode(cs.getCharger().getChargerCode())
                .startTime(cs.getStartTime())
                .estimatedEndTime(cs.getEstimatedEndTime())
                .actualEndTime(cs.getActualEndTime())
                .initialBatteryPct(cs.getInitialBatteryPct())
                .targetBatteryPct(cs.getTargetBatteryPct())
                .energyDeliveredKwh(cs.getEnergyDeliveredKwh())
                .totalCost(cs.getTotalCost())
                .status(cs.getStatus())
                .build();
    }
}
