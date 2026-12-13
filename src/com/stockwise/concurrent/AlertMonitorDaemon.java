package com.stockwise.concurrent;

import com.stockwise.service.StockAlertService;
import com.stockwise.service.StockAlertService.StockAlertItem;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Background daemon monitor demonstrating Java Multithreading:
 * Runnable, Thread lifecycle, setDaemon(true), priority, synchronized guarded blocks,
 * wait()/notifyAll(), and clean interrupt() shutdown.
 */
public class AlertMonitorDaemon implements Runnable {

    private final StockAlertService stockAlertService;
    private final long intervalMillis;
    private final Object monitorLock = new Object();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger scanCount = new AtomicInteger(0);
    private volatile boolean scanRequested = false;
    private volatile String lastScanTimestamp = "Pending";
    private volatile List<StockAlertItem> latestAlerts = Collections.emptyList();

    private Thread workerThread;

    public AlertMonitorDaemon(StockAlertService stockAlertService, long intervalMillis) {
        this.stockAlertService = stockAlertService;
        this.intervalMillis = Math.max(500L, intervalMillis);
    }

    public synchronized void start() {
        if (running.get()) {
            return;
        }
        running.set(true);
        workerThread = new Thread(this, "StockWise-AlertMonitor");
        workerThread.setDaemon(true);
        workerThread.setPriority(Thread.NORM_PRIORITY - 1);
        workerThread.start();
    }

    @Override
    public void run() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            performScan();
            synchronized (monitorLock) {
                if (!running.get()) {
                    break;
                }
                if (!scanRequested) {
                    try {
                        monitorLock.wait(intervalMillis);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                scanRequested = false;
            }
        }
        running.set(false);
    }

    private void performScan() {
        try {
            List<StockAlertItem> alerts = stockAlertService.generateAllAlerts();
            this.latestAlerts = Collections.unmodifiableList(alerts);
            this.scanCount.incrementAndGet();
            this.lastScanTimestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception ignored) {
            // Keep daemon resilient against transient state changes
        }
    }

    /**
     * Wakes the sleeping daemon thread immediately using notifyAll().
     */
    public void triggerImmediateScan() {
        synchronized (monitorLock) {
            scanRequested = true;
            monitorLock.notifyAll();
        }
    }

    public void stop() {
        running.set(false);
        synchronized (monitorLock) {
            monitorLock.notifyAll();
        }
        if (workerThread != null) {
            workerThread.interrupt();
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    public int getScanCount() {
        return scanCount.get();
    }

    public String getLastScanTimestamp() {
        return lastScanTimestamp;
    }

    public List<StockAlertItem> getLatestAlerts() {
        return latestAlerts;
    }

    public String getThreadState() {
        return workerThread != null ? workerThread.getState().name() : "NEW";
    }
}

