package com.smartparking.service;

import com.smartparking.domain.ParkingLot;
import com.smartparking.domain.ParkingSpace;
import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.VehicleType;
import com.smartparking.exception.ConflictException;
import com.smartparking.exception.ResourceNotFoundException;
import com.smartparking.repository.ParkingLotRepository;
import com.smartparking.repository.ParkingSpaceRepository;
import com.smartparking.web.dto.AvailabilityResponse;
import com.smartparking.web.dto.LotRequest;
import com.smartparking.web.dto.LotResponse;
import com.smartparking.web.dto.TypeAvailability;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ParkingLotService {

    private final ParkingLotRepository lots;
    private final ParkingSpaceRepository spaces;

    public ParkingLotService(ParkingLotRepository lots, ParkingSpaceRepository spaces) {
        this.lots = lots;
        this.spaces = spaces;
    }

    @Transactional
    public LotResponse create(LotRequest req) {
        if (lots.existsByNameIgnoreCase(req.name())) {
            throw new ConflictException("A parking lot named '" + req.name() + "' already exists");
        }
        ParkingLot lot = new ParkingLot();
        lot.setName(req.name().trim());
        lot.setAddress(req.address());
        lot.setCity(req.city());
        if (req.carHourlyRate() != null) {
            lot.setCarHourlyRate(req.carHourlyRate());
        }
        if (req.bikeHourlyRate() != null) {
            lot.setBikeHourlyRate(req.bikeHourlyRate());
        }
        if (req.evHourlyRate() != null) {
            lot.setEvHourlyRate(req.evHourlyRate());
        }
        if (req.opensAt() != null) {
            lot.setOpensAt(req.opensAt());
        }
        if (req.closesAt() != null) {
            lot.setClosesAt(req.closesAt());
        }
        if (req.graceMinutes() != null) {
            lot.setGraceMinutes(req.graceMinutes());
        }
        ParkingLot saved = lots.save(lot);
        return toResponse(saved);
    }

    public List<LotResponse> findAll() {
        return lots.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    public ParkingLot require(Long id) {
        return lots.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Parking lot", id));
    }

    public LotResponse findById(Long id) {
        return toResponse(require(id));
    }

    public AvailabilityResponse availability(Long lotId) {
        ParkingLot lot = require(lotId);
        long total = spaces.countByLotId(lotId);
        long available = spaces.countByLotIdAndStatus(lotId, SpaceStatus.AVAILABLE);
        long occupied = spaces.countByLotIdAndStatus(lotId, SpaceStatus.OCCUPIED);
        long reserved = spaces.countByLotIdAndStatus(lotId, SpaceStatus.RESERVED);
        long outOfService = spaces.countByLotIdAndStatus(lotId, SpaceStatus.OUT_OF_SERVICE);
        double occupancy = total == 0 ? 0.0 : round(occupied * 100.0 / total);

        List<TypeAvailability> byType = new ArrayList<>();
        for (VehicleType type : VehicleType.values()) {
            long typeTotal = spaces.findByLotIdAndTypeOrderByCodeAsc(lotId, type).size();
            if (typeTotal == 0) {
                continue;
            }
            byType.add(new TypeAvailability(type, typeTotal,
                    spaces.countByLotIdAndTypeAndStatus(lotId, type, SpaceStatus.AVAILABLE),
                    spaces.countByLotIdAndTypeAndStatus(lotId, type, SpaceStatus.OCCUPIED),
                    spaces.countByLotIdAndTypeAndStatus(lotId, type, SpaceStatus.RESERVED),
                    spaces.countByLotIdAndTypeAndStatus(lotId, type, SpaceStatus.OUT_OF_SERVICE)));
        }

        return new AvailabilityResponse(lot.getId(), lot.getName(), total, available, occupied,
                reserved, outOfService, occupancy, byType);
    }

    public LotResponse toResponse(ParkingLot lot) {
        long total = spaces.countByLotId(lot.getId());
        long available = spaces.countByLotIdAndStatus(lot.getId(), SpaceStatus.AVAILABLE);
        return new LotResponse(lot.getId(), lot.getName(), lot.getAddress(), lot.getCity(),
                lot.getCarHourlyRate(), lot.getBikeHourlyRate(), lot.getEvHourlyRate(),
                lot.getOpensAt(), lot.getClosesAt(), lot.getGraceMinutes(), total, available);
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
