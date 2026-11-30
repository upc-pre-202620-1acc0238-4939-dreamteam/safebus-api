package com.dreamteam.safebus.fleet.application;

import com.dreamteam.safebus.fleet.domain.repository.BusRepository;
import com.dreamteam.safebus.fleet.domain.repository.DriverRepository;
import com.dreamteam.safebus.fleet.domain.repository.RouteRepository;
import com.dreamteam.safebus.shared.application.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FleetCatalogQueryService {
    private final DriverRepository drivers;
    private final BusRepository buses;
    private final RouteRepository routes;
    private final CurrentUserProvider currentUser;

    public FleetCatalogQueryService(DriverRepository drivers, BusRepository buses, RouteRepository routes, CurrentUserProvider currentUser) {
        this.drivers = drivers;
        this.buses = buses;
        this.routes = routes;
        this.currentUser = currentUser;
    }

    public FleetCatalogResult catalog() {
        var companyId = currentUser.current().companyId();
        return new FleetCatalogResult(
            drivers.findByCompanyIdOrderByFullNameAsc(companyId).stream()
                .map(d -> new FleetCatalogResult.Entry(d.getId(), d.getFullName(), d.isEnabled())).toList(),
            buses.findByCompanyIdOrderByPlateAsc(companyId).stream()
                .map(b -> new FleetCatalogResult.Entry(b.getId(), b.getPlate(), b.isEnabled())).toList(),
            routes.findByCompanyIdOrderByNameAsc(companyId).stream()
                .map(r -> new FleetCatalogResult.Entry(r.getId(), r.getName(), r.isEnabled())).toList());
    }
}
