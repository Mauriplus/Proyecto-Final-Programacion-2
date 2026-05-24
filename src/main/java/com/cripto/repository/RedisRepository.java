package com.cripto.repository;

import com.cripto.model.CryptoPrice;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

public class RedisRepository {

    private static final JedisPool pool = new JedisPool(
            new JedisPoolConfig(), "localhost", 6379
    );

    // Guarda el último precio de una moneda
    public static void savePrice(CryptoPrice cp) {
        try (Jedis jedis = pool.getResource()) {
            String key = "price:" + cp.getSymbol();
            String value = String.format("%.2f|%.2f|%s",
                    cp.getPrice(),
                    cp.getPriceChangePercent(),
                    cp.getTimestamp().toString()
            );
            jedis.set(key, value);
            // Historial de últimos 100 precios por moneda
            jedis.lpush("history:" + cp.getSymbol(), value);
            jedis.ltrim("history:" + cp.getSymbol(), 0, 99);
        }
    }

    // Obtiene el último precio guardado
    public static String getLastPrice(String symbol) {
        try (Jedis jedis = pool.getResource()) {
            return jedis.get("price:" + symbol);
        }
    }

    public static void close() {
        pool.close();
    }
}