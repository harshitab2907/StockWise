package com.stockwise;

import com.stockwise.storage.AppContext;
import com.stockwise.ui.ConsoleInput;
import com.stockwise.ui.ConsoleMenu;
import com.stockwise.web.StockWiseWebServer;

import java.io.IOException;
import java.util.Arrays;

public class Main {

    public static void main(String[] args) {
        boolean webOnly = Arrays.asList(args).contains("--web-only");

        System.out.println("Initializing StockWise System...");

        AppContext context = new AppContext();
        System.out.println("  Persistence Engine : " + context.getDatabaseManager().getStatusMessage());

        context.seedInitialData();

        context.startBackgroundWorkers();
        System.out.println("  Background Monitor : Active (Daemon Thread + Producer-Consumer Queue)");

        StockWiseWebServer webServer = null;
        if (context.getDatabaseManager().isWebEnabled()) {
            int basePort = context.getDatabaseManager().getWebPort();
            for (int candidate = basePort; candidate <= basePort + 10; candidate++) {
                try {
                    StockWiseWebServer ws = new StockWiseWebServer(context, candidate);
                    ws.start();
                    webServer = ws;
                    System.out.println("  Web Frontend URL   : http://localhost:" + webServer.getPort());
                    break;
                } catch (IOException e) {
                    if (candidate == basePort + 10) {
                        System.out.println("  [WARN] Could not start web server on ports " + basePort + "-" + candidate + ": " + e.getMessage());
                    }
                }
            }
        }

        final StockWiseWebServer serverRef = webServer;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (serverRef != null) serverRef.stop();
            context.stopBackgroundWorkers();
        }, "StockWise-Shutdown"));

        if (webOnly) {
            System.out.println("StockWise running in --web-only mode. Press Ctrl+C to stop.");
            try {
                Thread.currentThread().join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } else {
            ConsoleInput input = new ConsoleInput();
            ConsoleMenu menu = new ConsoleMenu(context, input);
            menu.start();

            if (webServer != null) {
                webServer.stop();
            }
            context.stopBackgroundWorkers();
        }
    }
}
