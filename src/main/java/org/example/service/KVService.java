package org.example.service;

import org.example.dto.KVEntry;
import org.example.repository.KVRepository;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class KVService {
    private final KVRepository repository;
    private final int batchSize;

    public KVService(KVRepository repository, int batchSize) {
        this.repository = repository;
        this.batchSize = batchSize;
    }

    public void put(String key, byte[] value) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("Key cannot be null or empty");
        }
        repository.put(new KVEntry(key, value));
    }

    public Optional<KVEntry> get(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("Key cannot be null or empty");
        }
        return repository.getByKey(key);
    }

    public void delete(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("Key cannot be null or empty");
        }
        repository.deleteByKey(key);
    }

    public long count() {
        return repository.count();
    }

    public void range(String since, String to, Consumer<KVEntry> consumer) {
        if (since == null || since.trim().isEmpty() || to == null || to.trim().isEmpty()) {
            throw new IllegalArgumentException("Keys cannot be null or empty");
        }
        String currentKey = since;
        boolean fetchMore = true;
        boolean isFirstBatch = true;

        while (fetchMore) {
            List<KVEntry> batch = repository.findRange(currentKey, batchSize);
            if (batch.isEmpty()) break;

            for (KVEntry entry : batch) {
                if (!isFirstBatch && entry.key().equals(currentKey)) {
                    continue;
                }
                if (entry.key().compareTo(to) > 0) {
                    fetchMore = false;
                    break;
                }
                consumer.accept(entry);
                currentKey = entry.key();
            }

            isFirstBatch = false;

            if (batch.size() < batchSize) {
                fetchMore = false;
            }
        }
    }
}