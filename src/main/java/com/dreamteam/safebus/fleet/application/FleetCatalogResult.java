package com.dreamteam.safebus.fleet.application;

import java.util.List;

public record FleetCatalogResult(List<Entry> drivers, List<Entry> buses, List<Entry> routes) {
    public record Entry(Long id, String name, boolean enabled) {}
}
