package com.stockwise.storage;

import com.stockwise.concurrent.AlertMonitorDaemon;
import com.stockwise.concurrent.DemandQueueProcessor;
import com.stockwise.model.Inventory;
import com.stockwise.repository.DemandRepository;
import com.stockwise.repository.HistoricalDemandRepository;
import com.stockwise.repository.InMemoryDemandRepository;
import com.stockwise.repository.InMemoryHistoricalDemandRepository;
import com.stockwise.repository.InMemoryInventoryRepository;
import com.stockwise.repository.InMemoryPredictionRepository;
import com.stockwise.repository.InMemoryStockHistoryRepository;
import com.stockwise.repository.InMemoryStudentRepository;
import com.stockwise.repository.InventoryRepository;
import com.stockwise.repository.PredictionRepository;
import com.stockwise.repository.StockHistoryRepository;
import com.stockwise.repository.StudentRepository;
import com.stockwise.repository.jdbc.DatabaseManager;
import com.stockwise.repository.jdbc.JdbcDemandRepository;
import com.stockwise.repository.jdbc.JdbcHistoricalDemandRepository;
import com.stockwise.repository.jdbc.JdbcInventoryRepository;
import com.stockwise.repository.jdbc.JdbcPredictionRepository;
import com.stockwise.repository.jdbc.JdbcStockHistoryRepository;
import com.stockwise.repository.jdbc.JdbcStudentRepository;
import com.stockwise.service.DemandService;
import com.stockwise.service.InventoryService;
import com.stockwise.service.PredictionService;
import com.stockwise.service.ReportService;
import com.stockwise.service.StockAlertService;
import com.stockwise.service.StudentService;
import com.stockwise.util.IDGenerator;

import java.time.YearMonth;

/**
 * Shared Application Context implementing Inversion of Control (IoC).
 * Guarantees single-source-of-truth repository state across Console UI, Web Server,
 * Background Daemon, and Business Services.
 * Supports seamless JDBC (MySQL/SQLite via lib/*.jar) with automatic In-Memory fallback.
 * Assigned to: Janvi (Shared Data Architecture)
 */
public class AppContext {

    private final DatabaseManager databaseManager;

    // Repositories (Contracts)
    private final InventoryRepository inventoryRepository;
    private final StudentRepository studentRepository;
    private final DemandRepository demandRepository;
    private final StockHistoryRepository stockHistoryRepository;
    private final HistoricalDemandRepository historicalDemandRepository;
    private final PredictionRepository predictionRepository;

    // Services
    private final InventoryService inventoryService;
    private final StudentService studentService;
    private final DemandService demandService;
    private final PredictionService predictionService;
    private final StockAlertService stockAlertService;
    private final ReportService reportService;
    private final CsvFilePersistenceService filePersistenceService;

    // Concurrency Workers
    private final AlertMonitorDaemon alertMonitorDaemon;
    private final DemandQueueProcessor demandQueueProcessor;

    public AppContext() {
        this(new DatabaseManager());
    }

    public AppContext(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
        boolean jdbcReady = this.databaseManager.initialize();

        // 1. Initialize shared repositories (JDBC if active, else In-Memory fallback)
        if (jdbcReady) {
            this.inventoryRepository = new JdbcInventoryRepository(this.databaseManager);
            this.studentRepository = new JdbcStudentRepository(this.databaseManager);
            this.demandRepository = new JdbcDemandRepository(this.databaseManager);
            this.stockHistoryRepository = new JdbcStockHistoryRepository(this.databaseManager);
            this.historicalDemandRepository = new JdbcHistoricalDemandRepository(this.databaseManager);
            this.predictionRepository = new JdbcPredictionRepository(this.databaseManager);
        } else {
            this.inventoryRepository = new InMemoryInventoryRepository();
            this.studentRepository = new InMemoryStudentRepository();
            this.demandRepository = new InMemoryDemandRepository();
            this.stockHistoryRepository = new InMemoryStockHistoryRepository();
            this.historicalDemandRepository = new InMemoryHistoricalDemandRepository();
            this.predictionRepository = new InMemoryPredictionRepository();
        }

        // 2. Wire services with shared repository instances
        this.inventoryService = new InventoryService(
                this.inventoryRepository,
                this.stockHistoryRepository,
                this.demandRepository
        );

        this.studentService = new StudentService(
                this.studentRepository,
                this.demandRepository
        );

        this.demandService = new DemandService(
                this.demandRepository,
                this.inventoryRepository,
                this.studentRepository,
                this.stockHistoryRepository
        );

        this.predictionService = new PredictionService(
                this.inventoryRepository,
                this.demandRepository,
                this.historicalDemandRepository,
                this.predictionRepository,
                this.stockHistoryRepository
        );

        this.stockAlertService = new StockAlertService(
                this.inventoryRepository,
                this.predictionService
        );

        this.reportService = new ReportService(
                this.inventoryRepository,
                this.studentRepository,
                this.demandRepository,
                this.stockHistoryRepository,
                this.historicalDemandRepository,
                this.predictionService
        );

        this.filePersistenceService = new CsvFilePersistenceService(this);
        this.alertMonitorDaemon = new AlertMonitorDaemon(this.stockAlertService, 15000L);
        this.demandQueueProcessor = new DemandQueueProcessor(64);

        syncExistingIdSequences();
    }

    private void syncExistingIdSequences() {
        inventoryRepository.findAll().forEach(i -> IDGenerator.syncFromExistingId(i.getItemId()));
        studentRepository.findAll().forEach(s -> IDGenerator.syncFromExistingId(s.getStudentId()));
        demandRepository.findAll().forEach(d -> IDGenerator.syncFromExistingId(d.getDemandId()));
        stockHistoryRepository.findAll().forEach(h -> IDGenerator.syncFromExistingId(h.getHistoryId()));
        historicalDemandRepository.findAll().forEach(hd -> IDGenerator.syncFromExistingId(hd.getId()));
        predictionRepository.findAll().forEach(p -> IDGenerator.syncFromExistingId(p.getPredictionId()));
    }

    public void startBackgroundWorkers() {
        demandQueueProcessor.start();
        alertMonitorDaemon.start();
        demandQueueProcessor.publish("SYSTEM", "StockWise initialized (" + databaseManager.getStatusMessage() + ")");
    }

    public void stopBackgroundWorkers() {
        alertMonitorDaemon.stop();
        demandQueueProcessor.shutdownAndAwait(500L);
    }

    /**
     * Seeds initial academic inventory, students, historical consumption, and demand records
     * only if the backing repository is currently empty.
     */
    public void seedInitialData() {
        if (inventoryRepository.count() > 0 || studentRepository.count() > 0) {
            return;
        }

        // --- 1. Seed Inventory Items ---
        inventoryService.addItem("ITM-1001", "Arduino Uno R3", "Lab Equipment",
                "Microcontroller board for IoT & Embedded Systems lab", 25, 550.00, 10);

        inventoryService.addItem("ITM-1002", "Breadboard 830-Point", "Electronics",
                "Solderless breadboard for circuit prototyping", 8, 120.00, 15); // LOW STOCK

        inventoryService.addItem("ITM-1003", "Raspberry Pi 4 Model B", "Computing",
                "4GB RAM Single Board Computer for AI/Edge projects", 0, 4500.00, 5); // OUT OF STOCK

        inventoryService.addItem("ITM-1004", "Digital Multimeter", "Lab Equipment",
                "Autoranging digital multimeter with temperature sensor", 30, 850.00, 10);

        inventoryService.addItem("ITM-1005", "Jumper Wire Pack (65 pcs)", "Electronics",
                "Male-to-male and male-to-female flexible jumper cables", 12, 150.00, 20); // LOW STOCK

        inventoryService.addItem("ITM-1006", "Soldering Iron Kit (60W)", "Tools",
                "Adjustable temperature soldering station kit", 18, 750.00, 8); // INSUFFICIENT HISTORY by default

        // --- 2. Seed Students ---
        studentService.addStudent("STU-1001", "Harshita Sharma", "CS2024-001",
                "Computer Science", "harshita.sharma@college.edu", "9876543210");

        studentService.addStudent("STU-1002", "Janvi Verma", "CS2024-002",
                "Information Technology", "janvi.verma@college.edu", "9876543211");

        studentService.addStudent("STU-1003", "Anmol Singh", "ECE2024-015",
                "Electronics & Comm", "anmol.singh@college.edu", "9876543212");

        studentService.addStudent("STU-1004", "Sidak Khan", "ME2024-022",
                "Mechanical Engg", "sidak.khan@college.edu", "9876543213");

        studentService.addStudent("STU-1005", "Priya Patel", "CS2024-035",
                "Computer Science", "priya.patel@college.edu", "9876543214");

        // --- 3. Seed Historical Monthly Consumption ---
        YearMonth nextMonth = YearMonth.now().plusMonths(1);
        YearMonth m1 = nextMonth.minusMonths(3);
        YearMonth m2 = nextMonth.minusMonths(2);
        YearMonth m3 = nextMonth.minusMonths(1);

        predictionService.recordHistoricalDemand("ITM-1001", m1.getYear(), m1.getMonthValue(), 15, "Semester lab consumption");
        predictionService.recordHistoricalDemand("ITM-1001", m2.getYear(), m2.getMonthValue(), 20, "Semester lab consumption");
        predictionService.recordHistoricalDemand("ITM-1001", m3.getYear(), m3.getMonthValue(), 25, "Project exhibition preparation");

        predictionService.recordHistoricalDemand("ITM-1002", m1.getYear(), m1.getMonthValue(), 20, "Introductory Electronics workshop");
        predictionService.recordHistoricalDemand("ITM-1002", m2.getYear(), m2.getMonthValue(), 25, "Mid-term circuit lab");
        predictionService.recordHistoricalDemand("ITM-1002", m3.getYear(), m3.getMonthValue(), 30, "Hardware hackathon requirements");

        predictionService.recordHistoricalDemand("ITM-1004", m1.getYear(), m1.getMonthValue(), 5, "Physics & Basic Elec labs");
        predictionService.recordHistoricalDemand("ITM-1004", m2.getYear(), m2.getMonthValue(), 5, "Instrumentation lab");
        predictionService.recordHistoricalDemand("ITM-1004", m3.getYear(), m3.getMonthValue(), 5, "Project phase 1 testing");

        predictionService.recordHistoricalDemand("ITM-1005", m1.getYear(), m1.getMonthValue(), 30, "Robotics club projects");
        predictionService.recordHistoricalDemand("ITM-1005", m2.getYear(), m2.getMonthValue(), 40, "Robotics club projects");
        predictionService.recordHistoricalDemand("ITM-1005", m3.getYear(), m3.getMonthValue(), 50, "Annual project demo");

        predictionService.recordHistoricalDemand("ITM-1006", m1.getYear(), m1.getMonthValue(), 10, "Workshop tools usage");

        // --- 4. Seed Demands & Issued Records ---
        demandService.submitDemand("STU-1001", "ITM-1001", 3, "Mini-project IoT sensor node");
        demandService.submitDemand("STU-1003", "ITM-1002", 2, "Analog filters experiment");
        var issuedDmd1 = demandService.submitDemand("STU-1002", "ITM-1004", 2, "Digital electronics lab practical");
        demandService.issueDemand(issuedDmd1.getDemandId(), "Approved by Lab In-Charge Dr. Verma");
        var rejectedDmd1 = demandService.submitDemand("STU-1004", "ITM-1003", 4, "Personal weekend project");
        demandService.rejectDemand(rejectedDmd1.getDemandId(), "Personal projects not covered by lab allocation");

        // Sync ID sequences after seeding explicit IDs
        syncExistingIdSequences();
    }

    // Getters for Infrastructure
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public CsvFilePersistenceService getFilePersistenceService() { return filePersistenceService; }
    public AlertMonitorDaemon getAlertMonitorDaemon() { return alertMonitorDaemon; }
    public DemandQueueProcessor getDemandQueueProcessor() { return demandQueueProcessor; }

    // Getters for Repositories
    public InventoryRepository getInventoryRepository() { return inventoryRepository; }
    public StudentRepository getStudentRepository() { return studentRepository; }
    public DemandRepository getDemandRepository() { return demandRepository; }
    public StockHistoryRepository getStockHistoryRepository() { return stockHistoryRepository; }
    public HistoricalDemandRepository getHistoricalDemandRepository() { return historicalDemandRepository; }
    public PredictionRepository getPredictionRepository() { return predictionRepository; }

    // Getters for Services
    public InventoryService getInventoryService() { return inventoryService; }
    public StudentService getStudentService() { return studentService; }
    public DemandService getDemandService() { return demandService; }
    public PredictionService getPredictionService() { return predictionService; }
    public StockAlertService getStockAlertService() { return stockAlertService; }
    public ReportService getReportService() { return reportService; }
}
