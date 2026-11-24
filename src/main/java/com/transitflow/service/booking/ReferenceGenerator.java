package com.transitflow.service.booking;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates collision-resistant, human-friendly booking references (e.g. TF-7KX9M2).
 * Excludes ambiguous characters (0, O, 1, I) to prevent reading errors per PRD §11.
 */
@Component
public class ReferenceGenerator {

    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int LENGTH = 6;
    private static final String PREFIX = "TF-";

    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        StringBuilder sb = new StringBuilder(PREFIX);
        for (int i = 0; i < LENGTH; i++) {
            int index = secureRandom.nextInt(ALPHABET.length());
            sb.append(ALPHABET.charAt(index));
        }
        return sb.toString();
    }
}
