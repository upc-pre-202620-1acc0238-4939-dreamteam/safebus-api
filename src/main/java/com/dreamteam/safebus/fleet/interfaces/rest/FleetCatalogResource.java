package com.dreamteam.safebus.fleet.interfaces.rest;

import com.dreamteam.safebus.fleet.application.FleetCatalogResult;
import java.util.List;

public record FleetCatalogResource(List<Entry> drivers, List<Entry> buses, List<Entry> routes) {
    public record Entry(Long id, String name, boolean enabled) {}

    public static FleetCatalogResource from(FleetCatalogResult result) {
        return new FleetCatalogResource(map(result.drivers()), map(result.buses()), map(result.routes()));
    }

    private static List<Entry> map(List<FleetCatalogResult.Entry> entries) {
        return entries.stream().map(e -> new Entry(e.id(), e.name(), e.enabled())).toList();
    }
}
