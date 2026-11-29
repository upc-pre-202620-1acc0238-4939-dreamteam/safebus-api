package com.dreamteam.safebus.iam.application;

import com.dreamteam.safebus.iam.domain.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserAccountQueryServiceImpl implements UserAccountQueryService {

    private final UserAccountRepository repository;

    public UserAccountQueryServiceImpl(UserAccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByLoginId(String loginId) {
        return loginId != null && repository.existsByLoginId(loginId.trim().toLowerCase(Locale.ROOT));
    }
}
