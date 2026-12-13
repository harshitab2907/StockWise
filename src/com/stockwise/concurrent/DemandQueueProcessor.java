package com.stockwise.concurrent;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Producer-Consumer background queue demonstrating guarded blocks,
 * synchronized monitor usage, wait(), notifyAll(), and join() coordination.
 */
public class DemandQueueProcessor implements Runnable {

    public static class NotificationEvent {
        public final String eventType;
        public final String message;
        public final String timestamp;

        public NotificationEvent(String eventType, String message) {
            this.eventType = eventType;
            this.message = message;
            this.timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        }
    }

    private final Queue<NotificationEvent> queue = new LinkedList<>();
    private final List<String> processedLog = new ArrayList<>();
    private final int maxCapacity;
    private volatile boolean active = false;
    private Thread consumerThread;

    public DemandQueueProcessor(int maxCapacity) {
        this.maxCapacity = Math.max(4, maxCapacity);
    }

    public synchronized void start() {
        if (active) return;
        active = true;
        consumerThread = new Thread(this, "StockWise-EventConsumer");
        consumerThread.setDaemon(true);
        consumerThread.start();
    }

    /**
     * Producer method: enqueues an event, waiting if queue is full, and notifies consumer.
     */
    public void publish(String eventType, String message) {
        synchronized (queue) {
            while (queue.size() >= maxCapacity && active) {
                try {
                    queue.wait(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            queue.offer(new NotificationEvent(eventType, message));
            queue.notifyAll();
        }
    }

    @Override
    public void run() {
        while (active || !isQueueEmpty()) {
            NotificationEvent event;
            synchronized (queue) {
                while (queue.isEmpty() && active) {
                    try {
                        queue.wait(500);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                event = queue.poll();
                queue.notifyAll();
            }
            if (event != null) {
                synchronized (processedLog) {
                    processedLog.add("[" + event.timestamp + "] " + event.eventType + ": " + event.message);
                    if (processedLog.size() > 50) {
                        processedLog.remove(0);
                    }
                }
            }
        }
    }

    private boolean isQueueEmpty() {
        synchronized (queue) {
            return queue.isEmpty();
        }
    }

    public void shutdownAndAwait(long timeoutMillis) {
        active = false;
        synchronized (queue) {
            queue.notifyAll();
        }
        if (consumerThread != null) {
            try {
                consumerThread.join(timeoutMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public List<String> getProcessedLog() {
        synchronized (processedLog) {
            return Collections.unmodifiableList(new ArrayList<>(processedLog));
        }
    }
}

