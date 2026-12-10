package com.mindops.ragservice.application.port.out;

import com.mindops.ragservice.application.model.IndexedFragment;
import java.util.Optional;

public interface FragmentIndexPort {
    void upsert(IndexedFragment fragment);

    Optional<IndexedFragment> findById(String id);
}
