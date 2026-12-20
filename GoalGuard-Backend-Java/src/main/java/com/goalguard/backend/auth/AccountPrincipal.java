package com.goalguard.backend.auth;

public record AccountPrincipal(long userId, AppRole role) {
    public static final String ATTRIBUTE = "goalguard.auth.principal";

    public boolean isAdmin() {
        return role == AppRole.ADMIN;
    }
}
