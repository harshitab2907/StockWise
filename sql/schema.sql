-- =============================================================================
-- StockWise — Student Inventory Demand Predictor
-- Relational Database Schema (Compatible with MySQL 8.x and SQLite 3)
-- Course: Programming in Java (25CSE0202) — Project Milestone
-- =============================================================================

CREATE TABLE IF NOT EXISTS inventory (
    item_id            VARCHAR(64)  PRIMARY KEY,
    item_name          VARCHAR(150) NOT NULL,
    category           VARCHAR(80)  NOT NULL DEFAULT 'General',
    description        VARCHAR(500) NOT NULL DEFAULT '',
    available_quantity INT          NOT NULL CHECK (available_quantity >= 0),
    price              DOUBLE       NOT NULL CHECK (price >= 0),
    minimum_stock      INT          NOT NULL CHECK (minimum_stock >= 0),
    date_added         VARCHAR(20)  NOT NULL
);

CREATE TABLE IF NOT EXISTS students (
    student_id   VARCHAR(64)  PRIMARY KEY,
    student_name VARCHAR(150) NOT NULL,
    roll_number  VARCHAR(64)  NOT NULL UNIQUE,
    department   VARCHAR(100) NOT NULL DEFAULT 'General',
    email        VARCHAR(150) NOT NULL,
    phone_number VARCHAR(32)  NOT NULL
);

CREATE TABLE IF NOT EXISTS demand_records (
    demand_id          VARCHAR(64)  PRIMARY KEY,
    student_id         VARCHAR(64)  NOT NULL,
    item_id            VARCHAR(64)  NOT NULL,
    requested_quantity INT          NOT NULL CHECK (requested_quantity > 0),
    request_date       VARCHAR(20)  NOT NULL,
    status             VARCHAR(24)  NOT NULL,
    remarks            VARCHAR(500) NOT NULL DEFAULT '',
    FOREIGN KEY (student_id) REFERENCES students(student_id),
    FOREIGN KEY (item_id)    REFERENCES inventory(item_id)
);

CREATE TABLE IF NOT EXISTS stock_history (
    history_id       VARCHAR(64)  PRIMARY KEY,
    item_id          VARCHAR(64)  NOT NULL,
    transaction_type VARCHAR(32)  NOT NULL,
    quantity_changed INT          NOT NULL,
    transaction_date VARCHAR(20)  NOT NULL,
    remarks          VARCHAR(500) NOT NULL DEFAULT '',
    FOREIGN KEY (item_id) REFERENCES inventory(item_id)
);

CREATE TABLE IF NOT EXISTS historical_demands (
    id                VARCHAR(64)  PRIMARY KEY,
    item_id           VARCHAR(64)  NOT NULL,
    demand_year_month VARCHAR(10)  NOT NULL,
    consumed_quantity INT          NOT NULL CHECK (consumed_quantity >= 0),
    remarks           VARCHAR(500) NOT NULL DEFAULT '',
    UNIQUE (item_id, demand_year_month),
    FOREIGN KEY (item_id) REFERENCES inventory(item_id)
);

CREATE TABLE IF NOT EXISTS predictions (
    prediction_id              VARCHAR(64)  PRIMARY KEY,
    item_id                    VARCHAR(64)  NOT NULL,
    target_year_month          VARCHAR(10)  NOT NULL,
    predicted_demand           DOUBLE       NOT NULL,
    actual_demand              INT          NULL,
    suggested_restock_quantity INT          NOT NULL,
    prediction_date            VARCHAR(20)  NOT NULL,
    status                     VARCHAR(32)  NOT NULL,
    high_demand                INT          NOT NULL DEFAULT 0,
    reference_months_data      TEXT         NOT NULL,
    explanation                VARCHAR(600) NOT NULL DEFAULT '',
    FOREIGN KEY (item_id) REFERENCES inventory(item_id)
);

