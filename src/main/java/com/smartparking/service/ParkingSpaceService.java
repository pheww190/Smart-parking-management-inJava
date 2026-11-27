package com.smartparking.service;

import com.smartparking.domain.ParkingLot;
import com.smartparking.domain.ParkingSpace;
import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.VehicleType;
import com.smartparking.exception.BusinessRuleException;
import com.smartparking.exception.ConflictException;
import com.smartparking.exception.ResourceNotFoundException;
import com.smartparking.repository.ParkingSpaceRepository;
import com.smartparking.web.dto.BulkSpaceRequest;
import com.smartparking.web.dto.SpaceRequest;
import com.smartparking.web.dto.SpaceResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ParkingSpaceService {

    private final ParkingSpaceRepository spaces;
    private final ParkingLotService lotService;

    public ParkingSpaceService(ParkingSpaceRepository spaces, ParkingLotService lotService) {
        this.spaces = spaces;
        this.lotService = lotService;
    }

    @Transactional
    public SpaceResponse add(Long lotId, SpaceRequest req) {
        ParkingLot lot = lotService.require(lotId);
        String code = req.code().trim().toUpperCase();
        if (spaces.existsByLotIdAndCodeIgnoreCase(lotId, code)) {
            throw new ConflictException("Space '" + code + "' already exists in this lot");
        }
        ParkingSpace space = new ParkingSpace();
        space.setLot(lot);
        space.setCode(code);
        space.setFloor(req.floor() == null ? 0 : req.floor());
        space.setType(req.type());
        space.setStatus(SpaceStatus.AVAILABLE);
        return toResponse(spaces.save(space));
    }

    @Transactional
    public List<SpaceResponse> addBulk(Long lotId, BulkSpaceRequest req) {
        ParkingLot lot = lotService.require(lotId);
        String prefix = (req.codePrefix() == null || req.codePrefix().isBlank())
                ? defaultPrefix(req.type())
                : req.codePrefix().trim().toUpperCase();
        int floor = req.floor() == null ? 0 : req.floor();

        List<ParkingSpace> created = new ArrayList<>();
        int index = 1;
        int guard = 0;
        while (created.size() < req.count() && guard < req.count() * 20) {
            guard++;
            String code = prefix + String.format("%02d", index++);
            if (spaces.existsByLotIdAndCodeIgnoreCase(lotId, code)) {
                continue;
            }
            ParkingSpace space = new ParkingSpace();
            space.setLot(lot);
            space.setCode(code);
            space.setFloor(floor);
            space.setType(req.type());
            space.setStatus(SpaceStatus.AVAILABLE);
            created.add(space);
        }
        if (created.size() < req.count()) {
            throw new ConflictException("Could not generate " + req.count() + " unique space codes with prefix '"
                    + prefix + "'");
        }
        return spaces.saveAll(created).stream().map(ParkingSpaceService::toResponse).toList();
    }

    /** Car bays are A-nn, bike bays B-nn, EV bays E-nn unless a prefix is given. */
    private static String defaultPrefix(VehicleType type) {
        return switch (type) {
            case CAR -> "A-";
            case BIKE -> "B-";
            case EV -> "E-";
        };
    }

    public List<SpaceResponse> list(Long lotId, SpaceStatus status, VehicleType type) {
        lotService.require(lotId);
        List<ParkingSpace> found = (status != null)
                ? spaces.findByLotIdAndStatusOrderByCodeAsc(lotId, status)
                : spaces.findByLotIdOrderByCodeAsc(lotId);
        return found.stream()
                .filter(s -> type == null || s.getType() == type)
                .map(ParkingSpaceService::toResponse)
                .toList();
    }

    @Transactional
    public SpaceResponse updateStatus(Long spaceId, SpaceStatus newStatus) {
        ParkingSpace space = spaces.findByIdForUpdate(spaceId)
                .orElseThrow(() -> ResourceNotFoundException.of("Parking space", spaceId));
        if (space.getStatus() == SpaceStatus.OCCUPIED) {
            throw new BusinessRuleException("Space " + space.getCode()
                    + " is occupied; close the parking session before changing its status");
        }
        if (newStatus == SpaceStatus.OCCUPIED) {
            throw new BusinessRuleException("A space becomes OCCUPIED only through a check-in");
        }
        if (space.getStatus() == newStatus) {
            return toResponse(space);
        }
        space.setStatus(newStatus);
        return toResponse(space);
    }

    public static SpaceResponse toResponse(ParkingSpace s) {
        return new SpaceResponse(s.getId(), s.getCode(), s.getFloor(), s.getType(), s.getStatus(),
                s.getLot().getId());
    }
}
