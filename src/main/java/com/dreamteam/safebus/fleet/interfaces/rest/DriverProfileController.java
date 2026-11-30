package com.dreamteam.safebus.fleet.interfaces.rest;

import com.dreamteam.safebus.fleet.application.DriverProfileQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/drivers/me")
@PreAuthorize("hasRole('DRIVER')")
@Tag(name = "Drivers")
public class DriverProfileController {
    private final DriverProfileQueryService service;

    public DriverProfileController(DriverProfileQueryService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Get the authenticated driver's profile")
    public DriverProfileResource profile() {
        return new DriverProfileResource(service.profile().fullName());
    }
}
