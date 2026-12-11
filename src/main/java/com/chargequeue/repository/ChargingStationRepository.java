package com.chargequeue.repository;

import com.chargequeue.entity.ChargingStation;
import com.chargequeue.entity.StationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChargingStationRepository extends JpaRepository<ChargingStation, Long> {
    List<ChargingStation> findByCityIgnoreCase(String city);
    List<ChargingStation> findByStatus(StationStatus status);

    @Query("SELECT s FROM ChargingStation s WHERE " +
           "LOWER(s.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(s.city) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(s.district) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(s.address) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<ChargingStation> searchStations(@Param("q") String query);
}
