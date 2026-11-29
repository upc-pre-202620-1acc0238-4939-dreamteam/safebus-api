package com.dreamteam.safebus.passenger.interfaces.rest;

import com.dreamteam.safebus.passenger.application.RegisterPassengerWriter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PassengerIntegrityErrorResponseTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean RegisterPassengerWriter writer;

    @Test
    void register_nonDuplicateIntegrityFailure_returns500WithoutInternalDetails() throws Exception {
        when(writer.write(any())).thenThrow(new DataIntegrityViolationException(
            "could not execute statement [Data too long for column 'data' at row 1] [insert into stored_image]"));

        mockMvc.perform(multipart("/api/v1/passengers")
                .file(new MockMultipartFile("facePhoto", "face.jpg", "image/jpeg", new byte[] {1}))
                .param("password", "Password1!")
                .param("dni", "12345678")
                .param("termsAccepted", "true")
                .param("termsVersion", "2026-10"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value("DATA_INTEGRITY_ERROR"))
            .andExpect(content().string(not(containsString("stored_image"))))
            .andExpect(content().string(not(containsString("Data too long"))));
    }
}
