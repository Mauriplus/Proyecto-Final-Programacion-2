package com.cripto.service;

import com.cripto.model.CryptoPrice;
import com.cripto.repository.RedisRepository;

import java.util.concurrent.*;
import java.util.function.Consumer;

public class CryptoAnalyzer {

    // Pool de hilos para procesar múltiples monedas en paralelo
    private final ExecutorService executor = Executors.newFixedThreadPool(8);
    private final AlertService alertService;

    // Callback para actualizar la UI
    private Consumer<CryptoPrice> onPriceUpdate;

    public CryptoAnalyzer(AlertService alertService) {
        this.alertService = alertService;
    }

    public void setOnPriceUpdate(Consumer<CryptoPrice> callback) {
        this.onPriceUpdate = callback;
    }

    // Procesa cada precio en paralelo sin bloquear
    public void processAsync(CryptoPrice cp) {
        CompletableFuture
                .supplyAsync(() -> analyze(cp), executor)
                .thenAcceptAsync(price -> {
                    // Guarda en Redis (NoSQL)
                    RedisRepository.savePrice(price);
                    // Dispara alerta si es necesario (Concurrente)
                    alertService.checkAndAlert(price);
                    // Notifica a la UI
                    if (onPriceUpdate != null) {
                        onPriceUpdate.accept(price);
                    }
                }, executor)
                .exceptionally(ex -> {
                    System.err.println("❌ Error procesando " + cp.getSymbol() + ": " + ex.getMessage());
                    return null;
                });
    }

    // Análisis funcional: enriquece el objeto con cálculos
    private CryptoPrice analyze(CryptoPrice cp) {
        // Aquí se pueden aplicar transformaciones funcionales
        // Por ahora retorna el precio tal cual (extensible)
        return cp;
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
        }
    }
}