package com.chargequeue.service;

import com.chargequeue.dto.VehicleDtos;
import com.chargequeue.entity.User;
import com.chargequeue.entity.Vehicle;
import com.chargequeue.exception.BadRequestException;
import com.chargequeue.exception.ConflictException;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserService userService;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public List<VehicleDtos.VehicleResponse> getUserVehicles(Long userId) {
        return vehicleRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(mapper::toVehicleResponse)
                .toList();
    }

    public Vehicle getOwnedVehicle(Long vehicleId, Long userId) {
        return vehicleRepository.findByIdAndUserId(vehicleId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found or does not belong to your account."));
    }

    @Transactional
    public VehicleDtos.VehicleResponse addVehicle(Long userId, VehicleDtos.VehicleRequest req) {
        validateBatteryRange(req.getCurrentBatteryPct(), req.getDesiredBatteryPct());
        String regNo = req.getRegistrationNumber().trim().toUpperCase();
        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(regNo)) {
            throw new ConflictException("A vehicle with registration number " + regNo + " is already registered.");
        }

        User owner = userService.getUserById(userId);
        Vehicle vehicle = Vehicle.builder()
                .user(owner)
                .registrationNumber(regNo)
                .manufacturer(req.getManufacturer().trim())
                .model(req.getModel().trim())
                .vehicleCategory(req.getVehicleCategory())
                .batteryCapacityKwh(req.getBatteryCapacityKwh())
                .currentBatteryPct(req.getCurrentBatteryPct())
                .desiredBatteryPct(req.getDesiredBatteryPct())
                .supportedConnectorType(req.getSupportedConnectorType())
                .maxAcPowerKw(req.getMaxAcPowerKw())
                .maxDcPowerKw(req.getMaxDcPowerKw())
                .efficiencyKwhPer100Km(req.getEfficiencyKwhPer100Km() != null ? req.getEfficiencyKwhPer100Km() : new BigDecimal("15.00"))
                .build();

        return mapper.toVehicleResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public VehicleDtos.VehicleResponse updateVehicle(Long userId, Long vehicleId, VehicleDtos.VehicleRequest req) {
        validateBatteryRange(req.getCurrentBatteryPct(), req.getDesiredBatteryPct());
        Vehicle vehicle = getOwnedVehicle(vehicleId, userId);

        String regNo = req.getRegistrationNumber().trim().toUpperCase();
        if (!vehicle.getRegistrationNumber().equalsIgnoreCase(regNo)
                && vehicleRepository.existsByRegistrationNumberIgnoreCase(regNo)) {
            throw new ConflictException("A vehicle with registration number " + regNo + " is already registered.");
        }

        vehicle.setRegistrationNumber(regNo);
        vehicle.setManufacturer(req.getManufacturer().trim());
        vehicle.setModel(req.getModel().trim());
        vehicle.setVehicleCategory(req.getVehicleCategory());
        vehicle.setBatteryCapacityKwh(req.getBatteryCapacityKwh());
        vehicle.setCurrentBatteryPct(req.getCurrentBatteryPct());
        vehicle.setDesiredBatteryPct(req.getDesiredBatteryPct());
        vehicle.setSupportedConnectorType(req.getSupportedConnectorType());
        vehicle.setMaxAcPowerKw(req.getMaxAcPowerKw());
        vehicle.setMaxDcPowerKw(req.getMaxDcPowerKw());
        if (req.getEfficiencyKwhPer100Km() != null) {
            vehicle.setEfficiencyKwhPer100Km(req.getEfficiencyKwhPer100Km());
        }

        return mapper.toVehicleResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public VehicleDtos.VehicleResponse updateBattery(Long userId, Long vehicleId, VehicleDtos.BatteryUpdateRequest req) {
        validateBatteryRange(req.getCurrentBatteryPct(), req.getDesiredBatteryPct());
        Vehicle vehicle = getOwnedVehicle(vehicleId, userId);
        vehicle.setCurrentBatteryPct(req.getCurrentBatteryPct());
        vehicle.setDesiredBatteryPct(req.getDesiredBatteryPct());
        return mapper.toVehicleResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public void deleteVehicle(Long userId, Long vehicleId) {
        Vehicle vehicle = getOwnedVehicle(vehicleId, userId);
        vehicleRepository.delete(vehicle);
    }

    private void validateBatteryRange(BigDecimal currentPct, BigDecimal desiredPct) {
        if (desiredPct.compareTo(currentPct) < 0) {
            throw new BadRequestException("Desired battery percentage cannot be lower than current battery percentage.");
        }
    }
}
