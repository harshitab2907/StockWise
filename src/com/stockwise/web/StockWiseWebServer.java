package com.stockwise.web;

import com.stockwise.exception.DuplicateResourceException;
import com.stockwise.exception.InsufficientStockException;
import com.stockwise.exception.ResourceNotFoundException;
import com.stockwise.exception.StockWiseException;
import com.stockwise.exception.ValidationException;
import com.stockwise.model.DemandRecord;
import com.stockwise.model.HistoricalDemand;
import com.stockwise.model.Inventory;
import com.stockwise.model.Prediction;
import com.stockwise.model.StockHistory;
import com.stockwise.model.Student;
import com.stockwise.service.DemandService;
import com.stockwise.service.InventoryService;
import com.stockwise.service.PredictionService;
import com.stockwise.service.ReportService;
import com.stockwise.service.StockAlertService;
import com.stockwise.service.StudentService;
import com.stockwise.storage.AppContext;
import com.stockwise.storage.CsvFilePersistenceService;
import com.stockwise.util.DateUtils;
import com.stockwise.util.RepositoryPager;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;

/**
 * Embedded Java HttpServer exposing the StockWise REST API and single-file web frontend.
 * Uses only standard JDK com.sun.net.httpserver.HttpServer with zero external frameworks.
 */
public class StockWiseWebServer {

    private final AppContext context;
    private final int port;
    private HttpServer server;
    private ExecutorService executor;

    public StockWiseWebServer(AppContext context, int port) {
        this.context = context;
        this.port = port;
    }

    public synchronized void start() throws IOException {
        if (server != null) return;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        executor = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "StockWise-HTTP");
            t.setDaemon(true);
            return t;
        });
        server.setExecutor(executor);

        server.createContext("/", this::handleRoot);
        server.createContext("/api/system/status", this::handleSystemStatus);
        server.createContext("/api/monitor/scan", this::handleMonitorScan);
        server.createContext("/api/dashboard", this::handleDashboard);
        server.createContext("/api/inventory", this::handleInventory);
        server.createContext("/api/students", this::handleStudents);
        server.createContext("/api/demands", this::handleDemands);
        server.createContext("/api/history", this::handleHistory);
        server.createContext("/api/predictions", this::handlePredictions);
        server.createContext("/api/alerts", this::handleAlerts);
        server.createContext("/api/export/csv", this::handleExportCsv);
        server.createContext("/api/import/csv", this::handleImportCsv);
        server.createContext("/api/snapshot/binary", this::handleBinarySnapshot);

        server.start();
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    public int getPort() {
        return server != null ? server.getAddress().getPort() : port;
    }

    // -------------------------------------------------------------------------
    // ROUTE HANDLERS
    // -------------------------------------------------------------------------

    private void handleRoot(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (!"/".equals(path) && !"/index.html".equals(path)) {
            sendJson(ex, 404, JsonUtil.errorJson("Not found: " + path));
            return;
        }
        Path htmlPath = Path.of("web", "index.html");
        if (!Files.exists(htmlPath)) {
            sendText(ex, 404, "text/plain; charset=utf-8", "Frontend file web/index.html not found.");
            return;
        }
        byte[] bytes = Files.readAllBytes(htmlPath);
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", "text/html; charset=utf-8");
        h.set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void handleSystemStatus(HttpExchange ex) throws IOException {
        try {
            var db = context.getDatabaseManager();
            var daemon = context.getAlertMonitorDaemon();
            var events = context.getDemandQueueProcessor().getProcessedLog();
            String json = "{"
                    + "\"jdbcActive\":" + db.isJdbcActive()
                    + ",\"persistenceMode\":" + JsonUtil.q(db.isJdbcActive() ? "JDBC SQL" : "In-Memory Fallback")
                    + ",\"statusMessage\":" + JsonUtil.q(db.getStatusMessage())
                    + ",\"driverClass\":" + JsonUtil.q(db.getDriverClass())
                    + ",\"jdbcUrl\":" + JsonUtil.q(db.getJdbcUrl())
                    + ",\"javaVersion\":" + JsonUtil.q(System.getProperty("java.version"))
                    + ",\"monitorRunning\":" + daemon.isRunning()
                    + ",\"monitorThreadState\":" + JsonUtil.q(daemon.getThreadState())
                    + ",\"scanCount\":" + daemon.getScanCount()
                    + ",\"lastScanTimestamp\":" + JsonUtil.q(daemon.getLastScanTimestamp())
                    + ",\"events\":" + JsonUtil.stringListToJson(events)
                    + "}";
            sendJson(ex, 200, json);
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleMonitorScan(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
            return;
        }
        try {
            int before = context.getAlertMonitorDaemon().getScanCount();
            context.getAlertMonitorDaemon().triggerImmediateScan();
            context.getDemandQueueProcessor().publish("MONITOR", "Manual daemon alert scan triggered via UI");
            long deadline = System.currentTimeMillis() + 300;
            while (context.getAlertMonitorDaemon().getScanCount() == before && System.currentTimeMillis() < deadline) {
                try {
                    Thread.sleep(20);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            handleSystemStatus(ex);
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleDashboard(HttpExchange ex) throws IOException {
        try {
            ReportService rs = context.getReportService();
            var metrics = rs.getDashboardMetrics();
            var categories = rs.getCategoryValuationSummary();
            var matrix = rs.getConsumptionMatrix();
            var monthly = rs.getMonthlyDemandSummary();
            sendJson(ex, 200, JsonUtil.dashboardToJson(metrics, categories, matrix, monthly));
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleInventory(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();
        InventoryService invService = context.getInventoryService();

        try {
            // Sub-routes: /api/inventory/{id}, /api/inventory/{id}/add-stock, /api/inventory/{id}/adjust-stock
            String suffix = path.length() > "/api/inventory".length()
                    ? path.substring("/api/inventory".length())
                    : "";

            if (suffix.isEmpty() || "/".equals(suffix)) {
                if ("GET".equals(method)) {
                    Map<String, String> q = parseQueryParams(ex.getRequestURI().getRawQuery());
                    String search = q.getOrDefault("q", "").trim().toLowerCase();
                    String category = q.getOrDefault("category", "").trim();
                    String status = q.getOrDefault("status", "").trim();

                    Predicate<Inventory> filter = item -> {
                        boolean okSearch = search.isEmpty()
                                || item.getItemId().toLowerCase().contains(search)
                                || item.getItemName().toLowerCase().contains(search)
                                || item.getCategory().toLowerCase().contains(search);
                        boolean okCat = category.isEmpty() || "ALL".equalsIgnoreCase(category)
                                || item.getCategory().equalsIgnoreCase(category);
                        boolean okStatus = status.isEmpty() || "ALL".equalsIgnoreCase(status)
                                || item.getStockStatus().name().equalsIgnoreCase(status);
                        return okSearch && okCat && okStatus;
                    };

                    RepositoryPager<Inventory> pager = new RepositoryPager<>(invService.getAllItems());
                    var pageRes = pager.query(filter, Comparator.comparing(Inventory::getItemId), 1, 500);
                    List<String> categories = pager.extractDistinctSorted(Inventory::getCategory);

                    StringBuilder sb = new StringBuilder("{\"items\":[");
                    for (int i = 0; i < pageRes.getItems().size(); i++) {
                        if (i > 0) sb.append(',');
                        sb.append(JsonUtil.inventoryToJson(pageRes.getItems().get(i)));
                    }
                    sb.append("],\"categories\":").append(JsonUtil.stringListToJson(categories)).append("}");
                    sendJson(ex, 200, sb.toString());
                    return;
                }
                if ("POST".equals(method)) {
                    Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                    Inventory created = invService.addItem(
                            body.get("itemId"),
                            body.get("itemName"),
                            body.get("category"),
                            body.get("description"),
                            parseInt(body.get("availableQuantity"), "Available quantity"),
                            parseDouble(body.get("price"), "Price"),
                            parseInt(body.get("minimumStock"), "Minimum stock")
                    );
                    context.getDemandQueueProcessor().publish("INVENTORY", "Added item " + created.getItemId() + " (" + created.getItemName() + ")");
                    context.getAlertMonitorDaemon().triggerImmediateScan();
                    sendJson(ex, 201, JsonUtil.inventoryToJson(created));
                    return;
                }
            } else {
                String clean = suffix.startsWith("/") ? suffix.substring(1) : suffix;
                String[] parts = clean.split("/");
                String itemId = urlDecode(parts[0]);

                if (parts.length == 2 && "POST".equals(method)) {
                    Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                    if ("add-stock".equals(parts[1])) {
                        Inventory updated = invService.addStock(
                                itemId,
                                parseInt(body.get("quantity"), "Quantity"),
                                body.get("remarks")
                        );
                        context.getDemandQueueProcessor().publish("STOCK", "Replenished " + itemId + " +" + body.get("quantity"));
                        context.getAlertMonitorDaemon().triggerImmediateScan();
                        sendJson(ex, 200, JsonUtil.inventoryToJson(updated));
                        return;
                    } else if ("adjust-stock".equals(parts[1])) {
                        Inventory updated = invService.adjustStock(
                                itemId,
                                parseInt(body.get("newQuantity"), "New quantity"),
                                body.get("reason")
                        );
                        context.getDemandQueueProcessor().publish("AUDIT", "Adjusted " + itemId + " to " + body.get("newQuantity"));
                        context.getAlertMonitorDaemon().triggerImmediateScan();
                        sendJson(ex, 200, JsonUtil.inventoryToJson(updated));
                        return;
                    }
                } else if (parts.length == 1) {
                    if ("PUT".equals(method)) {
                        Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                        Double price = body.containsKey("price") && body.get("price") != null && !body.get("price").isEmpty()
                                ? parseDouble(body.get("price"), "Price") : null;
                        Integer minStock = body.containsKey("minimumStock") && body.get("minimumStock") != null && !body.get("minimumStock").isEmpty()
                                ? parseInt(body.get("minimumStock"), "Minimum stock") : null;
                        Inventory updated = invService.updateItem(
                                itemId,
                                body.get("itemName"),
                                body.get("category"),
                                body.get("description"),
                                price,
                                minStock
                        );
                        context.getAlertMonitorDaemon().triggerImmediateScan();
                        sendJson(ex, 200, JsonUtil.inventoryToJson(updated));
                        return;
                    } else if ("DELETE".equals(method)) {
                        boolean deleted = invService.deleteItem(itemId);
                        context.getDemandQueueProcessor().publish("INVENTORY", "Deleted item " + itemId);
                        context.getAlertMonitorDaemon().triggerImmediateScan();
                        sendJson(ex, 200, "{\"deleted\":" + deleted + ",\"itemId\":" + JsonUtil.q(itemId) + "}");
                        return;
                    }
                }
            }
            sendJson(ex, 405, JsonUtil.errorJson("Unsupported inventory operation"));
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleStudents(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();
        StudentService studentService = context.getStudentService();

        try {
            String suffix = path.length() > "/api/students".length()
                    ? path.substring("/api/students".length())
                    : "";

            if (suffix.isEmpty() || "/".equals(suffix)) {
                if ("GET".equals(method)) {
                    Map<String, String> q = parseQueryParams(ex.getRequestURI().getRawQuery());
                    String search = q.getOrDefault("q", "").trim().toLowerCase();
                    List<Student> list = studentService.getAllStudents().stream()
                            .filter(s -> search.isEmpty()
                                    || s.getStudentId().toLowerCase().contains(search)
                                    || s.getStudentName().toLowerCase().contains(search)
                                    || s.getRollNumber().toLowerCase().contains(search)
                                    || s.getDepartment().toLowerCase().contains(search))
                            .toList();

                    StringBuilder sb = new StringBuilder("{\"students\":[");
                    for (int i = 0; i < list.size(); i++) {
                        if (i > 0) sb.append(',');
                        sb.append(JsonUtil.studentToJson(list.get(i)));
                    }
                    sb.append("]}");
                    sendJson(ex, 200, sb.toString());
                    return;
                }
                if ("POST".equals(method)) {
                    Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                    Student created = studentService.addStudent(
                            body.get("studentId"),
                            body.get("studentName"),
                            body.get("rollNumber"),
                            body.get("department"),
                            body.get("email"),
                            body.get("phoneNumber")
                    );
                    context.getDemandQueueProcessor().publish("STUDENT", "Registered " + created.getStudentName() + " (" + created.getRollNumber() + ")");
                    sendJson(ex, 201, JsonUtil.studentToJson(created));
                    return;
                }
            } else {
                String studentId = urlDecode(suffix.startsWith("/") ? suffix.substring(1) : suffix);
                if ("PUT".equals(method)) {
                    Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                    Student updated = studentService.updateStudent(
                            studentId,
                            body.get("studentName"),
                            body.get("department"),
                            body.get("email"),
                            body.get("phoneNumber")
                    );
                    sendJson(ex, 200, JsonUtil.studentToJson(updated));
                    return;
                }
                if ("DELETE".equals(method)) {
                    boolean deleted = studentService.deleteStudent(studentId);
                    sendJson(ex, 200, "{\"deleted\":" + deleted + ",\"studentId\":" + JsonUtil.q(studentId) + "}");
                    return;
                }
            }
            sendJson(ex, 405, JsonUtil.errorJson("Unsupported student operation"));
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleDemands(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();
        DemandService demandService = context.getDemandService();

        try {
            String suffix = path.length() > "/api/demands".length()
                    ? path.substring("/api/demands".length())
                    : "";

            if (suffix.isEmpty() || "/".equals(suffix)) {
                if ("GET".equals(method)) {
                    Map<String, String> q = parseQueryParams(ex.getRequestURI().getRawQuery());
                    String status = q.getOrDefault("status", "ALL").trim();
                    List<DemandRecord> list = demandService.getAllDemands().stream()
                            .filter(d -> "ALL".equalsIgnoreCase(status) || d.getStatus().name().equalsIgnoreCase(status))
                            .toList();

                    StringBuilder sb = new StringBuilder("{\"demands\":[");
                    for (int i = 0; i < list.size(); i++) {
                        if (i > 0) sb.append(',');
                        sb.append(JsonUtil.demandToJson(list.get(i)));
                    }
                    sb.append("]}");
                    sendJson(ex, 200, sb.toString());
                    return;
                }
                if ("POST".equals(method)) {
                    Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                    DemandRecord created = demandService.submitDemand(
                            body.get("studentId"),
                            body.get("itemId"),
                            parseInt(body.get("requestedQuantity"), "Requested quantity"),
                            body.get("remarks")
                    );
                    context.getDemandQueueProcessor().publish("DEMAND", "New request " + created.getDemandId() + " for " + created.getItemId());
                    sendJson(ex, 201, JsonUtil.demandToJson(created));
                    return;
                }
            } else {
                String clean = suffix.startsWith("/") ? suffix.substring(1) : suffix;
                String[] parts = clean.split("/");
                if (parts.length == 2 && "POST".equals(method)) {
                    String demandId = urlDecode(parts[0]);
                    Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                    if ("issue".equals(parts[1])) {
                        DemandRecord issued = demandService.issueDemand(demandId, body.get("remarks"));
                        context.getDemandQueueProcessor().publish("ISSUED", "Issued " + demandId + " (stock deducted)");
                        context.getAlertMonitorDaemon().triggerImmediateScan();
                        sendJson(ex, 200, JsonUtil.demandToJson(issued));
                        return;
                    } else if ("reject".equals(parts[1])) {
                        DemandRecord rejected = demandService.rejectDemand(demandId, body.get("remarks"));
                        context.getDemandQueueProcessor().publish("REJECTED", "Rejected " + demandId);
                        sendJson(ex, 200, JsonUtil.demandToJson(rejected));
                        return;
                    }
                }
            }
            sendJson(ex, 405, JsonUtil.errorJson("Unsupported demand operation"));
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleHistory(HttpExchange ex) throws IOException {
        try {
            Map<String, String> q = parseQueryParams(ex.getRequestURI().getRawQuery());
            String itemId = q.getOrDefault("itemId", "").trim();
            List<StockHistory> list = itemId.isEmpty()
                    ? context.getStockHistoryRepository().findAll()
                    : context.getStockHistoryRepository().findByItemId(itemId);

            StringBuilder sb = new StringBuilder("{\"history\":[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(JsonUtil.historyToJson(list.get(i)));
            }
            sb.append("]}");
            sendJson(ex, 200, sb.toString());
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handlePredictions(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();
        PredictionService predictionService = context.getPredictionService();

        try {
            String suffix = path.length() > "/api/predictions".length()
                    ? path.substring("/api/predictions".length())
                    : "";

            if ((suffix.isEmpty() || "/".equals(suffix)) && "GET".equals(method)) {
                Map<String, String> q = parseQueryParams(ex.getRequestURI().getRawQuery());
                String targetParam = q.getOrDefault("targetMonth", "").trim();
                YearMonth target = targetParam.isEmpty() ? YearMonth.now().plusMonths(1) : DateUtils.parseYearMonth(targetParam);

                List<Prediction> predictions = predictionService.predictForAllItems(target);
                List<HistoricalDemand> historical = predictionService.getAllHistoricalDemands();

                StringBuilder sb = new StringBuilder();
                sb.append("{\"targetMonth\":").append(JsonUtil.q(target.toString())).append(",\"predictions\":[");
                for (int i = 0; i < predictions.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(JsonUtil.predictionToJson(predictions.get(i)));
                }
                sb.append("],\"historical\":[");
                for (int i = 0; i < historical.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(JsonUtil.historicalDemandToJson(historical.get(i)));
                }
                sb.append("]}");
                sendJson(ex, 200, sb.toString());
                return;
            }

            if ("/run".equals(suffix) && "POST".equals(method)) {
                Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                String targetStr = body.getOrDefault("targetMonth", "");
                YearMonth target = (targetStr == null || targetStr.isEmpty())
                        ? YearMonth.now().plusMonths(1)
                        : DateUtils.parseYearMonth(targetStr);
                String itemId = body.get("itemId");
                if (itemId != null && !itemId.trim().isEmpty()) {
                    Prediction p = predictionService.predictDemandForItem(itemId.trim(), target);
                    sendJson(ex, 200, JsonUtil.predictionToJson(p));
                } else {
                    List<Prediction> list = predictionService.predictForAllItems(target);
                    StringBuilder sb = new StringBuilder("{\"predictions\":[");
                    for (int i = 0; i < list.size(); i++) {
                        if (i > 0) sb.append(',');
                        sb.append(JsonUtil.predictionToJson(list.get(i)));
                    }
                    sb.append("]}");
                    sendJson(ex, 200, sb.toString());
                }
                return;
            }

            if ("/historical".equals(suffix) && "POST".equals(method)) {
                Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                String itemId = body.get("itemId");
                String ymStr = body.get("yearMonth");
                int year;
                int month;
                if (ymStr != null && !ymStr.isEmpty()) {
                    YearMonth ym = DateUtils.parseYearMonth(ymStr);
                    year = ym.getYear();
                    month = ym.getMonthValue();
                } else {
                    year = parseInt(body.get("year"), "Year");
                    month = parseInt(body.get("month"), "Month");
                }
                int qty = parseInt(body.get("consumedQuantity"), "Consumed quantity");
                HistoricalDemand hd = predictionService.recordHistoricalDemand(itemId, year, month, qty, body.get("remarks"));
                context.getDemandQueueProcessor().publish("FORECAST", "Recorded historical consumption for " + itemId + " (" + hd.getYearMonth() + ")");
                context.getAlertMonitorDaemon().triggerImmediateScan();
                sendJson(ex, 201, JsonUtil.historicalDemandToJson(hd));
                return;
            }

            sendJson(ex, 405, JsonUtil.errorJson("Unsupported prediction operation"));
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleAlerts(HttpExchange ex) throws IOException {
        try {
            StockAlertService alertService = context.getStockAlertService();
            var alerts = alertService.generateAllAlerts();
            StringBuilder sb = new StringBuilder("{\"alerts\":[");
            for (int i = 0; i < alerts.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(JsonUtil.alertToJson(alerts.get(i)));
            }
            sb.append("]}");
            sendJson(ex, 200, sb.toString());
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleExportCsv(HttpExchange ex) throws IOException {
        try {
            Map<String, String> q = parseQueryParams(ex.getRequestURI().getRawQuery());
            String type = q.getOrDefault("type", "inventory").trim().toLowerCase();
            CsvFilePersistenceService fps = context.getFilePersistenceService();
            String csv = switch (type) {
                case "inventory" -> fps.buildInventoryCsv();
                case "students" -> fps.buildStudentsCsv();
                case "demands" -> fps.buildDemandsCsv();
                case "history" -> fps.buildStockHistoryCsv();
                default -> throw new ValidationException("Unsupported export type: " + type);
            };
            byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
            Headers h = ex.getResponseHeaders();
            h.set("Content-Type", "text/csv; charset=utf-8");
            h.set("Content-Disposition", "attachment; filename=\"stockwise_" + type + ".csv\"");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleImportCsv(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
            return;
        }
        try {
            String csvText = readBody(ex);
            var report = context.getFilePersistenceService().importInventoryFromCsvText(csvText);
            context.getDemandQueueProcessor().publish("CSV_IMPORT", "Imported " + report.importedCount + " items (skipped " + report.skippedCount + ")");
            context.getAlertMonitorDaemon().triggerImmediateScan();
            String json = "{"
                    + "\"importedCount\":" + report.importedCount
                    + ",\"skippedCount\":" + report.skippedCount
                    + ",\"messages\":" + JsonUtil.stringListToJson(report.messages)
                    + "}";
            sendJson(ex, 200, json);
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    private void handleBinarySnapshot(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonUtil.errorJson("Method not allowed"));
            return;
        }
        try {
            var fps = context.getFilePersistenceService();
            Path path = fps.writeBinaryAuditSnapshot(Path.of("data", "audit_snapshot.dat"));
            var summary = fps.readBinaryAuditSnapshot(path);
            context.getDemandQueueProcessor().publish("BINARY_IO", "Wrote binary snapshot (" + summary.fileSizeBytes + " bytes)");
            String json = "{"
                    + "\"path\":" + JsonUtil.q(path.toString())
                    + ",\"magicHeader\":" + JsonUtil.q(summary.magicHeader)
                    + ",\"timestamp\":" + JsonUtil.q(summary.timestamp)
                    + ",\"itemCount\":" + summary.itemCount
                    + ",\"historyCount\":" + summary.historyCount
                    + ",\"fileSizeBytes\":" + summary.fileSizeBytes
                    + "}";
            sendJson(ex, 200, json);
        } catch (Exception e) {
            handleException(ex, e);
        }
    }

    // -------------------------------------------------------------------------
    // HTTP HELPERS
    // -------------------------------------------------------------------------

    private void handleException(HttpExchange ex, Exception e) throws IOException {
        int status = 500;
        if (e instanceof ValidationException || e instanceof InsufficientStockException) {
            status = 400;
        } else if (e instanceof ResourceNotFoundException) {
            status = 404;
        } else if (e instanceof DuplicateResourceException) {
            status = 409;
        } else if (e instanceof StockWiseException) {
            status = 400;
        }
        sendJson(ex, status, JsonUtil.errorJson(e.getMessage()));
    }

    private String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        sendText(ex, status, "application/json; charset=utf-8", json);
    }

    private void sendText(HttpExchange ex, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", contentType);
        h.set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Map<String, String> parseQueryParams(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isEmpty()) return map;
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = urlDecode(pair.substring(0, idx));
                String v = urlDecode(pair.substring(idx + 1));
                map.put(k, v);
            }
        }
        return map;
    }

    private String urlDecode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    private int parseInt(String val, String fieldName) {
        if (val == null || val.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid integer for " + fieldName + ": '" + val + "'");
        }
    }

    private double parseDouble(String val, String fieldName) {
        if (val == null || val.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        try {
            return Double.parseDouble(val.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid number for " + fieldName + ": '" + val + "'");
        }
    }
}

