package com.chargequeue.repository;

import com.chargequeue.entity.StationAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StationAvailabilityRepository extends JpaRepository<StationAvailability, Long> {
    Optional<StationAvailability> findByStationId(Long stationId);
}
