package com.mindops.ragservice.application.service;

import com.mindops.ragservice.application.exception.IngestionException;
import java.util.regex.Pattern;

public final class SecretDetector {
    private static final Pattern MARKERS = Pattern.compile(
            "(?i)-----BEGIN (?:(?!PRIVATE KEY-----)[A-Z ])*+PRIVATE KEY-----"
                    + "|\\bbearer\\s++\\S++"
                    + "|\\b(?:password|passwd|mot_de_passe|api[_-]?key|secret|token)"
                    + "\\s*+[\"']?\\s*+[:=]\\s*+[\"']?\\S++");

    public void verify(String text) {
        if (MARKERS.matcher(text).find()) {
            throw new IngestionException(IngestionException.Reason.SECRET_DETECTED);
        }
    }
}
