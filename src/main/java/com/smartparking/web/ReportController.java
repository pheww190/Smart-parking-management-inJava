package com.smartparking.web;

import com.smartparking.service.ReportService;
import com.smartparking.web.dto.UtilizationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Utilisation and revenue for a lot")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/utilization")
    @Operation(summary = "Sessions, revenue, average duration and peak hour for a date range")
    public UtilizationResponse utilization(
            @RequestParam Long lotId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return service.utilization(lotId, from, to);
    }
}
