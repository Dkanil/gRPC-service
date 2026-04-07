package org.example.repository;

import io.tarantool.client.box.TarantoolBoxClient;
import io.tarantool.client.box.TarantoolBoxSpace;
import io.tarantool.client.box.options.SelectOptions;
import io.tarantool.core.protocol.BoxIterator;
import io.tarantool.mapping.Tuple;
import org.example.dto.KVEntry;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class TarantoolKVRepository implements KVRepository {
    private final TarantoolBoxClient client;
    private final String spaceName;

    public TarantoolKVRepository(TarantoolBoxClient client, String spaceName) {
        this.client = client;
        this.spaceName = spaceName;
    }

    private TarantoolBoxSpace getSpace() {
        return client.space(spaceName);
    }

    private KVEntry mapToEntry(Tuple<List<?>> tupleWrapper) {
        List<?> data = tupleWrapper.get();
        if (data.isEmpty()) return null;
        String key = (String) data.get(0);
        byte[] value = data.size() > 1 ? (byte[]) data.get(1) : null;
        return new KVEntry(key, value);
    }

    public void put(KVEntry entry) {
        getSpace().replace(Arrays.asList(entry.key(), entry.value())).join();
    }

    public Optional<KVEntry> getByKey(String key) {
        return getSpace().select(Collections.singletonList(key)).join().get()
                .stream()
                .findFirst()
                .map(this::mapToEntry);
    }

    public void deleteByKey(String key) {
        getSpace().delete(Collections.singletonList(key)).join();
    }

    public List<KVEntry> findRange(String since, int limit) {
        SelectOptions options = SelectOptions.builder()
                .withIterator(BoxIterator.GE)
                .withLimit(limit)
                .build();

        return getSpace().select(Collections.singletonList(since), options).join().get()
                .stream()
                .map(this::mapToEntry)
                .collect(Collectors.toList());
    }

    public long count() {
        String luaScript = "local space_name = ...; " +
                "if box.space[space_name] then " +
                "return box.space[space_name]:count() " +
                "else return 0 end";
        List<?> result = client.eval(luaScript, Collections.singletonList(spaceName)).join().get();
        return (result == null || result.isEmpty()) ? 0 : ((Number) result.getFirst()).longValue();
    }
}