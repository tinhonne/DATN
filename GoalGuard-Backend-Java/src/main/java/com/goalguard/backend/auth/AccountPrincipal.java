package com.goalguard.backend.auth;

public record AccountPrincipal(long userId, AccountRole role) {
    public static final String ATTRIBUTE = "goalguard.auth.principal";

    public boolean isAdmin() {
        return role == AccountRole.ADMIN;
    }
}
