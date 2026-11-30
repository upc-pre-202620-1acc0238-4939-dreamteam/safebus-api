package com.dreamteam.safebus.fleet.interfaces.rest;

import com.dreamteam.safebus.fleet.domain.model.Driver;
import com.dreamteam.safebus.fleet.domain.repository.DriverRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DriverProfileControllerTest {
    @Autowired MockMvc mvc;
    @Autowired DriverRepository drivers;

    private RequestPostProcessor user(String role, long accountId, long companyId) {
        return jwt().jwt(b -> b.subject(Long.toString(accountId)).claim("role", role).claim("companyId", companyId))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private Driver driver(long companyId, long accountId, String name) {
        return drivers.save(Driver.create(companyId, accountId, name,
            () -> UUID.randomUUID().toString(), Duration.ofDays(1), Clock.systemUTC()));
    }

    @Test void returnsOwnRegisteredNameWithoutAShiftOrCredentials() throws Exception {
        var driver = driver(92001L, 92041L, "Mateo Pérez");
        driver(92001L, 92042L, "Another driver");
        assertNotEquals(driver.getId(), driver.getUserAccountId());
        long count = drivers.count();
        mvc.perform(get("/api/v1/drivers/me").with(user("DRIVER", 92041L, 92001L)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Mateo Pérez"))
            .andExpect(jsonPath("$.qrCredential").doesNotExist())
            .andExpect(jsonPath("$.userAccountId").doesNotExist());
        assertEquals(count, drivers.count());
    }

    @Test void missingOrMismatchedCompanyProfileIsNotExposed() throws Exception {
        driver(92001L, 92041L, "Mateo");
        long count = drivers.count();
        mvc.perform(get("/api/v1/drivers/me").with(user("DRIVER", 92041L, 92002L)))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.fullName").doesNotExist());
        assertEquals(count, drivers.count());
        mvc.perform(get("/api/v1/drivers/me").with(user("DRIVER", 92999L, 92001L)))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.fullName").doesNotExist());
        assertEquals(count, drivers.count());
    }

    @Test void rejectsOtherRolesAndAnonymousWithoutWrites() throws Exception {
        long count = drivers.count();
        for (String role : new String[]{"SUPERVISOR", "PASSENGER"}) {
            mvc.perform(get("/api/v1/drivers/me").with(user(role, 92041L, 92001L)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.fullName").doesNotExist());
            assertEquals(count, drivers.count());
        }
        mvc.perform(get("/api/v1/drivers/me")).andExpect(status().isUnauthorized());
        assertEquals(count, drivers.count());
    }
}
