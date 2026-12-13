package com.stockwise.repository.jdbc;

import com.stockwise.exception.DatabaseException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Centralized JDBC Connection and Schema Manager.
 * Supports dynamic loading of JDBC driver JARs from lib/ without Maven,
 * and gracefully reports fallback status if no external driver or DB is active.
 * Assigned to: Janvi (Shared Data Architecture & JDBC)
 */
public class DatabaseManager {

    private final String mode;
    private final String driverClass;
    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final boolean webEnabled;
    private final int webPort;

    private boolean jdbcActive;
    private String statusMessage;

    /**
     * Shim allowing DriverManager (system classloader) to delegate to drivers loaded from lib/*.jar.
     */
    private static class DriverShim implements Driver {
        private final Driver delegate;

        DriverShim(Driver delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean acceptsURL(String u) throws SQLException {
            return delegate.acceptsURL(u);
        }

        @Override
        public Connection connect(String u, Properties p) throws SQLException {
            return delegate.connect(u, p);
        }

        @Override
        public int getMajorVersion() {
            return delegate.getMajorVersion();
        }

        @Override
        public int getMinorVersion() {
            return delegate.getMinorVersion();
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String u, Properties p) throws SQLException {
            return delegate.getPropertyInfo(u, p);
        }

        @Override
        public boolean jdbcCompliant() {
            return delegate.jdbcCompliant();
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            return delegate.getParentLogger();
        }
    }

    public DatabaseManager() {
        this("config/db.properties");
    }

    public DatabaseManager(String propertiesPath) {
        Properties props = loadProperties(propertiesPath);
        this.mode = props.getProperty("db.mode", "auto").trim().toLowerCase();
        this.driverClass = props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver").trim();
        this.jdbcUrl = props.getProperty("db.url", "").trim();
        this.username = props.getProperty("db.username", "").trim();
        this.password = props.getProperty("db.password", "");
        this.webEnabled = Boolean.parseBoolean(props.getProperty("web.enabled", "true").trim());
        int parsedPort = 8080;
        try {
            parsedPort = Integer.parseInt(props.getProperty("web.port", "8080").trim());
        } catch (NumberFormatException ignored) {
        }
        this.webPort = parsedPort;
        this.jdbcActive = false;
        this.statusMessage = "Not initialized";
    }

    private Properties loadProperties(String path) {
        Properties props = new Properties();
        File file = new File(path);
        if (file.exists() && file.isFile()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                props.load(fis);
            } catch (IOException ignored) {
            }
        }
        return props;
    }

    /**
     * Attempts to initialize the JDBC driver, open a connection, and ensure schema tables exist.
     * In 'auto' mode, falls back safely to In-Memory collections if driver JAR or DB is unavailable.
     */
    public synchronized boolean initialize() {
        if ("memory".equals(mode)) {
            this.jdbcActive = false;
            this.statusMessage = "In-Memory Collections (configured db.mode=memory)";
            return false;
        }

        if (jdbcUrl.isEmpty()) {
            this.jdbcActive = false;
            this.statusMessage = "In-Memory Fallback (db.url not configured)";
            return false;
        }

        try {
            prepareSqliteDirectoryIfNeeded();
            loadDriverFromLibOrClasspath();

            try (Connection conn = getConnection()) {
                initializeSchema(conn);
            }

            this.jdbcActive = true;
            this.statusMessage = "JDBC Active (" + driverClass + " -> " + maskUrl(jdbcUrl) + ")";
            return true;
        } catch (Exception e) {
            this.jdbcActive = false;
            this.statusMessage = "In-Memory Fallback (" + e.getMessage() + ")";
            if ("jdbc".equals(mode)) {
                throw new DatabaseException("Strict JDBC mode enabled but connection failed: " + e.getMessage(), e);
            }
            return false;
        }
    }

    private void prepareSqliteDirectoryIfNeeded() {
        if (jdbcUrl.startsWith("jdbc:sqlite:")) {
            String dbFilePart = jdbcUrl.substring("jdbc:sqlite:".length());
            if (!dbFilePart.equals(":memory:") && !dbFilePart.isEmpty()) {
                File f = new File(dbFilePart);
                if (f.getParentFile() != null) {
                    f.getParentFile().mkdirs();
                }
            }
        }
    }

    private void loadDriverFromLibOrClasspath() throws Exception {
        try {
            Class.forName(driverClass);
            return;
        } catch (ClassNotFoundException ignored) {
            // Try scanning lib/*.jar dynamically (no Maven required)
        }

        File libDir = new File("lib");
        if (!libDir.exists() || !libDir.isDirectory()) {
            throw new ClassNotFoundException("JDBC driver '" + driverClass + "' not found on classpath or in lib/");
        }

        File[] jars = libDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".jar"));
        if (jars == null || jars.length == 0) {
            throw new ClassNotFoundException("No JDBC driver JAR found in lib/ (place mysql-connector-j.jar or sqlite-jdbc.jar in lib/)");
        }

        List<URL> urls = new ArrayList<>();
        for (File jar : jars) {
            urls.add(jar.toURI().toURL());
        }

        URLClassLoader loader = new URLClassLoader(urls.toArray(new URL[0]), DatabaseManager.class.getClassLoader());
        Class<?> clazz = Class.forName(driverClass, true, loader);
        Driver driver = (Driver) clazz.getDeclaredConstructor().newInstance();
        DriverManager.registerDriver(new DriverShim(driver));
    }

    public Connection getConnection() throws SQLException {
        if (username.isEmpty() && password.isEmpty()) {
            return DriverManager.getConnection(jdbcUrl);
        }
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    public void initializeSchema(Connection conn) throws SQLException {
        String sqlText = readSchemaSql();
        String[] statements = sqlText.split(";");
        try (Statement stmt = conn.createStatement()) {
            if (jdbcUrl.startsWith("jdbc:sqlite:")) {
                stmt.execute("PRAGMA foreign_keys = ON");
            }
            for (String raw : statements) {
                String cleaned = stripSqlComments(raw).trim();
                if (!cleaned.isEmpty()) {
                    stmt.execute(cleaned);
                }
            }
        }
    }

    private String readSchemaSql() {
        Path schemaPath = Path.of("sql", "schema.sql");
        if (Files.exists(schemaPath)) {
            try {
                return Files.readString(schemaPath, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
            }
        }
        return DEFAULT_SCHEMA_SQL;
    }

    private String stripSqlComments(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private String maskUrl(String url) {
        int qIdx = url.indexOf('?');
        return (qIdx > 0) ? url.substring(0, qIdx) : url;
    }

    public boolean isJdbcActive() {
        return jdbcActive;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public String getMode() {
        return mode;
    }

    public String getDriverClass() {
        return driverClass;
    }

    public String getJdbcUrl() {
        return maskUrl(jdbcUrl);
    }

    public boolean isWebEnabled() {
        return webEnabled;
    }

    public int getWebPort() {
        return webPort;
    }

    private static final String DEFAULT_SCHEMA_SQL = """
            CREATE TABLE IF NOT EXISTS inventory (
                item_id VARCHAR(64) PRIMARY KEY,
                item_name VARCHAR(150) NOT NULL,
                category VARCHAR(80) NOT NULL DEFAULT 'General',
                description VARCHAR(500) NOT NULL DEFAULT '',
                available_quantity INT NOT NULL CHECK (available_quantity >= 0),
                price DOUBLE NOT NULL CHECK (price >= 0),
                minimum_stock INT NOT NULL CHECK (minimum_stock >= 0),
                date_added VARCHAR(20) NOT NULL
            );
            CREATE TABLE IF NOT EXISTS students (
                student_id VARCHAR(64) PRIMARY KEY,
                student_name VARCHAR(150) NOT NULL,
                roll_number VARCHAR(64) NOT NULL UNIQUE,
                department VARCHAR(100) NOT NULL DEFAULT 'General',
                email VARCHAR(150) NOT NULL,
                phone_number VARCHAR(32) NOT NULL
            );
            CREATE TABLE IF NOT EXISTS demand_records (
                demand_id VARCHAR(64) PRIMARY KEY,
                student_id VARCHAR(64) NOT NULL,
                item_id VARCHAR(64) NOT NULL,
                requested_quantity INT NOT NULL CHECK (requested_quantity > 0),
                request_date VARCHAR(20) NOT NULL,
                status VARCHAR(24) NOT NULL,
                remarks VARCHAR(500) NOT NULL DEFAULT '',
                FOREIGN KEY (student_id) REFERENCES students(student_id),
                FOREIGN KEY (item_id) REFERENCES inventory(item_id)
            );
            CREATE TABLE IF NOT EXISTS stock_history (
                history_id VARCHAR(64) PRIMARY KEY,
                item_id VARCHAR(64) NOT NULL,
                transaction_type VARCHAR(32) NOT NULL,
                quantity_changed INT NOT NULL,
                transaction_date VARCHAR(20) NOT NULL,
                remarks VARCHAR(500) NOT NULL DEFAULT '',
                FOREIGN KEY (item_id) REFERENCES inventory(item_id)
            );
            CREATE TABLE IF NOT EXISTS historical_demands (
                id VARCHAR(64) PRIMARY KEY,
                item_id VARCHAR(64) NOT NULL,
                demand_year_month VARCHAR(10) NOT NULL,
                consumed_quantity INT NOT NULL CHECK (consumed_quantity >= 0),
                remarks VARCHAR(500) NOT NULL DEFAULT '',
                UNIQUE (item_id, demand_year_month),
                FOREIGN KEY (item_id) REFERENCES inventory(item_id)
            );
            CREATE TABLE IF NOT EXISTS predictions (
                prediction_id VARCHAR(64) PRIMARY KEY,
                item_id VARCHAR(64) NOT NULL,
                target_year_month VARCHAR(10) NOT NULL,
                predicted_demand DOUBLE NOT NULL,
                actual_demand INT NULL,
                suggested_restock_quantity INT NOT NULL,
                prediction_date VARCHAR(20) NOT NULL,
                status VARCHAR(32) NOT NULL,
                high_demand INT NOT NULL DEFAULT 0,
                reference_months_data TEXT NOT NULL,
                explanation VARCHAR(600) NOT NULL DEFAULT '',
                FOREIGN KEY (item_id) REFERENCES inventory(item_id)
            );
            """;
}

