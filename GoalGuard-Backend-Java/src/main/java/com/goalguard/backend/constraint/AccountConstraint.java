package com.goalguard.backend.constraint;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.UserError;
import java.sql.SQLException;

public final class AccountConstraint {
    private static final int MYSQL_DUPLICATE_KEY = 1062;

    private AccountConstraint() {
    }

    public static RuntimeException translate(RuntimeException failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && sqlException.getErrorCode() == MYSQL_DUPLICATE_KEY) {
                return new AppException(UserError.EMAIL_EXISTED);
            }
        }
        return failure;
    }
}
