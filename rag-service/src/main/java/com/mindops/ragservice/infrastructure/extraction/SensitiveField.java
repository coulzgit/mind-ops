package com.mindops.ragservice.infrastructure.extraction;

import java.util.Locale;
import java.util.Set;

final class SensitiveField {
    private static final Set<String> NAMES = Set.of(
            "password", "passwd", "mot_de_passe", "api_key", "apikey", "secret", "token");

    static boolean matches(String name) {
        int colon = name.lastIndexOf(':');
        return NAMES.contains(name.substring(colon + 1).trim().toLowerCase(Locale.ROOT).replace('-', '_'));
    }

    private SensitiveField() {}
}
