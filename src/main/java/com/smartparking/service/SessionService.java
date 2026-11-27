package com.smartparking.service;

import com.smartparking.domain.ParkingLot;
import com.smartparking.domain.ParkingSession;
import com.smartparking.domain.ParkingSpace;
import com.smartparking.domain.SessionStatus;
import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.Vehicle;
import com.smartparking.domain.VehicleType;
import com.smartparking.exception.BusinessRuleException;
import com.smartparking.exception.ConflictException;
import com.smartparking.exception.ResourceNotFoundException;
import com.smartparking.repository.ParkingSessionRepository;
import com.smartparking.repository.ParkingSpaceRepository;
import com.smartparking.repository.VehicleRepository;
import com.smartparking.web.dto.CheckInRequest;
import com.smartparking.web.dto.SessionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SessionService {

    private final ParkingSessionRepository sessions;
    private final ParkingSpaceRepository spaces;
    private final VehicleRepository vehicles;
    private final ParkingLotService lotService;
    private final BillingService billing;

    public SessionService(ParkingSessionRepository sessions, ParkingSpaceRepository spaces,
                          VehicleRepository vehicles, ParkingLotService lotService, BillingService billing) {
        this.sessions = sessions;
        this.spaces = spaces;
        this.vehicles = vehicles;
        this.lotService = lotService;
        this.billing = billing;
    }

    @Transactional
    public SessionResponse checkIn(CheckInRequest req) {
        ParkingLot lot = lotService.require(req.lotId());
        String plate = normalisePlate(req.licensePlate());
        Vehicle vehicle = findOrCreateVehicle(plate, req);

        sessions.findFirstByVehicleIdAndStatus(vehicle.getId(), SessionStatus.ACTIVE).ifPresent(s -> {
            throw new ConflictException("Vehicle " + plate + " is already parked in space "
                    + s.getSpace().getCode() + " since " + s.getEntryTime());
        });

        ParkingSpace space = allocate(lot.getId(), vehicle.getType());

        ParkingSession session = new ParkingSession();
        session.setLot(lot);
        session.setSpace(space);
        session.setVehicle(vehicle);
        session.setEntryTime(req.entryTime() != null ? req.entryTime() : LocalDateTime.now());
        session.setStatus(SessionStatus.ACTIVE);

        space.setStatus(SpaceStatus.OCCUPIED);
        ParkingSession saved = sessions.save(session);
        return toResponse(saved);
    }

    @Transactional
    public SessionResponse checkOut(Long sessionId, LocalDateTime exitTime) {
        ParkingSession session = sessions.findById(sessionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Parking session", sessionId));
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new ConflictException("Session " + sessionId + " is already closed");
        }

        LocalDateTime exit = exitTime != null ? exitTime : LocalDateTime.now();
        ParkingLot lot = session.getLot();
        BillingService.FeeQuote quote = billing.quote(
                lot.hourlyRateFor(session.getVehicle().getType()),
                session.getEntryTime(), exit, lot.getGraceMinutes());

        session.setExitTime(exit);
        session.setBilledMinutes(quote.billedMinutes());
        session.setFee(quote.fee());
        session.setStatus(SessionStatus.COMPLETED);

        ParkingSpace space = session.getSpace();
        if (space.getStatus() == SpaceStatus.OCCUPIED) {
            space.setStatus(SpaceStatus.AVAILABLE);
        }
        return toResponse(session);
    }

    public SessionResponse findById(Long id) {
        return toResponse(sessions.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Parking session", id)));
    }

    public List<SessionResponse> active(Long lotId) {
        List<ParkingSession> found = (lotId != null)
                ? sessions.findByLotIdAndStatusOrderByEntryTimeDesc(lotId, SessionStatus.ACTIVE)
                : sessions.findByStatusOrderByEntryTimeDesc(SessionStatus.ACTIVE);
        return found.stream().map(SessionService::toResponse).toList();
    }

    ParkingSpace allocate(Long lotId, VehicleType type) {
        List<ParkingSpace> candidates = spaces.lockAvailableSpaces(lotId, type);
        if (candidates.isEmpty()) {
            throw new ConflictException("No free " + type + " space is available in this lot right now");
        }
        return candidates.get(0);
    }

    Vehicle findOrCreateVehicle(String plate, CheckInRequest req) {
        Vehicle vehicle = vehicles.findByLicensePlate(plate).orElseGet(Vehicle::new);
        vehicle.setLicensePlate(plate);
        if (req.vehicleType() != null) {
            vehicle.setType(req.vehicleType());
        } else if (vehicle.getType() == null) {
            vehicle.setType(VehicleType.CAR);
        }
        if (req.ownerName() != null) {
            vehicle.setOwnerName(req.ownerName());
        }
        if (req.contactNumber() != null) {
            vehicle.setContactNumber(req.contactNumber());
        }
        return vehicles.save(vehicle);
    }

    static String normalisePlate(String plate) {
        String cleaned = plate.replaceAll("\\s+", "").toUpperCase();
        if (cleaned.isEmpty()) {
            throw new BusinessRuleException("License plate must not be blank");
        }
        return cleaned;
    }

    public static SessionResponse toResponse(ParkingSession s) {
        BigDecimal fee = s.getFee();
        return new SessionResponse(s.getId(), s.getVehicle().getLicensePlate(), s.getVehicle().getType(),
                s.getLot().getId(), s.getLot().getName(), s.getSpace().getCode(),
                s.getEntryTime(), s.getExitTime(), s.getStatus(), s.getBilledMinutes(), fee);
    }
}
