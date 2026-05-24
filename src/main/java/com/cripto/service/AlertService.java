package com.cripto.service;

import com.cripto.model.CryptoPrice;
import com.cripto.repository.PostgresRepository;

import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class AlertService {

    // Cola concurrente de alertas
    private final BlockingQueue<String> alertQueue = new LinkedBlockingQueue<>();
    private final ExecutorService alertExecutor = Executors.newSingleThreadExecutor();
    private final double ALERT_THRESHOLD = 3.0;

    // Cooldown por moneda para evitar alertas duplicadas
    private final Map<String, Long> lastAlertTime = new ConcurrentHashMap<>();
    private static final long COOLDOWN_MS = 60_000; // 1 minuto entre alertas

    // Callback para mostrar alertas en la UI
    private Consumer<String> onAlert;

    public AlertService() {
        startAlertProcessor();
    }

    public void setOnAlert(Consumer<String> callback) {
        this.onAlert = callback;
    }

    // Hilo dedicado que procesa alertas de la cola (Concurrencia)
    private void startAlertProcessor() {
        alertExecutor.submit(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    String alert = alertQueue.take(); // bloquea hasta que hay alerta
                    if (onAlert != null) {
                        onAlert.accept(alert);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
    }

    // Verifica si el cambio supera el umbral y dispara alerta
    public void checkAndAlert(CryptoPrice cp) {
        double change = Math.abs(cp.getPriceChangePercent());
        if (change >= ALERT_THRESHOLD) {
            long now = System.currentTimeMillis();
            long last = lastAlertTime.getOrDefault(cp.getSymbol(), 0L);

            // Solo alerta si pasó el cooldown
            if (now - last >= COOLDOWN_MS) {
                lastAlertTime.put(cp.getSymbol(), now);
                String direction = cp.getPriceChangePercent() > 0 ? "📈 SUBIÓ" : "📉 BAJÓ";
                String message = String.format("%s %s %.2f%% → $%.2f",
                        cp.getSymbol(), direction, change, cp.getPrice());
                alertQueue.offer(message);
                PostgresRepository.saveAlert(cp, message);
            }
        }
    }

    public void shutdown() {
        alertExecutor.shutdownNow();
    }
}