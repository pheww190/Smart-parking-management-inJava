package com.smartparking.repository;

import com.smartparking.domain.ParkingSpace;
import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.VehicleType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ParkingSpaceRepository extends JpaRepository<ParkingSpace, Long> {

    List<ParkingSpace> findByLotIdOrderByCodeAsc(Long lotId);

    List<ParkingSpace> findByLotIdAndStatusOrderByCodeAsc(Long lotId, SpaceStatus status);

    List<ParkingSpace> findByLotIdAndTypeOrderByCodeAsc(Long lotId, VehicleType type);

    long countByLotId(Long lotId);

    long countByLotIdAndStatus(Long lotId, SpaceStatus status);

    long countByLotIdAndTypeAndStatus(Long lotId, VehicleType type, SpaceStatus status);

    boolean existsByLotIdAndCodeIgnoreCase(Long lotId, String code);

    /**
     * Picks the next free bay of the requested type and locks the row, so two
     * simultaneous check-ins can never be handed the same space.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ParkingSpace s where s.lot.id = :lotId and s.type = :type "
            + "and s.status = com.smartparking.domain.SpaceStatus.AVAILABLE "
            + "order by s.floor asc, s.code asc")
    List<ParkingSpace> lockAvailableSpaces(@Param("lotId") Long lotId, @Param("type") VehicleType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ParkingSpace s where s.id = :id")
    Optional<ParkingSpace> findByIdForUpdate(@Param("id") Long id);
}
