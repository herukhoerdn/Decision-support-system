package org.spkaras.service;

/**
    autentikasi
 */
public class AuthService {

    private static final String DEFAULT_USERNAME = "kelurahan";
    private static final String DEFAULT_PASSWORD = "kelurahan12345";

    public boolean authenticate(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        return DEFAULT_USERNAME.equals(username.trim())
                && DEFAULT_PASSWORD.equals(password);
    }
}
