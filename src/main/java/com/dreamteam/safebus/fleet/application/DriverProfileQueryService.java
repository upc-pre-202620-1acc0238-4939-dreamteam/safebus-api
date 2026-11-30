package com.dreamteam.safebus.fleet.application;

import com.dreamteam.safebus.fleet.domain.repository.DriverRepository;
import com.dreamteam.safebus.shared.application.CurrentUserProvider;
import com.dreamteam.safebus.shared.domain.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DriverProfileQueryService {
    private final DriverRepository drivers;
    private final CurrentUserProvider currentUser;

    public DriverProfileQueryService(DriverRepository drivers, CurrentUserProvider currentUser) {
        this.drivers = drivers;
        this.currentUser = currentUser;
    }

    public DriverProfileResult profile() {
        var user = currentUser.current();
        var driver = drivers.findByUserAccountId(user.userId())
            .filter(value -> value.getCompanyId().equals(user.companyId()))
            .orElseThrow(() -> new NotFoundException("Driver profile not found"));
        return new DriverProfileResult(driver.getFullName());
    }
}
