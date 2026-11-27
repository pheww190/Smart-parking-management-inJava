package com.smartparking.repository;

import com.smartparking.domain.ParkingLot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParkingLotRepository extends JpaRepository<ParkingLot, Long> {

    List<ParkingLot> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
