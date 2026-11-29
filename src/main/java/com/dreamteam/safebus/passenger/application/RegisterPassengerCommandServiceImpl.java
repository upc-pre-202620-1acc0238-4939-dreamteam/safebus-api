package com.dreamteam.safebus.passenger.application;

import com.dreamteam.safebus.iam.interfaces.acl.IamContextFacade;
import com.dreamteam.safebus.passenger.domain.repository.PassengerAccountRepository;
import com.dreamteam.safebus.shared.domain.exceptions.ConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
public class RegisterPassengerCommandServiceImpl implements RegisterPassengerCommandService {

    private final RegisterPassengerWriter writer;
    private final PassengerAccountRepository passengerAccountRepository;
    private final IamContextFacade iamFacade;

    public RegisterPassengerCommandServiceImpl(RegisterPassengerWriter writer,
                                               PassengerAccountRepository passengerAccountRepository,
                                               IamContextFacade iamFacade) {
        this.writer = writer;
        this.passengerAccountRepository = passengerAccountRepository;
        this.iamFacade = iamFacade;
    }

    @Override
    public RegisterPassengerResult register(RegisterPassengerCommand command) {
        try {
            return writer.write(command);
        } catch (DataIntegrityViolationException | ObjectOptimisticLockingFailureException e) {
            try {
                return writer.write(command);
            } catch (DataIntegrityViolationException | ObjectOptimisticLockingFailureException retry) {
                if (isAlreadyRegistered(command.dni())) {
                    throw new ConflictException("DNI_ALREADY_REGISTERED",
                        "a passenger account with this DNI already exists");
                }
                throw retry;
            }
        }
    }

    private boolean isAlreadyRegistered(String rawDni) {
        String dni = rawDni.trim();
        return passengerAccountRepository.existsByDni(dni) || iamFacade.loginIdExists(dni);
    }
}
