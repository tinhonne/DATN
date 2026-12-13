package com.goalguard.backend.service.impl.auth;

import java.sql.SQLException;

final class AccountConstraint {
    private static final int MYSQL_DUPLICATE_KEY = 1062;

    private AccountConstraint() {
    }

    static boolean isDuplicateKey(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && sqlException.getErrorCode() == MYSQL_DUPLICATE_KEY) {
                return true;
            }
        }
        return false;
    }
}
