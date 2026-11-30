package com.dreamteam.safebus.fleet.interfaces.rest;

import com.dreamteam.safebus.fleet.application.FleetCatalogQueryService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fleet/catalog")
@PreAuthorize("hasRole('SUPERVISOR')")
public class FleetCatalogController {
    private final FleetCatalogQueryService query;

    public FleetCatalogController(FleetCatalogQueryService query) { this.query = query; }

    @GetMapping
    @Operation(summary = "List company drivers, buses and routes, including unassigned resources")
    public FleetCatalogResource catalog() { return FleetCatalogResource.from(query.catalog()); }
}
