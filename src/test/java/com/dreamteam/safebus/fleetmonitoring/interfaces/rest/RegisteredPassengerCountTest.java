package com.dreamteam.safebus.fleetmonitoring.interfaces.rest;

import com.dreamteam.safebus.safetycase.support.AbstractPassengerRequestTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class RegisteredPassengerCountTest extends AbstractPassengerRequestTest {
    @Autowired MockMvc mvc;
    private RequestPostProcessor user(String role, long id, long companyId) {
        return jwt().jwt(b -> b.subject(Long.toString(id)).claim("role", role).claim("companyId", companyId))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
    private void count(int expected) throws Exception {
        mvc.perform(get("/api/v1/fleet/overview").with(user("SUPERVISOR", 94001L, company.getId())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.buses[0].busId").value(bus.getId()))
            .andExpect(jsonPath("$.buses[0].registeredPassengerCount").value(expected));
    }
    @Test void liveJourneysCountOnceAndEndingJourneyDecreasesCountWithoutSensors() throws Exception {
        count(0);
        var first = activeJourney(94011L);
        count(1);
        activeJourney(94012L);
        count(2);
        mvc.perform(post("/api/v1/journeys/" + first.getId() + "/end").with(user("PASSENGER", 94011L, company.getId())))
            .andExpect(status().isOk());
        count(1);
        mvc.perform(post("/api/v1/journeys/" + first.getId() + "/end").with(user("PASSENGER", 94011L, company.getId())))
            .andExpect(status().isOk());
        count(1);
    }
    @Test void companyIsolationAndRoleChecksDoNotExposeOrModifyCounts() throws Exception {
        activeJourney(94011L);
        long before = journeyRepository.count();
        mvc.perform(get("/api/v1/fleet/overview").with(user("SUPERVISOR", 94001L, company.getId() + 999999)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.buses").isEmpty());
        for (String role : new String[]{"DRIVER", "PASSENGER"}) {
            mvc.perform(get("/api/v1/fleet/overview").with(user(role, 94011L, company.getId())))
                .andExpect(status().isForbidden());
            assertEquals(before, journeyRepository.count());
        }
        count(1);
    }
    @Test void endedShiftDoesNotExposePassengersFromAnOldJourney() throws Exception {
        activeJourney(94011L);
        count(1);
        shift.close(clock.instant(), null, null);
        shiftRepository.saveAndFlush(shift);
        count(0);
    }
}
