package com.auth;

import at.favre.lib.crypto.bcrypt.BCrypt;

/**
 * Utility class for secure password hashing and verification
 */
public class PasswordUtils {
    private static final int BCRYPT_STRENGTH = 12;

    /**
     * Hash a plain text password using BCrypt
     * @param plainPassword The plain text password
     * @return The hashed password
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        return BCrypt.withDefaults().hashToString(BCRYPT_STRENGTH, plainPassword.toCharArray());
    }

    /**
     * Verify a plain text password against a hash
     * @param plainPassword The plain text password to verify
     * @param hash The password hash to verify against
     * @return true if the password matches the hash, false otherwise
     */
    public static boolean verifyPassword(String plainPassword, String hash) {
        if (plainPassword == null || hash == null) {
            return false;
        }
        BCrypt.Result result = BCrypt.verifyer().verify(plainPassword.toCharArray(), hash);
        return result.verified;
    }
}
