package com.smartparking.web;

import com.smartparking.service.ParkingLotService;
import com.smartparking.web.dto.AvailabilityResponse;
import com.smartparking.web.dto.LotRequest;
import com.smartparking.web.dto.LotResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/lots")
@Tag(name = "Parking lots", description = "Create lots, list them, and read live availability")
public class ParkingLotController {

    private final ParkingLotService service;

    public ParkingLotController(ParkingLotService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Create a parking lot with its tariff")
    public ResponseEntity<LotResponse> create(@Valid @RequestBody LotRequest request) {
        LotResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "List all parking lots")
    public List<LotResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{lotId}")
    @Operation(summary = "Get one parking lot")
    public LotResponse get(@PathVariable Long lotId) {
        return service.findById(lotId);
    }

    @GetMapping("/{lotId}/availability")
    @Operation(summary = "Live availability, overall and by vehicle type")
    public AvailabilityResponse availability(@PathVariable Long lotId) {
        return service.availability(lotId);
    }
}
