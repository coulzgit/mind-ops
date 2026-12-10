package com.mindops.ragservice.application;

import java.util.Optional;

public interface FragmentIndexPort {
    void upsert(IndexedFragment fragment);

    Optional<IndexedFragment> findById(String id);
}
