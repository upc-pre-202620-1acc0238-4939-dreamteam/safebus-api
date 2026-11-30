package com.dreamteam.safebus.iam.interfaces.acl;

import com.dreamteam.safebus.iam.application.UserAccountCommandService;
import com.dreamteam.safebus.iam.application.UserAccountQueryService;
import org.springframework.stereotype.Component;

@Component
public class IamContextFacade {

    private final UserAccountCommandService accountCommandService;
    private final UserAccountQueryService accountQueryService;

    public IamContextFacade(UserAccountCommandService accountCommandService,
                            UserAccountQueryService accountQueryService) {
        this.accountCommandService = accountCommandService;
        this.accountQueryService = accountQueryService;
    }

    public Long createSupervisorAccount(String loginId, String rawPassword, Long companyId) {
        return accountCommandService.createSupervisor(loginId, rawPassword, companyId);
    }

    public Long createDriverAccount(String loginId, String rawPassword, Long companyId) {
        return accountCommandService.createDriver(loginId, rawPassword, companyId);
    }

    public Long createPassengerAccount(String loginId, String rawPassword) {
        return accountCommandService.createPassenger(loginId, rawPassword);
    }

    public boolean loginIdExists(String loginId) {
        return accountQueryService.existsByLoginId(loginId);
    }
}
