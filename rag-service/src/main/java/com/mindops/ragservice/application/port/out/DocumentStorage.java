package com.mindops.ragservice.application.port.out;

import java.io.IOException;
import java.io.InputStream;

@FunctionalInterface
public interface DocumentStorage {
    InputStream open(String key) throws IOException;
}
