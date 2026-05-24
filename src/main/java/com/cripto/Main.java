package com.cripto;

import com.cripto.service.AlertService;
import com.cripto.service.CryptoAnalyzer;
import com.cripto.ui.DashboardUI;
import com.cripto.websocket.CryptoWebSocketClient;

import javax.swing.*;

public class Main {

    // Monedas a monitorear
    private static final String[] SYMBOLS = {
            "btcusdt", "ethusdt", "bnbusdt", "solusdt",
            "xrpusdt", "adausdt", "dogeusdt", "maticusdt"
    };

    public static void main(String[] args) {
        // 1. Lanzar UI en el hilo de Swing
        DashboardUI dashboard = new DashboardUI();
        SwingUtilities.invokeLater(() -> dashboard.setVisible(true));

        // 2. Servicios
        AlertService alertService = new AlertService();
        CryptoAnalyzer analyzer = new CryptoAnalyzer(alertService);

        // 3. Conectar callbacks a la UI
        analyzer.setOnPriceUpdate(dashboard::updatePrice);
        alertService.setOnAlert(dashboard::addAlert);

        // 4. Construir URL de Binance WebSocket (multi-stream)
        String streams = String.join("/",
                java.util.Arrays.stream(SYMBOLS)
                        .map(s -> s + "@ticker")
                        .toArray(String[]::new)
        );
        String url = "wss://stream.binance.com:9443/stream?streams=" + streams;

        // 5. Conectar WebSocket con reconexión automática
        connectWithRetry(url, analyzer, dashboard);

        // 6. Shutdown hook para cerrar limpiamente
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("⛔ Cerrando aplicación...");
            analyzer.shutdown();
            alertService.shutdown();
        }));
    }

    private static void connectWithRetry(String url, CryptoAnalyzer analyzer, DashboardUI dashboard) {
        new Thread(() -> {
            int intentos = 0;
            while (true) {
                try {
                    intentos++;
                    System.out.println("🔌 Conectando a Binance... (intento " + intentos + ")");
                    CryptoWebSocketClient client = new CryptoWebSocketClient(url, analyzer);
                    client.connectBlocking();
                    dashboard.setConnected(true);

                    // Espera mientras la conexión esté activa
                    while (client.isOpen()) {
                        Thread.sleep(1000);
                    }

                    dashboard.setConnected(false);
                    System.out.println("⚠️ Conexión perdida, reconectando en 5s...");
                    Thread.sleep(5000);

                } catch (Exception e) {
                    System.err.println("❌ Error de conexión: " + e.getMessage());
                    dashboard.setConnected(false);
                    try { Thread.sleep(5000); } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }, "websocket-reconnect-thread").start();
    }
}