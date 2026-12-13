package com.stockwise.storage;

import com.stockwise.exception.ValidationException;
import com.stockwise.model.DemandRecord;
import com.stockwise.model.Inventory;
import com.stockwise.model.StockHistory;
import com.stockwise.model.Student;
import com.stockwise.service.DemandService;
import com.stockwise.service.InventoryService;
import com.stockwise.service.StudentService;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StreamTokenizer;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * File Handling & Collections Integration service.
 * Demonstrates Character Streams (FileReader/FileWriter), StreamTokenizer CSV parsing,
 * and Byte Streams (FileInputStream/FileOutputStream) for binary audit snapshots.
 */
public class CsvFilePersistenceService {

    public static class ImportReport {
        public final int importedCount;
        public final int skippedCount;
        public final List<String> messages;

        public ImportReport(int importedCount, int skippedCount, List<String> messages) {
            this.importedCount = importedCount;
            this.skippedCount = skippedCount;
            this.messages = messages;
        }
    }

    public static class BinarySnapshotSummary {
        public final String magicHeader;
        public final String timestamp;
        public final int itemCount;
        public final int historyCount;
        public final long fileSizeBytes;

        public BinarySnapshotSummary(String magicHeader, String timestamp, int itemCount,
                                     int historyCount, long fileSizeBytes) {
            this.magicHeader = magicHeader;
            this.timestamp = timestamp;
            this.itemCount = itemCount;
            this.historyCount = historyCount;
            this.fileSizeBytes = fileSizeBytes;
        }
    }

    private final InventoryService inventoryService;
    private final StudentService studentService;
    private final DemandService demandService;
    private final AppContext context;

    public CsvFilePersistenceService(AppContext context) {
        this.context = context;
        this.inventoryService = context.getInventoryService();
        this.studentService = context.getStudentService();
        this.demandService = context.getDemandService();
    }

    // -------------------------------------------------------------------------
    // CHARACTER STREAMS: CSV EXPORT (FileWriter + BufferedWriter + StringBuilder)
    // -------------------------------------------------------------------------

    public String buildInventoryCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("itemId,itemName,category,description,availableQuantity,price,minimumStock,dateAdded\n");
        for (Inventory item : inventoryService.getAllItems()) {
            sb.append(csvCell(item.getItemId())).append(',')
              .append(csvCell(item.getItemName())).append(',')
              .append(csvCell(item.getCategory())).append(',')
              .append(csvCell(item.getDescription())).append(',')
              .append(item.getAvailableQuantity()).append(',')
              .append(item.getPrice()).append(',')
              .append(item.getMinimumStock()).append(',')
              .append(item.getDateAdded()).append('\n');
        }
        return sb.toString();
    }

    public String buildStudentsCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("studentId,studentName,rollNumber,department,email,phoneNumber\n");
        for (Student s : studentService.getAllStudents()) {
            sb.append(csvCell(s.getStudentId())).append(',')
              .append(csvCell(s.getStudentName())).append(',')
              .append(csvCell(s.getRollNumber())).append(',')
              .append(csvCell(s.getDepartment())).append(',')
              .append(csvCell(s.getEmail())).append(',')
              .append(csvCell(s.getPhoneNumber())).append('\n');
        }
        return sb.toString();
    }

    public String buildDemandsCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("demandId,studentId,itemId,requestedQuantity,requestDate,status,remarks\n");
        for (DemandRecord d : demandService.getAllDemands()) {
            sb.append(csvCell(d.getDemandId())).append(',')
              .append(csvCell(d.getStudentId())).append(',')
              .append(csvCell(d.getItemId())).append(',')
              .append(d.getRequestedQuantity()).append(',')
              .append(d.getRequestDate()).append(',')
              .append(d.getStatus().name()).append(',')
              .append(csvCell(d.getRemarks())).append('\n');
        }
        return sb.toString();
    }

    public String buildStockHistoryCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("historyId,itemId,transactionType,quantityChanged,transactionDate,remarks\n");
        for (StockHistory h : context.getStockHistoryRepository().findAll()) {
            sb.append(csvCell(h.getHistoryId())).append(',')
              .append(csvCell(h.getItemId())).append(',')
              .append(h.getTransactionType().name()).append(',')
              .append(h.getQuantityChanged()).append(',')
              .append(h.getTransactionDate()).append(',')
              .append(csvCell(h.getRemarks())).append('\n');
        }
        return sb.toString();
    }

    public Path exportCsvToFile(String type, Path outputPath) throws IOException {
        File parent = outputPath.toFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        String content = switch (type.toLowerCase()) {
            case "inventory" -> buildInventoryCsv();
            case "students" -> buildStudentsCsv();
            case "demands" -> buildDemandsCsv();
            case "history" -> buildStockHistoryCsv();
            default -> throw new ValidationException("Unsupported CSV export type: " + type);
        };

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath.toFile(), StandardCharsets.UTF_8))) {
            writer.write(content);
        }
        return outputPath;
    }

    // -------------------------------------------------------------------------
    // CHARACTER STREAMS + StreamTokenizer: CSV IMPORT
    // -------------------------------------------------------------------------

    public ImportReport importInventoryFromFile(Path csvPath) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(csvPath.toFile(), StandardCharsets.UTF_8))) {
            return parseAndImportInventory(reader);
        }
    }

    public ImportReport importInventoryFromCsvText(String csvContent) throws IOException {
        if (csvContent == null || csvContent.trim().isEmpty()) {
            throw new ValidationException("CSV content cannot be empty.");
        }
        try (BufferedReader reader = new BufferedReader(new StringReader(csvContent))) {
            return parseAndImportInventory(reader);
        }
    }

    private ImportReport parseAndImportInventory(BufferedReader reader) throws IOException {
        int imported = 0;
        int skipped = 0;
        List<String> messages = new ArrayList<>();

        String line;
        int lineNum = 0;
        while ((line = reader.readLine()) != null) {
            lineNum++;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            // Skip header row
            if (lineNum == 1 && trimmed.toLowerCase().startsWith("itemid,")) {
                continue;
            }

            List<String> tokens = tokenizeCsvLineWithStreamTokenizer(trimmed);
            if (tokens.size() < 7) {
                skipped++;
                messages.add("Line " + lineNum + ": Expected at least 7 columns, found " + tokens.size());
                continue;
            }

            try {
                String itemId = tokens.get(0).trim();
                String itemName = tokens.get(1).trim();
                String category = tokens.get(2).trim();
                String description = tokens.get(3).trim();
                int qty = Integer.parseInt(tokens.get(4).trim());
                double price = Double.parseDouble(tokens.get(5).trim());
                int minStock = Integer.parseInt(tokens.get(6).trim());

                inventoryService.addItem(itemId, itemName, category, description, qty, price, minStock);
                imported++;
            } catch (Exception ex) {
                skipped++;
                messages.add("Line " + lineNum + ": " + ex.getMessage());
            }
        }

        return new ImportReport(imported, skipped, messages);
    }

    /**
     * Parses a CSV line using java.io.StreamTokenizer to demonstrate tokenized character stream parsing.
     */
    public List<String> tokenizeCsvLineWithStreamTokenizer(String line) throws IOException {
        List<String> fields = new ArrayList<>();
        StreamTokenizer tokenizer = new StreamTokenizer(new StringReader(line));
        tokenizer.resetSyntax();
        tokenizer.wordChars(' ', 255);
        tokenizer.whitespaceChars('\r', '\r');
        tokenizer.whitespaceChars('\n', '\n');
        tokenizer.ordinaryChar(',');
        tokenizer.quoteChar('"');

        StringBuilder currentField = new StringBuilder();
        boolean expectingField = true;

        int tokenType;
        while ((tokenType = tokenizer.nextToken()) != StreamTokenizer.TT_EOF) {
            if (tokenType == ',') {
                fields.add(currentField.toString().trim());
                currentField.setLength(0);
                expectingField = true;
            } else if (tokenType == '"' || tokenType == StreamTokenizer.TT_WORD) {
                currentField.append(tokenizer.sval != null ? tokenizer.sval : "");
                expectingField = false;
            } else {
                currentField.append((char) tokenType);
                expectingField = false;
            }
        }
        if (!expectingField || currentField.length() > 0 || !fields.isEmpty()) {
            fields.add(currentField.toString().trim());
        }
        return fields;
    }

    // -------------------------------------------------------------------------
    // BYTE STREAMS: FileOutputStream & FileInputStream BINARY SNAPSHOT
    // -------------------------------------------------------------------------

    public Path writeBinaryAuditSnapshot(Path outputPath) throws IOException {
        File parent = outputPath.toFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        List<Inventory> items = inventoryService.getAllItems();
        List<StockHistory> histories = context.getStockHistoryRepository().findAll();

        try (DataOutputStream dos = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(outputPath.toFile())))) {
            dos.writeUTF("STOCKWISE-BIN-V1");
            dos.writeUTF(LocalDateTime.now().toString());
            dos.writeInt(items.size());
            for (Inventory item : items) {
                dos.writeUTF(item.getItemId());
                dos.writeUTF(item.getItemName());
                dos.writeInt(item.getAvailableQuantity());
                dos.writeDouble(item.getPrice());
            }
            dos.writeInt(histories.size());
            for (StockHistory h : histories) {
                dos.writeUTF(h.getHistoryId());
                dos.writeUTF(h.getItemId());
                dos.writeUTF(h.getTransactionType().name());
                dos.writeInt(h.getQuantityChanged());
            }
        }
        return outputPath;
    }

    public BinarySnapshotSummary readBinaryAuditSnapshot(Path inputPath) throws IOException {
        File file = inputPath.toFile();
        try (DataInputStream dis = new DataInputStream(
                new BufferedInputStream(new FileInputStream(file)))) {
            String magic = dis.readUTF();
            String timestamp = dis.readUTF();
            int itemCount = dis.readInt();
            for (int i = 0; i < itemCount; i++) {
                dis.readUTF();
                dis.readUTF();
                dis.readInt();
                dis.readDouble();
            }
            int historyCount = dis.readInt();
            for (int i = 0; i < historyCount; i++) {
                dis.readUTF();
                dis.readUTF();
                dis.readUTF();
                dis.readInt();
            }
            return new BinarySnapshotSummary(magic, timestamp, itemCount, historyCount, file.length());
        }
    }

    private String csvCell(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}

