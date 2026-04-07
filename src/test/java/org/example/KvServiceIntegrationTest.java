package org.example;

import com.google.protobuf.ByteString;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.example.grpc.CountRequest;
import org.example.grpc.DeleteRequest;
import org.example.grpc.DeleteResponse;
import org.example.grpc.GetRequest;
import org.example.grpc.GetResponse;
import org.example.grpc.PutRequest;
import org.example.grpc.PutResponse;
import org.example.grpc.RangeRequest;
import org.example.grpc.KvServiceGrpc;
import org.example.grpc.KeyValue;

import java.util.Iterator;


@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class KvServiceIntegrationTest {

    private static ManagedChannel channel;
    private static KvServiceGrpc.KvServiceBlockingStub stub;

    @BeforeAll
    static void setup() {
        channel = ManagedChannelBuilder.forAddress("localhost", 50051)
                .usePlaintext()
                .build();
        stub = KvServiceGrpc.newBlockingStub(channel);
    }

    @AfterAll
    static void tearDown() {
        if (channel != null) {
            channel.shutdown();
        }
    }

    @Test
    void testBasicOperations() {
        String key = "basic_key";
        String value = "basic_value";

        PutResponse putRes = stub.put(PutRequest.newBuilder()
                .setKey(key)
                .setValue(ByteString.copyFromUtf8(value))
                .build());
        assertTrue(putRes.getSuccess());

        assertTrue(stub.count(CountRequest.newBuilder().build()).getCount() > 0);

        GetResponse getRes = stub.get(GetRequest.newBuilder().setKey(key).build());
        assertTrue(getRes.getFound());
        assertEquals(value, getRes.getValue().toStringUtf8());

        stub.put(PutRequest.newBuilder()
                .setKey(key)
                .setValue(ByteString.copyFromUtf8("updated_value"))
                .build());
        GetResponse updateRes = stub.get(GetRequest.newBuilder().setKey(key).build());
        assertTrue(updateRes.getFound());
        assertEquals("updated_value", updateRes.getValue().toStringUtf8());

        DeleteResponse delRes = stub.delete(DeleteRequest.newBuilder().setKey(key).build());
        assertTrue(delRes.getSuccess());

        GetResponse getDeleted = stub.get(GetRequest.newBuilder().setKey(key).build());
        assertFalse(getDeleted.getFound());
    }

    @Test
    void testRangeOperations() {
        for (int i = 0; i < 100; i++) {
            stub.put(PutRequest.newBuilder()
                    .setKey(String.format("range_test_%03d", i))
                    .setValue(ByteString.copyFromUtf8("val_" + i))
                    .build());
        }

        Iterator<KeyValue> iter = stub.range(RangeRequest.newBuilder()
                .setKeySince("range_test_005")
                .setKeyTo("range_test_007")
                .build());

        assertTrue(iter.hasNext());
        assertEquals("range_test_005", iter.next().getKey());
        assertTrue(iter.hasNext());
        assertEquals("range_test_006", iter.next().getKey());
        assertTrue(iter.hasNext());
        assertEquals("range_test_007", iter.next().getKey());
        assertFalse(iter.hasNext());
    }

    @Test
    void testEdgeCases() {
        DeleteResponse delRes = stub.delete(DeleteRequest.newBuilder().setKey("non_existent").build());
        assertTrue(delRes.getSuccess());

        stub.put(PutRequest.newBuilder().setKey("empty_value_key").build());
        GetResponse getRes = stub.get(GetRequest.newBuilder().setKey("empty_value_key").build());
        assertTrue(getRes.getFound());
        assertFalse(getRes.hasValue());

        assertFalse(stub.range(RangeRequest.newBuilder()
                        .setKeySince("z")
                        .setKeyTo("a")
                        .build())
                .hasNext());

        assertThrows(io.grpc.StatusRuntimeException.class,
                () -> stub.put(PutRequest.newBuilder().setKey("").build())
        );
        assertThrows(io.grpc.StatusRuntimeException.class,
                () -> stub.get(GetRequest.newBuilder().setKey("").build())
        );
    }
}