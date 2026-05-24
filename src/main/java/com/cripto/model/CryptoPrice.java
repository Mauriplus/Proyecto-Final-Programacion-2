package com.cripto.model;

import java.time.LocalDateTime;

public class CryptoPrice {
    private String symbol;
    private double price;
    private double priceChangePercent;
    private LocalDateTime timestamp;

    public CryptoPrice(String symbol, double price, double priceChangePercent) {
        this.symbol = symbol;
        this.price = price;
        this.priceChangePercent = priceChangePercent;
        this.timestamp = LocalDateTime.now();
    }

    public String getSymbol() { return symbol; }
    public double getPrice() { return price; }
    public double getPriceChangePercent() { return priceChangePercent; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("[%s] $%.2f (%.2f%%)", symbol, price, priceChangePercent);
    }
}