package com.mindops.ragservice.application.port.in;

import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import java.util.List;

public interface IngestAndIndexDocumentPort {
    List<Fragment> ingestAndIndex(String sourceId, VerifiedIdentity identity);
}
