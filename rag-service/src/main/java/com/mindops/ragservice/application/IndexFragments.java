package com.mindops.ragservice.application;

import java.util.List;
import java.util.Objects;

public final class IndexFragments {
    private final EmbeddingPort embeddings;
    private final FragmentIndexPort index;

    public IndexFragments(EmbeddingPort embeddings, FragmentIndexPort index) {
        this.embeddings = Objects.requireNonNull(embeddings);
        this.index = Objects.requireNonNull(index);
    }

    public void index(List<Fragment> fragments) {
        Objects.requireNonNull(fragments);
        for (Fragment fragment : fragments) {
            indexOne(fragment);
        }
    }

    private void indexOne(Fragment fragment) {
        float[] embedding;
        try {
            embedding = embeddings.embed(fragment.text());
            if (embedding == null || embedding.length == 0) {
                throw new IndexException(IndexException.Reason.EMBEDDING_FAILED);
            }
        } catch (IndexException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IndexException(IndexException.Reason.EMBEDDING_FAILED);
        }

        IndexedFragment indexed = toIndexedFragment(fragment, embedding);
        try {
            index.upsert(indexed);
        } catch (RuntimeException e) {
            if (e instanceof IndexException indexException
                    && indexException.reason() == IndexException.Reason.STORAGE_FAILED) {
                throw indexException;
            }
            throw new IndexException(IndexException.Reason.STORAGE_FAILED);
        }
    }

    private IndexedFragment toIndexedFragment(Fragment fragment, float[] embedding) {
        Source source = fragment.source();
        try {
            return new IndexedFragment(fragment.id(), fragment.text(), source.id(), source.version(),
                    source.sourceDate(), source.environment(), source.service(),
                    source.roles().stream().toList(), source.sha256(), fragment.startCodePoint(),
                    fragment.endCodePoint(), fragment.ingestedAt(), embedding);
        } catch (RuntimeException e) {
            throw new IndexException(IndexException.Reason.STORAGE_FAILED);
        }
    }
}
