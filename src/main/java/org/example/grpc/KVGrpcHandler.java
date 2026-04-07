package org.example.grpc;

import com.google.protobuf.ByteString;
import io.grpc.stub.StreamObserver;
import org.example.dto.KVEntry;
import org.example.service.KVService;

public class KVGrpcHandler extends KvServiceGrpc.KvServiceImplBase {
    private final KVService kvService;

    public KVGrpcHandler(KVService kvService) {
        this.kvService = kvService;
    }

    private <T> void sendSingleResponse(StreamObserver<T> observer, T response) {
        observer.onNext(response);
        observer.onCompleted();
    }

    private KeyValue toProto(KVEntry entry) {
        KeyValue.Builder builder = KeyValue.newBuilder().setKey(entry.key());
        if (entry.value() != null) {
            builder.setValue(ByteString.copyFrom(entry.value()));
        }
        return builder.build();
    }

    @Override
    public void put(PutRequest request, StreamObserver<PutResponse> responseObserver) {
        byte[] value = request.hasValue() ? request.getValue().toByteArray() : null;
        kvService.put(request.getKey(), value);
        sendSingleResponse(responseObserver, PutResponse.newBuilder().setSuccess(true).build());
    }

    @Override
    public void get(GetRequest request, StreamObserver<GetResponse> responseObserver) {
        GetResponse response = kvService.get(request.getKey())
                .map(entry -> {
                    GetResponse.Builder builder = GetResponse.newBuilder().setFound(true);
                    if (entry.value() != null) {
                        builder.setValue(ByteString.copyFrom(entry.value()));
                    }
                    return builder.build();
                })
                .orElse(GetResponse.newBuilder().setFound(false).build());
        sendSingleResponse(responseObserver, response);
    }

    @Override
    public void range(RangeRequest request, StreamObserver<KeyValue> responseObserver) {
        kvService.range(request.getKeySince(), request.getKeyTo(),
                entry -> responseObserver.onNext(toProto(entry)));
        responseObserver.onCompleted();
    }

    @Override
    public void count(CountRequest request, StreamObserver<CountResponse> responseObserver) {
        sendSingleResponse(responseObserver, CountResponse.newBuilder()
                .setCount(kvService.count())
                .build());
    }

    @Override
    public void delete(DeleteRequest request, StreamObserver<DeleteResponse> responseObserver) {
        kvService.delete(request.getKey());
        sendSingleResponse(responseObserver, DeleteResponse.newBuilder()
                .setSuccess(true)
                .build());
    }
}