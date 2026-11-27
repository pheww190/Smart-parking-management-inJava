package com.smartparking.repository;

import com.smartparking.domain.Reservation;
import com.smartparking.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByLotIdAndStatusOrderByStartTimeAsc(Long lotId, ReservationStatus status);

    List<Reservation> findByStatusOrderByStartTimeAsc(ReservationStatus status);

    List<Reservation> findByVehicleIdAndStatus(Long vehicleId, ReservationStatus status);

    @Query("select r from Reservation r where r.lot.id = :lotId "
            + "and r.status in (com.smartparking.domain.ReservationStatus.ACTIVE, "
            + "com.smartparking.domain.ReservationStatus.CHECKED_IN) "
            + "and r.startTime < :to and r.endTime > :from")
    List<Reservation> findOverlapping(@Param("lotId") Long lotId,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);

    @Query("select r from Reservation r where r.status = com.smartparking.domain.ReservationStatus.ACTIVE "
            + "and r.startTime < :cutoff")
    List<Reservation> findExpiredBefore(@Param("cutoff") LocalDateTime cutoff);
}
