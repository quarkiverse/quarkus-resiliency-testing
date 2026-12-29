package io.quarkiverse.resiliencytesting.it.amazon;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

/**
 * The endpoint of the "archive" client, apart from the one Dev Services start: an S3 without buckets.
 */
public class ArchiveStub implements QuarkusTestResourceLifecycleManager {

    private static final byte[] NO_BUCKETS = "<ListAllMyBucketsResult><Buckets/></ListAllMyBucketsResult>"
            .getBytes(StandardCharsets.UTF_8);

    private HttpServer server;

    @Override
    public Map<String, String> start() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/", ArchiveStub::listBuckets);
        server.start();
        return Map.of("quarkus.s3.archive.endpoint-override", "http://127.0.0.1:" + server.getAddress().getPort());
    }

    private static void listBuckets(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.sendResponseHeaders(200, NO_BUCKETS.length);
            exchange.getResponseBody().write(NO_BUCKETS);
        }
    }

    @Override
    public void stop() {
        server.stop(0);
    }
}
