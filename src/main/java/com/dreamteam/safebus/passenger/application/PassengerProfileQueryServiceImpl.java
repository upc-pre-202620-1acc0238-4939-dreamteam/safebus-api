package com.dreamteam.safebus.passenger.application;

import com.dreamteam.safebus.passenger.domain.model.PassengerAccount;
import com.dreamteam.safebus.passenger.domain.repository.PassengerAccountRepository;
import com.dreamteam.safebus.shared.application.CurrentUserProvider;
import com.dreamteam.safebus.shared.application.ImageStoragePort;
import com.dreamteam.safebus.shared.domain.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PassengerProfileQueryServiceImpl implements PassengerProfileQueryService {

    private final PassengerAccountRepository passengers;
    private final ImageStoragePort imageStorage;
    private final CurrentUserProvider currentUser;

    public PassengerProfileQueryServiceImpl(PassengerAccountRepository passengers,
                                            ImageStoragePort imageStorage,
                                            CurrentUserProvider currentUser) {
        this.passengers = passengers;
        this.imageStorage = imageStorage;
        this.currentUser = currentUser;
    }

    @Override
    public PassengerProfileResult profile() {
        return new PassengerProfileResult(ownAccount().getDni());
    }

    @Override
    public ImageStoragePort.LoadedImage facePhoto() {
        return imageStorage.load(ownAccount().getFaceImageId())
            .orElseThrow(() -> new NotFoundException("Passenger face photo not found"));
    }

    private PassengerAccount ownAccount() {
        return passengers.findByUserAccountId(currentUser.current().userId())
            .orElseThrow(() -> new NotFoundException("Passenger account not found"));
    }
}
