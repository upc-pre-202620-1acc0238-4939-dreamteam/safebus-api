package com.dreamteam.safebus.passenger.application;

import com.dreamteam.safebus.shared.application.ImageStoragePort;

public interface PassengerProfileQueryService {

    PassengerProfileResult profile();

    ImageStoragePort.LoadedImage facePhoto();
}
