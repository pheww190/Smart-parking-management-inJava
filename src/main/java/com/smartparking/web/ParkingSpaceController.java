package com.smartparking.web;

import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.VehicleType;
import com.smartparking.service.ParkingSpaceService;
import com.smartparking.web.dto.BulkSpaceRequest;
import com.smartparking.web.dto.SpaceRequest;
import com.smartparking.web.dto.SpaceResponse;
import com.smartparking.web.dto.SpaceStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Parking spaces", description = "Manage the individual bays inside a lot")
public class ParkingSpaceController {

    private final ParkingSpaceService service;

    public ParkingSpaceController(ParkingSpaceService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/lots/{lotId}/spaces")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a single bay to a lot")
    public SpaceResponse add(@PathVariable Long lotId, @Valid @RequestBody SpaceRequest request) {
        return service.add(lotId, request);
    }

    @PostMapping("/api/v1/lots/{lotId}/spaces/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create several bays at once (codes are generated from the prefix)")
    public List<SpaceResponse> addBulk(@PathVariable Long lotId, @Valid @RequestBody BulkSpaceRequest request) {
        return service.addBulk(lotId, request);
    }

    @GetMapping("/api/v1/lots/{lotId}/spaces")
    @Operation(summary = "List bays, optionally filtered by status or type")
    public List<SpaceResponse> list(@PathVariable Long lotId,
                                    @RequestParam(required = false) SpaceStatus status,
                                    @RequestParam(required = false) VehicleType type) {
        return service.list(lotId, status, type);
    }

    @PatchMapping("/api/v1/spaces/{spaceId}/status")
    @Operation(summary = "Take a bay out of service or bring it back")
    public SpaceResponse updateStatus(@PathVariable Long spaceId,
                                      @Valid @RequestBody SpaceStatusRequest request) {
        return service.updateStatus(spaceId, request.status());
    }
}
