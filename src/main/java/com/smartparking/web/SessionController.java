package com.smartparking.web;

import com.smartparking.service.SessionService;
import com.smartparking.web.dto.CheckInRequest;
import com.smartparking.web.dto.SessionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/sessions")
@Tag(name = "Parking sessions", description = "Vehicle entry and exit")
public class SessionController {

    private final SessionService service;

    public SessionController(SessionService service) {
        this.service = service;
    }

    @PostMapping("/entry")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Check a vehicle in; the next free bay of its type is allocated")
    public SessionResponse entry(@Valid @RequestBody CheckInRequest request) {
        return service.checkIn(request);
    }

    @PostMapping("/{sessionId}/exit")
    @Operation(summary = "Check a vehicle out and compute the fee",
            description = "exitTime is optional and exists for back-dated corrections and tests; "
                    + "it defaults to now.")
    public SessionResponse exit(@PathVariable Long sessionId,
                                @RequestParam(required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime exitTime) {
        return service.checkOut(sessionId, exitTime);
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get one session")
    public SessionResponse get(@PathVariable Long sessionId) {
        return service.findById(sessionId);
    }

    @GetMapping("/active")
    @Operation(summary = "List vehicles currently parked, optionally for one lot")
    public List<SessionResponse> active(@RequestParam(required = false) Long lotId) {
        return service.active(lotId);
    }
}
