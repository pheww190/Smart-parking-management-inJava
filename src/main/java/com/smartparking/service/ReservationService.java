package com.smartparking.service;

import com.smartparking.domain.ParkingLot;
import com.smartparking.domain.ParkingSession;
import com.smartparking.domain.ParkingSpace;
import com.smartparking.domain.Reservation;
import com.smartparking.domain.ReservationStatus;
import com.smartparking.domain.SessionStatus;
import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.Vehicle;
import com.smartparking.exception.BusinessRuleException;
import com.smartparking.exception.ConflictException;
import com.smartparking.exception.ResourceNotFoundException;
import com.smartparking.repository.ParkingSessionRepository;
import com.smartparking.repository.ParkingSpaceRepository;
import com.smartparking.repository.ReservationRepository;
import com.smartparking.repository.VehicleRepository;
import com.smartparking.web.dto.ReservationRequest;
import com.smartparking.web.dto.ReservationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private static final Duration MAX_WINDOW = Duration.ofHours(24);
    private static final Duration HOLD_GRACE = Duration.ofMinutes(30);

    private final ReservationRepository reservations;
    private final ParkingSpaceRepository spaces;
    private final VehicleRepository vehicles;
    private final ParkingSessionRepository sessions;
    private final ParkingLotService lotService;
    private final SessionService sessionService;

    public ReservationService(ReservationRepository reservations, ParkingSpaceRepository spaces,
                              VehicleRepository vehicles, ParkingSessionRepository sessions,
                              ParkingLotService lotService, SessionService sessionService) {
        this.reservations = reservations;
        this.spaces = spaces;
        this.vehicles = vehicles;
        this.sessions = sessions;
        this.lotService = lotService;
        this.sessionService = sessionService;
    }

    @Transactional
    public ReservationResponse create(ReservationRequest req) {
        ParkingLot lot = lotService.require(req.lotId());
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BusinessRuleException("Reservation end time must be after the start time");
        }
        if (Duration.between(req.startTime(), req.endTime()).compareTo(MAX_WINDOW) > 0) {
            throw new BusinessRuleException("A reservation cannot be longer than 24 hours");
        }
        if (req.endTime().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Reservation window is already in the past");
        }

        String plate = SessionService.normalisePlate(req.licensePlate());
        Vehicle vehicle = vehicles.findByLicensePlate(plate).orElseGet(Vehicle::new);
        vehicle.setLicensePlate(plate);
        vehicle.setType(req.vehicleType());
        if (req.ownerName() != null) {
            vehicle.setOwnerName(req.ownerName());
        }
        vehicle = vehicles.save(vehicle);

        Long vehicleId = vehicle.getId();
        List<Reservation> sameVehicle = reservations.findByVehicleIdAndStatus(vehicleId, ReservationStatus.ACTIVE);
        boolean clash = sameVehicle.stream().anyMatch(r ->
                r.getStartTime().isBefore(req.endTime()) && r.getEndTime().isAfter(req.startTime()));
        if (clash) {
            throw new ConflictException("Vehicle " + plate + " already has an overlapping reservation");
        }

        ParkingSpace space = sessionService.allocate(lot.getId(), req.vehicleType());
        space.setStatus(SpaceStatus.RESERVED);

        Reservation reservation = new Reservation();
        reservation.setLot(lot);
        reservation.setSpace(space);
        reservation.setVehicle(vehicle);
        reservation.setStartTime(req.startTime());
        reservation.setEndTime(req.endTime());
        reservation.setStatus(ReservationStatus.ACTIVE);
        return toResponse(reservations.save(reservation));
    }

    @Transactional
    public ReservationResponse checkIn(Long reservationId) {
        Reservation reservation = require(reservationId);
        if (reservation.getStatus() != ReservationStatus.ACTIVE) {
            throw new ConflictException("Reservation " + reservationId + " is " + reservation.getStatus()
                    + " and cannot be checked in");
        }
        if (LocalDateTime.now().isAfter(reservation.getEndTime())) {
            throw new BusinessRuleException("Reservation window has already ended");
        }

        ParkingSpace space = reservation.getSpace();
        ParkingSession session = new ParkingSession();
        session.setLot(reservation.getLot());
        session.setSpace(space);
        session.setVehicle(reservation.getVehicle());
        session.setEntryTime(LocalDateTime.now());
        session.setStatus(SessionStatus.ACTIVE);
        space.setStatus(SpaceStatus.OCCUPIED);
        ParkingSession saved = sessions.save(session);

        reservation.setStatus(ReservationStatus.CHECKED_IN);
        reservation.setSessionId(saved.getId());
        return toResponse(reservation);
    }

    @Transactional
    public ReservationResponse cancel(Long reservationId) {
        Reservation reservation = require(reservationId);
        if (reservation.getStatus() != ReservationStatus.ACTIVE) {
            throw new ConflictException("Only an ACTIVE reservation can be cancelled; this one is "
                    + reservation.getStatus());
        }
        releaseSpace(reservation);
        reservation.setStatus(ReservationStatus.CANCELLED);
        return toResponse(reservation);
    }

    public List<ReservationResponse> list(Long lotId, ReservationStatus status) {
        List<Reservation> found = (lotId != null)
                ? reservations.findByLotIdAndStatusOrderByStartTimeAsc(lotId,
                        status == null ? ReservationStatus.ACTIVE : status)
                : reservations.findByStatusOrderByStartTimeAsc(
                        status == null ? ReservationStatus.ACTIVE : status);
        return found.stream().map(ReservationService::toResponse).toList();
    }

    /**
     * Frees bays held by reservations whose vehicle never arrived.
     * Runs every five minutes; the grace period is 30 minutes past the start time.
     */
    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    @Transactional
    public void expireStaleReservations() {
        LocalDateTime cutoff = LocalDateTime.now().minus(HOLD_GRACE);
        List<Reservation> stale = reservations.findExpiredBefore(cutoff);
        for (Reservation r : stale) {
            releaseSpace(r);
            r.setStatus(ReservationStatus.EXPIRED);
            log.info("Reservation {} for {} expired", r.getId(), r.getVehicle().getLicensePlate());
        }
    }

    private void releaseSpace(Reservation reservation) {
        ParkingSpace space = reservation.getSpace();
        if (space.getStatus() == SpaceStatus.RESERVED) {
            space.setStatus(SpaceStatus.AVAILABLE);
        }
    }

    private Reservation require(Long id) {
        return reservations.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Reservation", id));
    }

    public static ReservationResponse toResponse(Reservation r) {
        return new ReservationResponse(r.getId(), r.getVehicle().getLicensePlate(), r.getLot().getId(),
                r.getLot().getName(), r.getSpace().getCode(), r.getStartTime(), r.getEndTime(),
                r.getStatus(), r.getSessionId());
    }
}
