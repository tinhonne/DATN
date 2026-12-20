package com.goalguard.backend.auth;

import java.util.Arrays;
import java.util.Optional;

public enum AccountRole {
    ADMIN("isAdmin"),
    SELLER("isSeller"),
    CLIENT("isClient");

    private final String code;

    AccountRole(String code) {
        this.code = code;
    }

    public static Optional<AccountRole> fromCode(String code) {
        return Arrays.stream(values()).filter(role -> role.code.equals(code)).findFirst();
    }
}
