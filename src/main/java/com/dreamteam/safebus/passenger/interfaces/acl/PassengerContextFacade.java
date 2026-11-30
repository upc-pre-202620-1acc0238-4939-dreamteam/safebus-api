package com.dreamteam.safebus.passenger.interfaces.acl;

import com.dreamteam.safebus.passenger.domain.model.JourneyStatus;
import com.dreamteam.safebus.passenger.domain.repository.PassengerJourneyRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class PassengerContextFacade {

    public record ActiveJourneyInfo(Long journeyId, Long busId, Long shiftId) {}

    public record JourneyView(Long journeyId, Long busId, Long shiftId, String status,
                              Instant startedAt, Instant endedAt) {}

    private final PassengerJourneyRepository journeyRepository;

    public PassengerContextFacade(PassengerJourneyRepository journeyRepository) {
        this.journeyRepository = journeyRepository;
    }

    public java.util.Map<Long, Long> countActivePassengersByShiftIds(java.util.Collection<Long> shiftIds) {
        if (shiftIds == null || shiftIds.isEmpty()) return java.util.Map.of();
        return journeyRepository.countPassengersByShiftIds(shiftIds, JourneyStatus.ACTIVE).stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(
                PassengerJourneyRepository.ShiftPassengerCount::getShiftId,
                PassengerJourneyRepository.ShiftPassengerCount::getPassengerCount));
    }

    public Optional<ActiveJourneyInfo> findActiveJourney(Long userAccountId) {
        return journeyRepository.findByUserAccountIdAndStatus(userAccountId, JourneyStatus.ACTIVE)
            .map(j -> new ActiveJourneyInfo(j.getId(), j.getBusId(), j.getShiftId()));
    }

    // Another account's journey and an unknown id are indistinguishable: both give an empty result.
    public Optional<JourneyView> findJourneyOfPassenger(Long userAccountId, Long journeyId) {
        return journeyRepository.findByIdAndUserAccountId(journeyId, userAccountId)
            .map(j -> new JourneyView(j.getId(), j.getBusId(), j.getShiftId(), j.getStatus().name(),
                j.getStartedAt(), j.getEndedAt()));
    }
}
