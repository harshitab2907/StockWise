# StockWise — Student Inventory Demand Predictor
> **Smart Inventory. Smarter Decisions.**

A modular Java inventory intelligence application engineered for college laboratory and department inventory management, featuring both an interactive Console UI and an embedded Java `HttpServer` Web Dashboard, backed by JDBC persistence (with automatic In-Memory fallback) and explainable 3-month moving average demand forecasting.

Developed as an academic software engineering project by a 4-member undergraduate computer science team:
- **Harshita** — Demand Prediction & Forecasting
- **Janvi** — Shared Data Architecture & Repository Contracts
- **Anmol** — Inventory Management & Stock Alerts
- **Sidak** — Student & Demand Request Management

---

## 1. Project Introduction

In educational institutions, college departments maintain critical physical inventories such as microcontrollers (Arduino, Raspberry Pi), lab measuring equipment (multimeters, oscilloscopes), electrical prototyping tools (breadboards, soldering stations), and consumable electronic components (ICs, sensor packs, jumper cables). 

Managing these supplies manually or through disconnected spreadsheets frequently causes:
- Sudden stockouts during peak semester exam or mini-project submission periods.
- Over-purchasing of redundant supplies, resulting in wasted departmental budgets.
- Lack of accountability when issuing lab equipment to students.
- Inability to anticipate how many components will be required next month.

**StockWise** bridges this gap. It provides a cohesive, menu-driven Java management application that coordinates inventory levels, student requests, and historical consumption, backed by a deterministic, mathematically explainable demand predictor.

---

## 2. Problem Statement

College laboratory administrators face recurring challenges in predicting student demand for hardware components. Traditional inventory systems are either purely descriptive (showing current stock without future foresight) or rely on complex "black-box" machine learning algorithms that cannot be transparently explained or verified during academic audits.

Furthermore, students often request lab components without prior stock verification, leading to double-allocation and inventory inaccuracies. StockWise solves these issues by:
1. Enforcing atomic stock deductions upon request issuance.
2. Distinguishing known zero-demand periods (e.g., semester vacations) from unknown periods with missing data.
3. Formulating explainable 3-month moving average predictions coupled with dynamic restocking recommendations.

---

## 3. Project Objectives

1. **Demonstrate Object-Oriented Programming (OOP):** Leverage encapsulation, clean abstractions, domain separation, generics, Java Streams, and custom exception handling using standard Java 17+.
2. **Provide Single Source of Truth:** Guarantee that the Console UI, Embedded Web Dashboard, Background Daemon, and Services share identical repository instances via a centralized `AppContext`.
3. **Deterministic Demand Forecasting:** Implement an explainable 3-month moving average algorithm that detects missing historical coverage and prevents erroneous zero substitutions.
4. **Reliable Stock Audit Trail & File Streams:** Ensure all stock changes (allocations, issuances, adjustments, historical records) are recorded in an audit trail, with CSV (`FileReader`/`FileWriter`/`StreamTokenizer`) and binary snapshot (`FileInputStream`/`FileOutputStream`) support.
5. **Pluggable JDBC Persistence with Automatic Fallback:** Use clean repository interfaces so `Jdbc*Repository` (MySQL/SQLite via `lib/*.jar`) works seamlessly alongside automatic `InMemory*Repository` fallback with zero changes to business services.
6. **Concurrent Monitoring & Event Processing:** Run background stock-alert scanning (`AlertMonitorDaemon`) and asynchronous event logging (`DemandQueueProcessor`) using Java multithreading primitives (`wait()`, `notifyAll()`, `interrupt()`).

---

## 4. Academic Evaluation Roadmap: Evaluation 1–3 vs. Evaluation 4

| Dimension | Evaluation 1–3 (Core In-Memory) | Evaluation 4 (Project Milestone) |
|---|---|---|
| **Storage Engine** | In-Memory (`ArrayList`, `LinkedHashMap`, Java Collections) | JDBC (`java.sql`, MySQL/SQLite via `lib/*.jar`, zero Maven) with automatic In-Memory fallback |
| **File Persistence** | None | CSV Import/Export (`FileReader`/`FileWriter`, `StreamTokenizer`) + Binary Audit Snapshot (`FileInputStream`/`FileOutputStream`) |
| **Concurrency** | Single-threaded console loop | `AlertMonitorDaemon` (daemon thread, `wait()`/`notifyAll()`) + `DemandQueueProcessor` (producer-consumer) |
| **Analytics & Generics** | Basic Stream aggregation | `RepositoryPager<T>` (Generics + `filter`/`sorted`/`distinct`/`limit`/`skip`), `int[][]` Consumption Matrix |
| **User Interface** | Cross-platform ANSI/ASCII Console Interface | Interactive Console UI **+** Embedded Java `HttpServer` & Single-File HTML/CSS/JS Web Dashboard (`http://localhost:8080`) |

> **Zero-Maven JDBC Note:** Per project guidelines, Maven is NOT used. To enable live SQL persistence, place `sqlite-jdbc-*.jar` or `mysql-connector-j-*.jar` manually in `lib/` and configure `config/db.properties`. If no JAR is present or the database server is offline, `DatabaseManager` automatically falls back to thread-safe In-Memory Java Collections.

---

## 5. Technology Stack

- **Backend Language:** Java 17+ (`javac --release 17`, zero external frameworks or Maven)
- **Database & Persistence:** Standard `java.sql` JDBC (`DatabaseManager`, `Jdbc*Repository`, `sql/schema.sql`) with automatic In-Memory Java Collections fallback (`LinkedHashMap`, `ArrayList`, `TreeMap`, `LinkedList`)
- **File Streams:** `FileReader`/`FileWriter`, `StreamTokenizer` (CSV import/export), `FileInputStream`/`FileOutputStream` (binary audit snapshot)
- **Concurrency:** `AlertMonitorDaemon` (daemon thread with `wait`/`notifyAll`/`interrupt`) and `DemandQueueProcessor` (producer-consumer queue)
- **Frontend:** Built-in JDK `com.sun.net.httpserver.HttpServer` serving a single-file `web/index.html` (minimal HTML/CSS/Vanilla JS + pure SVG visualizations, zero CDNs)
- **Testing Framework:** Standalone custom Java assertion engine (`TestAssertions`, `TestRunner`), zero external testing dependencies

---

## 6. Project Architecture & Where Website Data Is Stored

StockWise adheres to a modular **4-Tier Layered Architecture**:

```
+-------------------------------------------------------------------------+
|                              UI / WEB LAYER                             |
|  ConsoleMenu.java | ConsoleInput.java | TableFormatter.java             |
|  StockWiseWebServer.java (HttpServer) + web/index.html (http://8080)    |
+-------------------------------------------------------------------------+
                                    |
                                    v
+-------------------------------------------------------------------------+
|                       SERVICE & CONCURRENCY LAYER                       |
|  InventoryService | StudentService | DemandService | PredictionService  |
|  StockAlertService | ReportService | CsvFilePersistenceService          |
|  AlertMonitorDaemon (Daemon Thread) | DemandQueueProcessor (Queue)      |
+-------------------------------------------------------------------------+
                                    |
                                    v
+-------------------------------------------------------------------------+
|                       REPOSITORY CONTRACTS LAYER                        |
|  InventoryRepository | StudentRepository | DemandRepository             |
|  StockHistoryRepository | HistoricalDemandRepository | PredictionRepo   |
+-------------------------------------------------------------------------+
                                    |
                                    v
+-------------------------------------------------------------------------+
|                 STORAGE / APPLICATION CONTEXT LAYER                     |
|  AppContext.java (IoC Container & DatabaseManager JDBC/Memory Switch)   |
|  1) JDBC SQL: Jdbc*Repository -> MySQL 8.x / SQLite (data/stockwise.db) |
|  2) Fallback: InMemory*Repository (Thread-safe RAM Collections)         |
|  3) Exports:  data/*.csv & data/audit_snapshot.dat (File Streams)       |
+-------------------------------------------------------------------------+
```

### Shared Application Context (`AppContext.java`)
All business services, the Console UI, the Embedded Web Server, and background threads interact with **shared repository singletons** instantiated by `AppContext`.
- Adding or updating an item in the Web Dashboard immediately reflects in the Console UI (and vice versa).
- Approving and issuing a student demand immediately updates active inventory stock, records a transaction in stock history, wakes/updates monitoring metrics, and refreshes dashboard KPIs.

### Where Website Data Is Stored
The browser frontend (`web/index.html`) does **not** store application data in `localStorage` or `sessionStorage`. Instead, it communicates with `StockWiseWebServer` via REST endpoints (`/api/*`), which read and write through the active `AppContext` repositories:
1. **If a JDBC driver JAR is configured in `lib/` (`db.mode=auto` or `jdbc`):** Data is persisted in the SQL database configured in `config/db.properties` (for example, a MySQL database `stockwise` or a local SQLite file `data/stockwise.db`) using `sql/schema.sql`.
2. **If no JDBC driver JAR is present in `lib/` (default out-of-the-box setup):** `DatabaseManager` falls back to **In-Memory Java Collections** (`InMemory*Repository` in RAM), pre-seeded on startup; changes made in the website stay live across Console + Web while the server is running and reset on restart unless exported to `data/*.csv` or `data/audit_snapshot.dat`.

### Why JDBC Is Used
1. **Clean Decoupling via Repository Contracts:** Service classes depend only on repository interfaces (`InventoryRepository`, `DemandRepository`, etc.), so switching between `InMemory*Repository` and `Jdbc*Repository` requires zero changes to business logic.
2. **Relational Integrity & Persistence:** `sql/schema.sql` enforces `PRIMARY KEY`, `UNIQUE`, `CHECK` (`available_quantity >= 0`), and `FOREIGN KEY` constraints so data survives process restarts.
3. **Zero-Framework Standard Java (`java.sql`) & Security:** Uses core JDK `PreparedStatement` (preventing SQL injection) and `ResultSet` mapping, with `DatabaseManager` dynamically loading drivers from `lib/*.jar` without Maven or Hibernate.

---

## 7. Folder Structure

```
StockWise/
├── config/
│   └── db.properties                                 # JDBC & Web Server config (db.mode=auto, web.port=8080)
├── data/                                             # Runtime CSV exports, binary snapshots & SQLite DB (gitignored)
├── lib/
│   └── README.txt                                    # Instructions to add sqlite-jdbc / mysql-connector-j JAR
├── sql/
│   └── schema.sql                                    # MySQL 8.x & SQLite 3 relational schema
├── web/
│   └── index.html                                    # Single-file HTML/CSS/JS Web Dashboard
├── src/
│   └── com/
│       └── stockwise/
│           ├── Main.java                             # Entry point (Console + Web Server + Daemons; supports --web-only)
│           ├── concurrent/                           # Multithreading workers
│           │   ├── AlertMonitorDaemon.java           # Daemon thread scanning alerts with wait()/notifyAll()
│           │   └── DemandQueueProcessor.java         # Producer-consumer notification queue
│           ├── exception/                            # Custom unchecked domain & database exceptions
│           │   ├── DatabaseException.java
│           │   ├── DuplicateResourceException.java
│           │   ├── InsufficientStockException.java
│           │   ├── ResourceNotFoundException.java
│           │   ├── StockWiseException.java
│           │   └── ValidationException.java
│           ├── model/                                # Pure domain models & business enums
│           │   ├── DemandRecord.java
│           │   ├── DemandStatus.java                 # PENDING, ISSUED, REJECTED
│           │   ├── HistoricalDemand.java
│           │   ├── Inventory.java
│           │   ├── Prediction.java
│           │   ├── PredictionStatus.java             # SUFFICIENT, INSUFFICIENT_HISTORY
│           │   ├── StockHistory.java
│           │   ├── StockStatus.java                  # IN_STOCK, LOW_STOCK, OUT_OF_STOCK
│           │   ├── Student.java
│           │   └── TransactionType.java              # STOCK_ADDED, STOCK_ISSUED, STOCK_ADJUSTED, HISTORICAL_ENTRY
│           ├── repository/                           # Contracts, In-Memory & JDBC implementations
│           │   ├── DemandRepository.java
│           │   ├── HistoricalDemandRepository.java
│           │   ├── InMemoryDemandRepository.java
│           │   ├── InMemoryHistoricalDemandRepository.java
│           │   ├── InMemoryInventoryRepository.java
│           │   ├── InMemoryPredictionRepository.java
│           │   ├── InMemoryStockHistoryRepository.java
│           │   ├── InMemoryStudentRepository.java
│           │   ├── InventoryRepository.java
│           │   ├── PredictionRepository.java
│           │   ├── StockHistoryRepository.java
│           │   ├── StudentRepository.java
│           │   └── jdbc/
│           │       ├── DatabaseManager.java          # Dynamic JAR loader, schema init & fallback manager
│           │       ├── JdbcDemandRepository.java
│           │       ├── JdbcHistoricalDemandRepository.java
│           │       ├── JdbcInventoryRepository.java
│           │       ├── JdbcPredictionRepository.java
│           │       ├── JdbcStockHistoryRepository.java
│           │       └── JdbcStudentRepository.java
│           ├── service/                              # Core business logic, streams & analytics
│           │   ├── DemandService.java
│           │   ├── InventoryService.java
│           │   ├── PredictionService.java
│           │   ├── ReportService.java                # Includes CategoryValuationSummary & 2D ConsumptionMatrix
│           │   ├── StockAlertService.java
│           │   └── StudentService.java
│           ├── storage/                              # IoC context & file stream persistence
│           │   ├── AppContext.java
│           │   └── CsvFilePersistenceService.java    # CSV FileReader/Writer, StreamTokenizer & Binary Snapshots
│           ├── ui/                                   # Console presentation & table formatting
│           │   ├── ConsoleInput.java
│           │   ├── ConsoleMenu.java
│           │   └── TableFormatter.java
│           ├── util/                                 # Shared utilities, generics & sequence generators
│           │   ├── DateUtils.java
│           │   ├── IDGenerator.java
│           │   ├── RepositoryPager.java              # Generic Stream filter/sort/pagination helper
│           │   └── ValidationUtils.java
│           └── web/                                  # Embedded Java HttpServer & JSON serializer
│               ├── JsonUtil.java
│               └── StockWiseWebServer.java
│
├── test/
│   └── com/
│       └── stockwise/                                # Automated unit test suites (36 tests)
│           ├── ConcurrencyAndJdbcTest.java
│           ├── DemandServiceTest.java
│           ├── FileAndStreamTest.java
│           ├── InventoryServiceTest.java
│           ├── PredictionServiceTest.java
│           ├── StockHistoryTest.java
│           ├── StudentServiceTest.java
│           ├── TestAssertions.java                   # Zero-dependency test assertions
│           └── TestRunner.java                       # Master test runner
│
├── PROJECT_CONTRACTS.md                              # Detailed interface specifications
├── README.md                                         # Project manual & viva guide
├── .gitignore                                        # Clean Git version control exclusions
├── compile.sh                                        # Compilation script (includes lib/*.jar)
├── run.sh                                            # Application launch script (supports --web-only)
└── test.sh                                           # Automated test runner script
```

---

## 8. Detailed Module Descriptions

### Module A: Inventory Management (Anmol)
- Manages SKU catalogs with Item ID, Name, Category, Description, Available Quantity, Unit Price, Minimum Stock Threshold (Safety Stock), and Date Added.
- Computes dynamic stock health:
  - `IN STOCK`: $\text{Available Quantity} > \text{Minimum Stock}$
  - `LOW STOCK`: $0 < \text{Available Quantity} \le \text{Minimum Stock}$
  - `OUT OF STOCK`: $\text{Available Quantity} = 0$
- Supports adding stock (replenishment) and manual stock adjustment (physical audit corrections) with automatic audit entries.
- Rejects deleting items that have dependent demand records.

### Module B: Student Management (Sidak)
- Enrolls students with Student ID, Full Name, Roll Number, Academic Department, Email, and Phone.
- Enforces uniqueness constraints on both Student ID and Roll Number.
- Validates email (`user@domain.com`) and phone number formatting.
- Prevents unsafe deletion of students who have active or past demand records.

### Module C: Demand Management (Sidak)
- Allows students to log hardware demand requests with status defaulting to `PENDING`.
- **Atomic Approval & Issuance:**
  1. Verifies demand exists and is `PENDING`.
  2. Confirms item available stock $\ge$ requested quantity.
  3. Deducts stock exactly once: $\text{Available} = \text{Available} - \text{Requested}$.
  4. Changes status to `ISSUED`.
  5. Records `STOCK_ISSUED` in stock history with student ID and demand ID.
- Rejecting a demand sets status to `REJECTED` and requires a justification reason; pending and rejected demands **never** alter stock.

### Module D: Stock History & Audit Trail (Anmol / Janvi)
- Tracks chronological inventory transactions: `STOCK_ADDED`, `STOCK_ISSUED`, `STOCK_ADJUSTED`, and `HISTORICAL_ENTRY`.
- Provides recent movement views (last 10 transactions) and filtering by Item ID.
- Recording historical past consumption records quantity change as $0$, preserving active stock integrity.

### Module E: Demand Prediction Engine (Harshita)
- Core algorithmic component. Computes explainable 3-month moving average consumption.
- Distinguishes **known zero demand** (e.g., recorded holiday month with 0 units) from **unknown missing coverage**.
- Marks predictions as `INSUFFICIENT_HISTORY` if any of the three prior completed calendar months lacks historical coverage.
- Calculates suggested restock quantities rounded up to the nearest whole unit.
- Flags items where predicted demand exceeds available inventory as `HIGH DEMAND`.

### Module F: Stock Alerts (Anmol)
- Consolidated warning feed categorizing items by:
  - Low stock warning.
  - Critical stockout alert.
  - High demand alert (predicted demand > current available stock).
  - Restocking recommendations with estimated procurement cost based on unit price.

### Module G: Executive Dashboard & Analytics (All Members)
- Real-time management console displaying:
  - Total items, active units, and capital inventory valuation.
  - Total registered students.
  - Pending, issued, and rejected demand counts.
  - Current-month issued units.
  - Real-time count of low-stock and out-of-stock SKUs.
  - High-demand risk items.
  - Recent stock movements.
- Generates tabular reports for inventory valuation, student directory, demand lifecycle, monthly consumption summary, category valuation summary (Stream API), and 2D `int[][]` consumption matrix.

### Module H: File Streams, Concurrency & Web Dashboard (CE-4 Milestone)
- **File Persistence (`CsvFilePersistenceService`):** Exports and imports CSV datasets (`FileReader`, `FileWriter`, `StreamTokenizer`) and writes/reads binary audit snapshots (`FileInputStream`/`FileOutputStream`) in `data/`.
- **Multithreading:** `AlertMonitorDaemon` runs periodic stock-alert scans in the background (`wait()`/`notifyAll()`), and `DemandQueueProcessor` handles asynchronous event logging via a producer-consumer queue.
- **Embedded Web Server (`StockWiseWebServer`):** Built-in JDK `com.sun.net.httpserver.HttpServer` serving `web/index.html` and REST JSON endpoints (`/api/*`) on `http://localhost:8080` (with automatic fallback to ports `8081`–`8090` if busy).
- **JDBC Persistence (`DatabaseManager` & `Jdbc*Repository`):** Connects to MySQL 8.x or SQLite 3 using `sql/schema.sql` and driver JARs placed in `lib/`, or falls back automatically to In-Memory collections when offline/unconfigured.

---

## 9. Prediction Algorithm & Historical Coverage Explained

### Mathematical Formulation
To forecast student demand for an inventory item for a target calendar month $T$:

1. Identify the previous three completed calendar months:
   $$M_1 = T - 3 \text{ months}, \quad M_2 = T - 2 \text{ months}, \quad M_3 = T - 1 \text{ month}$$
2. For each month $M_i$, compute total consumed units $Q_i$:
   $$Q_i = \sum \text{Issued Student Demands in } M_i + \text{Historical Recorded Demand in } M_i$$
3. If any month $M_i$ has neither an explicit historical record nor an issued demand, the month is marked as **lacking coverage**.
4. If all 3 months have complete coverage:
   $$\text{Predicted Demand} = \frac{Q_1 + Q_2 + Q_3}{3}$$
   $$\text{Suggested Restock Quantity} = \max\left(0, \lceil \text{Predicted Demand} + \text{Safety Stock} - \text{Available Stock} \rceil\right)$$
   *(where Safety Stock = item's `minimumStock` threshold)*

### Academic Test Case (Prompt Specification)
Consider an item with:
- Month 1 demand ($Q_1$) = 10 units
- Month 2 demand ($Q_2$) = 20 units
- Month 3 demand ($Q_3$) = 30 units
- Current available stock = 12 units
- Minimum stock (Safety stock) = 5 units

Calculation:
$$\text{Predicted Demand} = \frac{10 + 20 + 30}{3} = \frac{60}{3} = 20.0 \text{ units}$$
$$\text{Suggested Restock} = \max\left(0, \lceil 20.0 + 5 - 12 \rceil\right) = \max(0, 13) = 13 \text{ units}$$
$$\text{High Demand Flag} = 20.0 > 12 \implies \mathbf{TRUE}$$

### Handling Known Zero vs. Missing Data
- **Scenario A (Known Zero):** If the department was closed in September (vacation) and the administrator explicitly recorded 0 units consumed, September is covered with $Q = 0$. The 3-month average calculation proceeds normally.
- **Scenario B (Missing Data):** If no record exists for September, September has **no coverage**. StockWise marks the prediction as `INSUFFICIENT_HISTORY` and refuses to guess or silently assume 0 units.

---

## 10. Team Member Responsibilities & Git Branches

Each team member has dedicated ownership of specific components, matching the team branch layout:

```
                  +--------------------------------+
                  |         main (Stable)          |
                  +--------------------------------+
                    /          |           |         \
                   /           |           |          \
     harshita-prediction  janvi-database  anmol-inventory  sidak-demand
```

### Member 1: Harshita
- **Branch:** `harshita-prediction`
- **Assigned Files:**
  - `src/com/stockwise/model/Prediction.java`
  - `src/com/stockwise/model/HistoricalDemand.java`
  - `src/com/stockwise/model/PredictionStatus.java`
  - `src/com/stockwise/repository/PredictionRepository.java`
  - `src/com/stockwise/repository/InMemoryPredictionRepository.java`
  - `src/com/stockwise/repository/HistoricalDemandRepository.java`
  - `src/com/stockwise/repository/InMemoryHistoricalDemandRepository.java`
  - `src/com/stockwise/service/PredictionService.java`
  - `test/com/stockwise/PredictionServiceTest.java`

### Member 2: Janvi
- **Branch:** `janvi-database`
- **Assigned Files:**
  - `src/com/stockwise/storage/AppContext.java`
  - `src/com/stockwise/repository/*` (Interface contracts coordination)
  - `src/com/stockwise/util/IDGenerator.java`
  - `src/com/stockwise/util/ValidationUtils.java`
  - `src/com/stockwise/util/DateUtils.java`
  - `src/com/stockwise/repository/jdbc/*` (`DatabaseManager`, `Jdbc*Repository` implementations)
  - `sql/schema.sql`, `config/db.properties`, and `PROJECT_CONTRACTS.md`

### Member 3: Anmol
- **Branch:** `anmol-inventory`
- **Assigned Files:**
  - `src/com/stockwise/model/Inventory.java`
  - `src/com/stockwise/model/StockStatus.java`
  - `src/com/stockwise/model/StockHistory.java`
  - `src/com/stockwise/model/TransactionType.java`
  - `src/com/stockwise/repository/InventoryRepository.java`
  - `src/com/stockwise/repository/InMemoryInventoryRepository.java`
  - `src/com/stockwise/repository/StockHistoryRepository.java`
  - `src/com/stockwise/repository/InMemoryStockHistoryRepository.java`
  - `src/com/stockwise/service/InventoryService.java`
  - `src/com/stockwise/service/StockAlertService.java`
  - `test/com/stockwise/InventoryServiceTest.java`
  - `test/com/stockwise/StockHistoryTest.java`

### Member 4: Sidak
- **Branch:** `sidak-demand`
- **Assigned Files:**
  - `src/com/stockwise/model/Student.java`
  - `src/com/stockwise/model/DemandRecord.java`
  - `src/com/stockwise/model/DemandStatus.java`
  - `src/com/stockwise/repository/StudentRepository.java`
  - `src/com/stockwise/repository/InMemoryStudentRepository.java`
  - `src/com/stockwise/repository/DemandRepository.java`
  - `src/com/stockwise/repository/InMemoryDemandRepository.java`
  - `src/com/stockwise/service/StudentService.java`
  - `src/com/stockwise/service/DemandService.java`
  - `test/com/stockwise/StudentServiceTest.java`
  - `test/com/stockwise/DemandServiceTest.java`

---

## 11. GitHub Collaboration Workflow

To maintain clean code and avoid merge conflicts, team members must adhere to this Git feature branch workflow:

1. **Pull Latest Main:**
   ```bash
   git checkout main
   git pull origin main
   ```
2. **Switch to Assigned Branch:**
   ```bash
   # Example for Harshita:
   git checkout harshita-prediction
   git merge main
   ```
3. **Make and Verify Changes:**
   Edit the assigned Java files, compile with `./compile.sh`, and run tests with `./test.sh`.
4. **Stage and Commit Clean Code:**
   ```bash
   git status
   git add src/com/stockwise/service/PredictionService.java
   git commit -m "feat(prediction): implement 3-month moving average with coverage check"
   ```
5. **Push Assigned Branch to GitHub:**
   ```bash
   git push origin harshita-prediction
   ```
6. **Open Pull Request (PR):**
   Navigate to the GitHub repository and open a Pull Request from `harshita-prediction` into `main`.
7. **Peer Review & Verification:**
   At least one team member reviews the PR, runs `./test.sh` to confirm all 36 tests pass, and merges into `main`.

---

## 12. Compilation and Execution Instructions

### Prerequisites
- JDK 17 or newer installed. Check with:
  ```bash
  java -version
  javac -version
  ```

### Option A: Using Helper Scripts (Fastest & Recommended)
```bash
# 1. Compile the application and test suites (automatically loads any lib/*.jar)
./compile.sh

# 2. Run both the interactive Console UI and Embedded Web Frontend (http://localhost:8080)
./run.sh

# 3. Run only the Web Frontend server (no interactive console prompt)
./run.sh --web-only

# 4. Run the automated test suite (36 tests)
./test.sh
```

### Option B: Using Standard JDK Commands Directly
```bash
# Compile everything into bin/ directory:
javac --release 17 -cp "bin:lib/*" -d bin $(find src test -name "*.java")

# Run the console + web application:
java -cp "bin:lib/*" com.stockwise.Main

# Run in web-only mode:
java -cp "bin:lib/*" com.stockwise.Main --web-only

# Run the automated unit tests:
java -cp "bin:lib/*" com.stockwise.TestRunner
```

### Option C: Enabling Live JDBC Database Persistence (Zero-Maven)
1. Download `sqlite-jdbc-<version>.jar` or `mysql-connector-j-<version>.jar` and place it in `lib/`.
2. Update `config/db.properties` (`db.mode=auto` or `jdbc`, plus driver, URL, username, password).
3. Run `./compile.sh` and `./run.sh`. Tables are created automatically from `sql/schema.sql`.

---

## 13. Sample Console Walkthrough

When you start StockWise (`./run.sh`), the main menu appears:

```
====================================================
                     STOCKWISE
          SMART INVENTORY. SMARTER DECISIONS.
====================================================
                     MAIN MENU
----------------------------------------------------
  1. Inventory Management
  2. Student Management
  3. Demand Management
  4. Stock History
  5. Demand Prediction
  6. Stock Alerts
  7. Dashboard and Reports
  8. File Export/Import & System Status
  9. Exit
====================================================
Enter your choice (1-9):
```

### Example: Running a Demand Prediction
Selecting `5` (Demand Prediction) -> `1` (Predict Demand for an Item) -> Enter `ITM-1002` (Breadboard):

```
+---------------------------------------------------------------------------------+
| DEMAND PREDICTION & RESTOCKING REPORT                                            |
+---------------------------------------------------------------------------------+
| Item:                 Breadboard 830-Point (ITM-1002)                           |
| Target Forecast:      Dec 2026                                                  |
| Data Coverage Status: Sufficient History                                        |
+---------------------------------------------------------------------------------+
| 3-MONTH HISTORICAL BASELINE EVALUATION:                                         |
|   Month 1 (Sep 2026): 20 units [Historical Record]                              |
|   Month 2 (Oct 2026): 25 units [Historical Record]                              |
|   Month 3 (Nov 2026): 30 units [Historical Record]                              |
+---------------------------------------------------------------------------------+
| Predicted Demand:     25.00                                                     |
| Available Stock:      8                                                         |
| Safety Stock (Min):   15                                                        |
| High Demand Warning:  YES (Predicted Demand > Current Stock)                    |
| Suggested Restock:    32 units [MAX(0, ceil(Pred + Min - Stock))]               |
+---------------------------------------------------------------------------------+
| Algorithm Explanation:                                                          |
| SUFFICIENT HISTORY: Average of [Sep 2026: 20, Oct 2026: 25, Nov 2026: 30] =     |
| 25.00 units. Safety Stock: 15, Available: 8 -> Suggested Restock: 32 units.     |
+---------------------------------------------------------------------------------+
```

---

## 14. Automated Test Suite & Viva Verification

StockWise includes **36 automated unit & integration tests** across 7 test suites, built using pure Java 17 features without JUnit or third-party test libraries.

Run the test suite:
```bash
./test.sh
```

### Test Suites Covered (`TestRunner.java`)
1. `InventoryServiceTest` (7 tests) — SKU CRUD, stock status calculation, negative quantity guards, safe deletion.
2. `StudentServiceTest` (7 tests) — Student registration, duplicate ID/roll checks, regex validation, safe deletion.
3. `DemandServiceTest` (5 tests) — Request submission, atomic stock deduction, duplicate/insufficient stock prevention, rejection.
4. `StockHistoryTest` (3 tests) — Audit log creation for additions, issuances, and non-mutating historical entries.
5. `PredictionServiceTest` (6 tests) — 3-month moving average math, explicit zero vs. missing coverage, `PENDING`/`REJECTED` exclusion.
6. `FileAndStreamTest` (4 tests) — CSV export, `StreamTokenizer` quoted-field import, binary audit snapshots, `RepositoryPager`, 2D `int[][]` consumption matrix.
7. `ConcurrencyAndJdbcTest` (4 tests) — `AlertMonitorDaemon` lifecycle & `notifyAll()`, `DemandQueueProcessor` producer-consumer queue, `DatabaseManager` fallback, `JsonUtil` & embedded `StockWiseWebServer` REST endpoint.

---

## 15. Current Scope & Operational Notes

1. **Default Fallback Without Driver JAR:** Out of the box, `lib/` contains no external JDBC `.jar`, so `DatabaseManager` runs in `In-Memory Fallback` mode until you drop a MySQL or SQLite driver JAR into `lib/`.
2. **Local Single-Machine Web Server:** `StockWiseWebServer` binds to `127.0.0.1` (`localhost`) for local academic demonstration and evaluation without authentication.
3. **Fixed 3-Month Window:** The moving average algorithm evaluates strictly the previous 3 completed calendar months for explainability and deterministic auditability.

---

## 16. Future Scope

1. **Role-Based Authentication (RBAC):** Separate Student and Administrator logins with hashed passwords for both the Console and Web Dashboard.
2. **Extended Forecasting Models:** Add configurable seasonal windows (e.g., 6-month / 12-month weighted moving average) alongside the 3-month baseline.
3. **Barcode / QR Code Scanning:** Integrate camera or handheld USB barcode scanners for rapid check-out of lab component boxes.
4. **Automated Purchase Orders:** Generate PDF purchase requisitions when suggested restock thresholds are breached.
