package com.mindops.ragservice.application.port.in;

import com.mindops.ragservice.application.model.Fragment;
import java.util.List;

public interface IndexFragmentsPort {
    void index(List<Fragment> fragments);
}
