package com.mindops.ragservice.application.port.out;

import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.Source;
public interface DocumentReader {
    String read(Source source);
}
