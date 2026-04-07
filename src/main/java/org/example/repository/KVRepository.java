package org.example.repository;

import org.example.dto.KVEntry;

import java.util.List;
import java.util.Optional;

public interface KVRepository {
    void put(KVEntry entry);
    Optional<KVEntry> getByKey(String key);
    void deleteByKey(String key);
    List<KVEntry> findRange(String since, int limit);
    long count();
}
