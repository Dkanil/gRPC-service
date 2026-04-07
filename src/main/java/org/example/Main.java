package org.example;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.tarantool.client.box.TarantoolBoxClient;
import io.tarantool.client.factory.TarantoolFactory;
import io.tarantool.pool.InstanceConnectionGroup;
import org.example.grpc.ExceptionInterceptor;
import org.example.grpc.KVGrpcHandler;
import org.example.repository.TarantoolKVRepository;
import org.example.service.KVService;
import org.example.util.EnvVar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        log.info("Starting gRPC service...");
        int grpcPort = EnvVar.getInt("GRPC_PORT", 50051);
        String dbHost = EnvVar.getString("DB_HOST", "tarantool");
        int dbPort = EnvVar.getInt("DB_PORT", 3301);
        String dbSchema = EnvVar.getString("DB_SCHEMA", "KV");
        String dbUser = EnvVar.getString("DB_USER", "guest");
        String dbPass = EnvVar.getString("DB_PASSWORD", "");

        int connectTimeoutMs = EnvVar.getInt("DB_CONNECT_TIMEOUT_MS", 3000);
        int batchSize = EnvVar.getInt("BATCH_SIZE", 10000);

        InstanceConnectionGroup group = InstanceConnectionGroup.builder()
                .withHost(dbHost)
                .withPort(dbPort)
                .build();

        TarantoolBoxClient tarantoolClient = TarantoolFactory.box()
                .withGroups(Collections.singletonList(group))
                .withUser(dbUser)
                .withPassword(dbPass)
                .withConnectTimeout(connectTimeoutMs)
                .withFetchSchema(false)
                .build();

        TarantoolKVRepository repository = new TarantoolKVRepository(tarantoolClient, dbSchema);
        KVService service = new KVService(repository, batchSize);
        KVGrpcHandler handler = new KVGrpcHandler(service);
        ExceptionInterceptor exceptionInterceptor = new ExceptionInterceptor();

        Server server = ServerBuilder.forPort(grpcPort)
                .addService(handler)
                .intercept(exceptionInterceptor)
                .build()
                .start();

        log.info("gRPC service started on port {}", grpcPort);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down gRPC service...");
            try {
                if (server != null) {
                    server.shutdown();
                    server.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS);
                }
                if (tarantoolClient != null) {
                    tarantoolClient.close();
                }
                log.info("gRPC service stopped.");
            } catch (Exception e) {
                log.error("Error during shutdown", e);
            }
        }));
        server.awaitTermination();
    }
}