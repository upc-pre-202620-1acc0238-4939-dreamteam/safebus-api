package com.dreamteam.safebus.fleet.interfaces.rest;

import com.dreamteam.safebus.fleet.domain.model.*;
import com.dreamteam.safebus.fleet.domain.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FleetCatalogControllerTest {
    @Autowired MockMvc mvc;
    @Autowired DriverRepository drivers;
    @Autowired BusRepository buses;
    @Autowired RouteRepository routes;

    private org.springframework.test.web.servlet.request.RequestPostProcessor user(String role, long company) {
        return jwt().jwt(b -> b.subject("42").claim("role", role).claim("companyId", company))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test void listsUnassignedCompanyResourcesWithoutCredentialsOrOtherCompanies() throws Exception {
        var driver = drivers.save(Driver.create(91001L, 91001L, "Mateo", () -> UUID.randomUUID().toString(), Duration.ofDays(1), Clock.systemUTC()));
        var bus = buses.save(Bus.create(91001L, "QA-CATALOG-1", () -> UUID.randomUUID().toString()));
        var route = Route.create(91001L, "San Miguel", "A", "B");
        route.disable();
        routes.save(route);
        drivers.save(Driver.create(91002L, 91002L, "Other", () -> UUID.randomUUID().toString(), Duration.ofDays(1), Clock.systemUTC()));
        buses.save(Bus.create(91002L, "QA-CATALOG-2", () -> UUID.randomUUID().toString()));
        routes.save(Route.create(91002L, "Other route", "C", "D"));
        mvc.perform(get("/api/v1/fleet/catalog").with(user("SUPERVISOR", 91001L)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.drivers.length()").value(1))
            .andExpect(jsonPath("$.drivers[0].id").value(driver.getId()))
            .andExpect(jsonPath("$.drivers[0].name").value("Mateo"))
            .andExpect(jsonPath("$.drivers[0].qrCredential").doesNotExist())
            .andExpect(jsonPath("$.drivers[0].userAccountId").doesNotExist())
            .andExpect(jsonPath("$.buses.length()").value(1))
            .andExpect(jsonPath("$.buses[0].id").value(bus.getId()))
            .andExpect(jsonPath("$.buses[0].qrCode").doesNotExist())
            .andExpect(jsonPath("$.routes.length()").value(1))
            .andExpect(jsonPath("$.routes[0].enabled").value(false));
    }

    @Test void emptyCompanyReceivesEmptyLists() throws Exception {
        mvc.perform(get("/api/v1/fleet/catalog").with(user("SUPERVISOR", 91999L)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.drivers").isEmpty())
            .andExpect(jsonPath("$.buses").isEmpty()).andExpect(jsonPath("$.routes").isEmpty());
    }

    @Test void rejectsOtherRolesAndAnonymousWithoutWritingResources() throws Exception {
        long count = drivers.count() + buses.count() + routes.count();
        for (String role : new String[]{"DRIVER", "PASSENGER"}) {
            mvc.perform(get("/api/v1/fleet/catalog").with(user(role, 91001L))).andExpect(status().isForbidden());
            assertEquals(count, drivers.count() + buses.count() + routes.count());
        }
        mvc.perform(get("/api/v1/fleet/catalog")).andExpect(status().isUnauthorized());
        assertEquals(count, drivers.count() + buses.count() + routes.count());
    }
}
