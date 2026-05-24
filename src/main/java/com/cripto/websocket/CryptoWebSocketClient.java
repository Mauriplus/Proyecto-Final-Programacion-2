package com.cripto.websocket;

import com.cripto.model.CryptoPrice;
import com.cripto.service.CryptoAnalyzer;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;

public class CryptoWebSocketClient extends WebSocketClient {

    private final CryptoAnalyzer analyzer;

    public CryptoWebSocketClient(String url, CryptoAnalyzer analyzer) throws Exception {
        super(new URI(url));
        this.analyzer = analyzer;
    }

    @Override
    public void onOpen(ServerHandshake handshake) {
        System.out.println("✅ WebSocket conectado a Binance");
    }

    @Override
    public void onMessage(String message) {
        try {
            JsonObject json = JsonParser.parseString(message).getAsJsonObject();

            // Binance envía array de tickers
            if (json.has("data")) {
                JsonObject data = json.getAsJsonObject("data");
                String symbol = data.get("s").getAsString(); // ej: BTCUSDT
                double price = Double.parseDouble(data.get("c").getAsString());
                double changePercent = Double.parseDouble(data.get("P").getAsString());

                CryptoPrice cp = new CryptoPrice(symbol, price, changePercent);
                // Procesamiento paralelo — no bloquea el hilo del WebSocket
                analyzer.processAsync(cp);
            }
        } catch (Exception e) {
            System.err.println("❌ Error parseando mensaje: " + e.getMessage());
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        System.out.println("⚠️ WebSocket cerrado: " + reason);
    }

    @Override
    public void onError(Exception ex) {
        System.err.println("❌ Error WebSocket: " + ex.getMessage());
    }
}