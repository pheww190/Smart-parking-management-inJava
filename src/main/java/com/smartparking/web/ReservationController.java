package com.smartparking.web;

import com.smartparking.domain.ReservationStatus;
import com.smartparking.service.ReservationService;
import com.smartparking.web.dto.ReservationRequest;
import com.smartparking.web.dto.ReservationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Reservations", description = "Hold a bay for an arriving vehicle")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Reserve a bay for a time window")
    public ReservationResponse create(@Valid @RequestBody ReservationRequest request) {
        return service.create(request);
    }

    @PostMapping("/{reservationId}/check-in")
    @Operation(summary = "Turn a reservation into a parking session when the vehicle arrives")
    public ReservationResponse checkIn(@PathVariable Long reservationId) {
        return service.checkIn(reservationId);
    }

    @PostMapping("/{reservationId}/cancel")
    @Operation(summary = "Cancel a reservation and release the bay")
    public ReservationResponse cancel(@PathVariable Long reservationId) {
        return service.cancel(reservationId);
    }

    @GetMapping
    @Operation(summary = "List reservations for a lot, by status")
    public List<ReservationResponse> list(@RequestParam(required = false) Long lotId,
                                          @RequestParam(required = false) ReservationStatus status) {
        return service.list(lotId, status);
    }
}
