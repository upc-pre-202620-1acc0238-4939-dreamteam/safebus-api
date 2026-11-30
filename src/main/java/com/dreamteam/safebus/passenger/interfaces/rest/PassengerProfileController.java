package com.dreamteam.safebus.passenger.interfaces.rest;

import com.dreamteam.safebus.passenger.application.PassengerProfileQueryService;
import com.dreamteam.safebus.shared.application.ImageStoragePort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/passengers/me")
@PreAuthorize("hasRole('PASSENGER')")
@Tag(name = "Passengers")
public class PassengerProfileController {

    private final PassengerProfileQueryService service;

    public PassengerProfileController(PassengerProfileQueryService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Get the authenticated passenger's DNI")
    @ApiResponse(responseCode = "401", description = "No token provided")
    @ApiResponse(responseCode = "403", description = "Passenger role required")
    @ApiResponse(responseCode = "404", description = "Passenger account not found")
    public PassengerProfileResource profile() {
        return new PassengerProfileResource(service.profile().dni());
    }

    @GetMapping("/photo")
    @Operation(summary = "Get the authenticated passenger's registered face photo")
    @ApiResponse(responseCode = "200", description = "Image bytes (image/jpeg or image/png), Cache-Control: no-store")
    @ApiResponse(responseCode = "401", description = "No token provided")
    @ApiResponse(responseCode = "403", description = "Passenger role required")
    @ApiResponse(responseCode = "404", description = "Passenger account or photo not found")
    public ResponseEntity<byte[]> photo() {
        ImageStoragePort.LoadedImage image = service.facePhoto();
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .contentType(MediaType.parseMediaType(image.contentType()))
            .body(image.content());
    }
}
