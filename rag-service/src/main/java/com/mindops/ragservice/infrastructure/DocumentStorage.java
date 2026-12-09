package com.mindops.ragservice.infrastructure;

import java.io.IOException;
import java.io.InputStream;

@FunctionalInterface
public interface DocumentStorage {
    InputStream open(String key) throws IOException;
}
