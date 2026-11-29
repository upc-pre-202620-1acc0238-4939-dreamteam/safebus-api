package com.dreamteam.safebus.iam.application;

public interface UserAccountQueryService {
    boolean existsByLoginId(String loginId);
}
