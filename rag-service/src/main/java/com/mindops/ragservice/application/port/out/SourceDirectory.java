package com.mindops.ragservice.application.port.out;

import com.mindops.ragservice.application.model.Source;
import java.util.List;

public interface SourceDirectory {
    List<Source> allSources();
}
