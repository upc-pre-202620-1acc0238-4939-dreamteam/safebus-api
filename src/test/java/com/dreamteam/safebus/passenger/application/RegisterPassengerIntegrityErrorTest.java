package com.dreamteam.safebus.passenger.application;

import com.dreamteam.safebus.iam.interfaces.acl.IamContextFacade;
import com.dreamteam.safebus.passenger.domain.repository.PassengerAccountRepository;
import com.dreamteam.safebus.shared.domain.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RegisterPassengerIntegrityErrorTest {

    private static final String DNI = "12345678";

    private final RegisterPassengerWriter writer = mock(RegisterPassengerWriter.class);
    private final PassengerAccountRepository passengers = mock(PassengerAccountRepository.class);
    private final IamContextFacade iam = mock(IamContextFacade.class);
    private final RegisterPassengerCommandServiceImpl service =
        new RegisterPassengerCommandServiceImpl(writer, passengers, iam);
    private final RegisterPassengerCommand command =
        new RegisterPassengerCommand("Password1!", " " + DNI + " ", "true", "2026-10", new byte[] {1});

    @BeforeEach
    void writerAlwaysFailsWithIntegrityViolation() {
        when(writer.write(any())).thenThrow(new DataIntegrityViolationException("Data too long for column 'data'"));
    }

    @Test
    void integrityFailureWithoutDuplicate_isNotReportedAsDniAlreadyRegistered() {
        DataIntegrityViolationException ex =
            assertThrows(DataIntegrityViolationException.class, () -> service.register(command));

        assertTrue(ex.getMessage().contains("Data too long"));
        verify(writer, times(2)).write(command);
    }

    @Test
    void integrityFailureWithExistingPassengerDni_isDniAlreadyRegistered() {
        when(passengers.existsByDni(DNI)).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class, () -> service.register(command));

        assertEquals("DNI_ALREADY_REGISTERED", ex.code());
    }

    @Test
    void integrityFailureWithExistingLogin_isDniAlreadyRegistered() {
        when(iam.loginIdExists(DNI)).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class, () -> service.register(command));

        assertEquals("DNI_ALREADY_REGISTERED", ex.code());
    }

    @Test
    void raceLostOnFirstAttempt_isRecoveredByTheRetry() {
        RegisterPassengerResult expected = new RegisterPassengerResult(7L);
        doThrow(new DataIntegrityViolationException("Duplicate entry"))
            .doReturn(expected)
            .when(writer).write(any());

        assertSame(expected, service.register(command));
        verifyNoInteractions(passengers, iam);
    }
}
