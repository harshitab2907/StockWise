package com.stockwise;

import com.stockwise.model.Inventory;
import com.stockwise.repository.jdbc.DatabaseManager;
import com.stockwise.service.ReportService;
import com.stockwise.storage.AppContext;
import com.stockwise.storage.CsvFilePersistenceService;
import com.stockwise.util.IDGenerator;
import com.stockwise.util.RepositoryPager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

import static com.stockwise.TestAssertions.*;

/**
 * Automated tests verifying File Streams (CSV, StreamTokenizer, Binary FileOutputStream/FileInputStream),
 * Generics + Stream API (RepositoryPager), and 2D int[][] Consumption Matrix.
 */
public class FileAndStreamTest {

    private AppContext createMemoryContext() {
        IDGenerator.resetSequences();
        DatabaseManager memDb = new DatabaseManager("nonexistent.properties") {
            @Override
            public synchronized boolean initialize() {
                return false; // force In-Memory fallback for isolated tests
            }
        };
        AppContext ctx = new AppContext(memDb);
        ctx.seedInitialData();
        return ctx;
    }

    public void testCsvExportAndStreamTokenizerImport() throws Exception {
        AppContext ctx = createMemoryContext();
        CsvFilePersistenceService fps = ctx.getFilePersistenceService();

        Path tempDir = Files.createTempDirectory("stockwise_csv_test");
        Path outCsv = tempDir.resolve("inventory.csv");
        fps.exportCsvToFile("inventory", outCsv);
        assertTrue(Files.exists(outCsv), "Exported CSV file should exist");

        String csvPayload = "itemId,itemName,category,description,availableQuantity,price,minimumStock\n"
                + "ITM-9001,\"ESP32-S3 Board, Wi-Fi\",Lab Equipment,Dual-core MCU,15,620.0,5\n"
                + "ITM-9002,Logic Analyzer,Tools,8-channel USB analyzer,4,1200.0,2\n";

        CsvFilePersistenceService.ImportReport report = fps.importInventoryFromCsvText(csvPayload);
        assertEquals(2, report.importedCount, "Two valid CSV rows should be imported");
        assertEquals(0, report.skippedCount, "No rows should be skipped");

        Inventory esp = ctx.getInventoryService().getItemById("ITM-9001");
        assertEquals("ESP32-S3 Board, Wi-Fi", esp.getItemName(), "Quoted comma inside CSV field parsed cleanly via StreamTokenizer");
        assertEquals(15, esp.getAvailableQuantity(), "Imported quantity matches");
    }

    public void testBinaryAuditSnapshotStreams() throws Exception {
        AppContext ctx = createMemoryContext();
        CsvFilePersistenceService fps = ctx.getFilePersistenceService();

        Path tempDir = Files.createTempDirectory("stockwise_bin_test");
        Path snap = tempDir.resolve("audit_snapshot.dat");
        fps.writeBinaryAuditSnapshot(snap);

        assertTrue(Files.exists(snap), "Binary snapshot file must exist");
        CsvFilePersistenceService.BinarySnapshotSummary summary = fps.readBinaryAuditSnapshot(snap);
        assertEquals("STOCKWISE-BIN-V1", summary.magicHeader, "Binary header matches");
        assertTrue(summary.itemCount >= 6, "Binary snapshot records all seeded items");
        assertTrue(summary.fileSizeBytes > 0, "Binary file size must be positive");
    }

    public void testGenericRepositoryPagerAndStreams() {
        AppContext ctx = createMemoryContext();
        RepositoryPager<Inventory> pager = new RepositoryPager<>(ctx.getInventoryService().getAllItems());

        RepositoryPager.PageResult<Inventory> page1 = pager.query(
                i -> i.getPrice() >= 150.0,
                Comparator.comparing(Inventory::getItemId),
                1,
                2
        );

        assertEquals(2, page1.getItems().size(), "Page 1 should contain 2 items");
        assertTrue(page1.getTotalFiltered() >= 4, "Total filtered count reflects stream predicate");

        List<String> categories = pager.extractDistinctSorted(Inventory::getCategory);
        assertTrue(categories.contains("Lab Equipment"), "Distinct sorted categories contain Lab Equipment");
    }

    public void testMultiDimensionalConsumptionMatrix() {
        AppContext ctx = createMemoryContext();
        ReportService.ConsumptionMatrix matrix = ctx.getReportService().getConsumptionMatrix();

        assertEquals(6, matrix.rowItemIds.length, "Matrix has 1 row per seeded inventory item");
        assertEquals(5, matrix.colHeaders.length, "Matrix has 5 columns: M1, M2, M3, Forecast, Stock");
        assertEquals(6, matrix.values.length, "2D int[][] row length matches items");
        assertEquals(5, matrix.values[0].length, "2D int[][] column length is 5");
    }
}

