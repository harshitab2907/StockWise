package com.stockwise;

import com.stockwise.concurrent.AlertMonitorDaemon;
import com.stockwise.concurrent.DemandQueueProcessor;
import com.stockwise.repository.jdbc.DatabaseManager;
import com.stockwise.storage.AppContext;
import com.stockwise.util.IDGenerator;
import com.stockwise.web.JsonUtil;
import com.stockwise.web.StockWiseWebServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static com.stockwise.TestAssertions.*;

/**
 * Automated tests verifying Multithreading (Daemon + Producer-Consumer),
 * JDBC DatabaseManager fallback, JSON utility, and embedded Java HttpServer endpoints.
 */
public class ConcurrencyAndJdbcTest {

    private AppContext createMemoryContext() {
        IDGenerator.resetSequences();
        DatabaseManager memDb = new DatabaseManager("nonexistent.properties") {
            @Override
            public synchronized boolean initialize() {
                return false;
            }
        };
        AppContext ctx = new AppContext(memDb);
        ctx.seedInitialData();
        return ctx;
    }

    public void testAlertMonitorDaemonLifecycleAndNotifyAll() throws Exception {
        AppContext ctx = createMemoryContext();
        AlertMonitorDaemon daemon = new AlertMonitorDaemon(ctx.getStockAlertService(), 60000L);
        daemon.start();

        // Wait briefly for initial scan
        long deadline = System.currentTimeMillis() + 1000;
        while (daemon.getScanCount() == 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(15);
        }
        assertTrue(daemon.isRunning(), "Daemon should be running");
        int initialScans = daemon.getScanCount();
        assertTrue(initialScans >= 1, "Initial daemon scan should complete");

        daemon.triggerImmediateScan();
        deadline = System.currentTimeMillis() + 1000;
        while (daemon.getScanCount() <= initialScans && System.currentTimeMillis() < deadline) {
            Thread.sleep(15);
        }
        assertTrue(daemon.getScanCount() > initialScans, "notifyAll() should wake daemon for immediate scan");
        assertTrue(!daemon.getLatestAlerts().isEmpty(), "Cached alerts should be populated");
        daemon.stop();
    }

    public void testProducerConsumerDemandQueue() throws Exception {
        DemandQueueProcessor processor = new DemandQueueProcessor(16);
        processor.start();
        processor.publish("TEST_EVENT", "Issued DMD-1001");
        processor.publish("TEST_EVENT", "Restocked ITM-1002");

        long deadline = System.currentTimeMillis() + 1000;
        while (processor.getProcessedLog().size() < 2 && System.currentTimeMillis() < deadline) {
            Thread.sleep(15);
        }
        assertEquals(2, processor.getProcessedLog().size(), "Consumer thread should process both queued events");
        processor.shutdownAndAwait(500L);
    }

    public void testDatabaseManagerGracefulFallbackWithoutMaven() {
        DatabaseManager db = new DatabaseManager("nonexistent.properties");
        boolean active = db.initialize();
        assertFalse(active, "Without driver JAR in lib/, DatabaseManager falls back gracefully to In-Memory");
        assertNotNull(db.getStatusMessage(), "Status message should explain fallback");
    }

    public void testJsonParserAndEmbeddedHttpServer() throws Exception {
        Map<String, String> parsed = JsonUtil.parseFlatObject("{\"itemName\":\"Oscilloscope\",\"price\":1250.5,\"availableQuantity\":4}");
        assertEquals("Oscilloscope", parsed.get("itemName"), "JSON string parsed");
        assertEquals("1250.5", parsed.get("price"), "JSON number parsed");

        AppContext ctx = createMemoryContext();
        ctx.startBackgroundWorkers();
        StockWiseWebServer server = new StockWiseWebServer(ctx, 0); // ephemeral free port
        server.start();
        try {
            int port = server.getPort();
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + "/api/dashboard"))
                    .GET()
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, resp.statusCode(), "Dashboard REST endpoint should return HTTP 200");
            assertTrue(resp.body().contains("\"totalItems\":6"), "Dashboard JSON should reflect 6 seeded items");
        } finally {
            server.stop();
            ctx.stopBackgroundWorkers();
        }
    }
}

