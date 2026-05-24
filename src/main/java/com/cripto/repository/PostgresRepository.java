package com.cripto.repository;

import com.cripto.model.CryptoPrice;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PostgresRepository {

    private static final HikariDataSource ds;

    static {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://localhost:5432/criptodb");
        config.setUsername("cripto");
        config.setPassword("cripto123");
        config.setMaximumPoolSize(10);
        ds = new HikariDataSource(config);
        initTable();
    }

    // Crea la tabla si no existe
    private static void initTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS price_alerts (
                id SERIAL PRIMARY KEY,
                symbol VARCHAR(20) NOT NULL,
                price DOUBLE PRECISION NOT NULL,
                change_percent DOUBLE PRECISION NOT NULL,
                alert_message VARCHAR(255),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            );
            CREATE TABLE IF NOT EXISTS users (
                id SERIAL PRIMARY KEY,
                username VARCHAR(50) UNIQUE NOT NULL,
                email VARCHAR(100),
                alert_threshold DOUBLE PRECISION DEFAULT 5.0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            );
            """;
        try (Connection conn = ds.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            insertDefaultUser(conn);
            System.out.println("✅ Tablas PostgreSQL listas");
        } catch (SQLException e) {
            System.err.println("❌ Error iniciando PostgreSQL: " + e.getMessage());
        }
    }

    private static void insertDefaultUser(Connection conn) throws SQLException {
        String check = "SELECT COUNT(*) FROM users WHERE username = 'admin'";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(check)) {
            rs.next();
            if (rs.getInt(1) == 0) {
                conn.createStatement().execute(
                        "INSERT INTO users(username, email, alert_threshold) " +
                                "VALUES('admin', 'admin@cripto.com', 5.0)"
                );
            }
        }
    }

    // Guarda una alerta cuando el cambio supera el umbral
    public static void saveAlert(CryptoPrice cp, String message) {
        String sql = "INSERT INTO price_alerts(symbol, price, change_percent, alert_message) VALUES(?,?,?,?)";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cp.getSymbol());
            ps.setDouble(2, cp.getPrice());
            ps.setDouble(3, cp.getPriceChangePercent());
            ps.setString(4, message);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("❌ Error guardando alerta: " + e.getMessage());
        }
    }

    // Obtiene las últimas alertas
    public static List<String> getRecentAlerts(int limit) {
        List<String> alerts = new ArrayList<>();
        String sql = "SELECT symbol, price, alert_message, created_at FROM price_alerts ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                alerts.add(String.format("[%s] $%.2f - %s",
                        rs.getString("symbol"),
                        rs.getDouble("price"),
                        rs.getString("alert_message")
                ));
            }
        } catch (SQLException e) {
            System.err.println("❌ Error obteniendo alertas: " + e.getMessage());
        }
        return alerts;
    }

    public static void close() {
        ds.close();
    }
}