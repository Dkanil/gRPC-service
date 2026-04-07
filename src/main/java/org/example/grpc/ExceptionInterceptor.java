package org.example.grpc;

import io.grpc.ForwardingServerCall;
import io.grpc.ForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ExceptionInterceptor implements ServerInterceptor {
    private static final Logger log = LoggerFactory.getLogger(ExceptionInterceptor.class);

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(ServerCall<ReqT, RespT> serverCall,
                                                                 Metadata metadata,
                                                                 ServerCallHandler<ReqT, RespT> serverCallHandler) {
        log.info("gRPC call: Method={}, Metadata={}", serverCall.getMethodDescriptor().getFullMethodName(), metadata);

        ServerCall<ReqT, RespT> errorCachingCall = new ForwardingServerCall
                .SimpleForwardingServerCall<ReqT, RespT>(serverCall) {
            private boolean closed = false;

            @Override
            public void close(Status status, Metadata trailers) {
                if (closed) return;
                closed = true;
                if (!status.isOk()) {
                    if (status.getCode() == Status.Code.INVALID_ARGUMENT) {
                        log.warn("gRPC call invalid argument: method={}, description={}",
                                serverCall.getMethodDescriptor().getFullMethodName(),
                                status.getDescription());
                    } else {
                        log.error("gRPC call error: method={}, status={}, trailers={}",
                                serverCall.getMethodDescriptor().getFullMethodName(),
                                status, trailers);
                    }
                }
                super.close(status, trailers);
            }
        };

        ServerCall.Listener<ReqT> listener = serverCallHandler.startCall(errorCachingCall, metadata);

        return new ForwardingServerCallListener.SimpleForwardingServerCallListener<ReqT>(listener) {
            @Override
            public void onHalfClose() {
                try {
                    super.onHalfClose();
                } catch (Exception ex) {
                    Status status;
                    if (ex instanceof IllegalArgumentException) {
                        status = Status.INVALID_ARGUMENT.withDescription(ex.getMessage());
                    } else {
                        log.error("Java Exception in Handler: ", ex);
                        status = Status.INTERNAL.withDescription(ex.getMessage()).withCause(ex);
                    }
                    errorCachingCall.close(status, new Metadata());
                }
            }
        };
    }
}
