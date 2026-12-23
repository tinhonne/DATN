package com.goalguard.backend.auth;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public final class PasswordHashing {
    private static final BCryptPasswordEncoder PASSWORDS = new BCryptPasswordEncoder(10);

    private PasswordHashing() {}

    public static String encode(String password) {
        return PASSWORDS.encode(password);
    }

    public static boolean matches(String password, String hash) {
        return PASSWORDS.matches(password, hash);
    }
}
