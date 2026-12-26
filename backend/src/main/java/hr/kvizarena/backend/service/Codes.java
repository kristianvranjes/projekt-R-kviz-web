package hr.kvizarena.backend.service;

import java.security.SecureRandom;
import java.util.function.Predicate;

/** Kratki kodovi za linkove izazova i turnira (bez sličnih znakova kao 0/O i 1/l). */
final class Codes {
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Codes() {
    }

    static String unique(Predicate<String> taken) {
        while (true) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            if (!taken.test(sb.toString())) return sb.toString();
        }
    }
}
