package com.dreamteam.safebus.passenger.interfaces.rest;

import com.dreamteam.safebus.passenger.domain.model.PassengerAccount;
import com.dreamteam.safebus.passenger.domain.repository.PassengerAccountRepository;
import com.dreamteam.safebus.shared.domain.model.StoredImage;
import com.dreamteam.safebus.shared.domain.repository.StoredImageRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PassengerProfileControllerTest {

    private static final String ME = "/api/v1/passengers/me";
    private static final String PHOTO = "/api/v1/passengers/me/photo";
    private static final byte[] PHOTO_A = {1, 2, 3, 4, 5};
    private static final byte[] PHOTO_B = {9, 8, 7, 6};

    @Autowired MockMvc mvc;
    @Autowired PassengerAccountRepository passengers;
    @Autowired StoredImageRepository images;

    private RequestPostProcessor user(String role, long accountId) {
        return jwt().jwt(b -> b.subject(Long.toString(accountId)).claim("role", role))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private void passenger(long userId, String dni, byte[] photo, String contentType) {
        long imageId = images.saveAndFlush(StoredImage.create(photo, contentType, Clock.systemUTC())).getId();
        passengers.saveAndFlush(PassengerAccount.register(userId, dni, imageId, "2026-10", Clock.systemUTC()));
    }

    @Test void passengerSeesOnlyOwnDniAndPhoto() throws Exception {
        passenger(95001L, "10000001", PHOTO_A, "image/png");
        passenger(95002L, "10000002", PHOTO_B, "image/jpeg");

        mvc.perform(get(ME).with(user("PASSENGER", 95001L)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dni").value("10000001"))
            .andExpect(jsonPath("$.userAccountId").doesNotExist())
            .andExpect(jsonPath("$.faceImageId").doesNotExist());

        byte[] own = mvc.perform(get(PHOTO).with(user("PASSENGER", 95001L)))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(header().string("Cache-Control", "no-store"))
            .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PHOTO_A, own);

        mvc.perform(get(ME).with(user("PASSENGER", 95002L)))
            .andExpect(jsonPath("$.dni").value("10000002"));
        byte[] other = mvc.perform(get(PHOTO).with(user("PASSENGER", 95002L)))
            .andExpect(content().contentType("image/jpeg"))
            .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PHOTO_B, other);
    }

    @Test void photoIsServedEvenWhenTheClientAcceptsOnlyJson() throws Exception {
        passenger(95001L, "10000001", PHOTO_A, "image/png");
        byte[] bytes = mvc.perform(get(PHOTO).accept(MediaType.APPLICATION_JSON).with(user("PASSENGER", 95001L)))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(header().string("Cache-Control", "no-store"))
            .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PHOTO_A, bytes);
    }

    @Test void identifiersSentByTheClientAreIgnored() throws Exception {
        passenger(95001L, "10000001", PHOTO_A, "image/png");
        passenger(95002L, "10000002", PHOTO_B, "image/jpeg");

        mvc.perform(get(ME).param("dni", "10000002").param("id", "95002").param("userAccountId", "95002")
                .with(user("PASSENGER", 95001L)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dni").value("10000001"));
        byte[] bytes = mvc.perform(get(PHOTO).param("imageId", "1").param("dni", "10000002")
                .with(user("PASSENGER", 95001L)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PHOTO_A, bytes);
    }

    @Test void anonymousIsUnauthorized() throws Exception {
        passenger(95001L, "10000001", PHOTO_A, "image/png");
        mvc.perform(get(ME)).andExpect(status().isUnauthorized());
        mvc.perform(get(PHOTO)).andExpect(status().isUnauthorized());
    }

    @Test void otherRolesAreForbidden() throws Exception {
        passenger(95001L, "10000001", PHOTO_A, "image/png");
        for (String role : new String[]{"DRIVER", "SUPERVISOR"}) {
            mvc.perform(get(ME).with(user(role, 95001L)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.dni").doesNotExist());
            mvc.perform(get(PHOTO).with(user(role, 95001L)))
                .andExpect(status().isForbidden());
        }
    }

    @Test void missingAccountIsNotFound() throws Exception {
        passenger(95002L, "10000002", PHOTO_B, "image/jpeg");
        mvc.perform(get(ME).with(user("PASSENGER", 95999L)))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.dni").doesNotExist());
        mvc.perform(get(PHOTO).with(user("PASSENGER", 95999L)))
            .andExpect(status().isNotFound());
    }

    @Test void missingPhotoIsNotFoundButDniStillResolves() throws Exception {
        passengers.saveAndFlush(PassengerAccount.register(95003L, "10000003", 987654321L, "2026-10", Clock.systemUTC()));
        long images0 = images.count();
        mvc.perform(get(PHOTO).with(user("PASSENGER", 95003L))).andExpect(status().isNotFound());
        mvc.perform(get(ME).with(user("PASSENGER", 95003L)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.dni").value("10000003"));
        assertEquals(images0, images.count());
    }

    @Test void registrationStaysPublic() throws Exception {
        long before = passengers.count();
        mvc.perform(multipart("/api/v1/passengers").param("dni", "bad"))
            .andExpect(status().isUnprocessableEntity());
        assertEquals(before, passengers.count());
    }
}
