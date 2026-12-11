package com.chargequeue.repository;

import com.chargequeue.entity.Charger;
import com.chargequeue.entity.ChargerStatus;
import com.chargequeue.entity.ConnectorType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChargerRepository extends JpaRepository<Charger, Long> {
    List<Charger> findByStationIdOrderByChargerCodeAsc(Long stationId);
    List<Charger> findByStationIdAndStatus(Long stationId, ChargerStatus status);
    List<Charger> findByStationIdAndConnectorTypeAndStatus(Long stationId, ConnectorType connectorType, ChargerStatus status);
    long countByStatus(ChargerStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Charger c WHERE c.id = :id")
    Optional<Charger> findByIdForUpdate(@Param("id") Long id);
}
