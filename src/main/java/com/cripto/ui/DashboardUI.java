package com.cripto.ui;

import com.cripto.model.CryptoPrice;
import com.cripto.repository.PostgresRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DashboardUI extends JFrame {

    private final DefaultTableModel priceTableModel;
    private final DefaultListModel<String> alertListModel;
    private final Map<String, Integer> symbolRowMap = new ConcurrentHashMap<>();
    private final JLabel statusLabel;
    private final JLabel connectedLabel;

    public DashboardUI() {
        super("🚀 Cripto-Stream Sentinel");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 650);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(18, 18, 30));

        // ── Header ──
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(25, 25, 45));
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel title = new JLabel("⚡ CRIPTO-STREAM SENTINEL");
        title.setFont(new Font("Monospaced", Font.BOLD, 22));
        title.setForeground(new Color(0, 230, 180));

        connectedLabel = new JLabel("● CONECTANDO...");
        connectedLabel.setFont(new Font("Monospaced", Font.BOLD, 13));
        connectedLabel.setForeground(Color.YELLOW);

        header.add(title, BorderLayout.WEST);
        header.add(connectedLabel, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ── Tabla de precios ──
        String[] columns = {"Moneda", "Precio (USD)", "Cambio 24h", "Estado"};
        priceTableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable priceTable = new JTable(priceTableModel);
        priceTable.setBackground(new Color(28, 28, 48));
        priceTable.setForeground(Color.WHITE);
        priceTable.setFont(new Font("Monospaced", Font.PLAIN, 14));
        priceTable.setRowHeight(30);
        priceTable.getTableHeader().setBackground(new Color(40, 40, 70));
        priceTable.getTableHeader().setForeground(new Color(0, 230, 180));
        priceTable.getTableHeader().setFont(new Font("Monospaced", Font.BOLD, 13));
        priceTable.setShowGrid(false);
        priceTable.setIntercellSpacing(new Dimension(0, 2));

        // Colores por cambio
        priceTable.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                                                           boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                setHorizontalAlignment(CENTER);
                setBackground(new Color(28, 28, 48));
                try {
                    String s = val.toString().replace("%", "").replace("+", "").trim();
                    double v = Double.parseDouble(s);
                    setForeground(v >= 0 ? new Color(0, 230, 100) : new Color(255, 80, 80));
                } catch (Exception e) {
                    setForeground(Color.WHITE);
                }
                return this;
            }
        });

        // Centrar columnas
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(JLabel.CENTER);
        center.setBackground(new Color(28, 28, 48));
        center.setForeground(Color.WHITE);
        for (int i = 0; i < 4; i++) {
            if (i != 2) priceTable.getColumnModel().getColumn(i).setCellRenderer(center);
        }

        JScrollPane tableScroll = new JScrollPane(priceTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0, 230, 180), 1),
                "  📊 Precios en Tiempo Real  ",
                0, 0,
                new Font("Monospaced", Font.BOLD, 12),
                new Color(0, 230, 180)
        ));
        tableScroll.setBackground(new Color(18, 18, 30));
        tableScroll.getViewport().setBackground(new Color(28, 28, 48));

        // ── Panel de alertas ──
        alertListModel = new DefaultListModel<>();
        JList<String> alertList = new JList<>(alertListModel);
        alertList.setBackground(new Color(28, 28, 48));
        alertList.setForeground(new Color(255, 200, 80));
        alertList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        alertList.setSelectionBackground(new Color(50, 50, 80));

        JScrollPane alertScroll = new JScrollPane(alertList);
        alertScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(255, 200, 80), 1),
                "  🔔 Alertas  ",
                0, 0,
                new Font("Monospaced", Font.BOLD, 12),
                new Color(255, 200, 80)
        ));
        alertScroll.setPreferredSize(new Dimension(320, 0));

        // ── Split panel ──
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, alertScroll);
        split.setDividerLocation(660);
        split.setBackground(new Color(18, 18, 30));
        split.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        add(split, BorderLayout.CENTER);

        // ── Status bar ──
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(new Color(25, 25, 45));
        statusBar.setBorder(BorderFactory.createEmptyBorder(6, 20, 6, 20));

        statusLabel = new JLabel("Iniciando...");
        statusLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        statusLabel.setForeground(new Color(150, 150, 180));

        JLabel binanceLabel = new JLabel("Fuente: Binance WebSocket");
        binanceLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        binanceLabel.setForeground(new Color(100, 100, 140));

        statusBar.add(statusLabel, BorderLayout.WEST);
        statusBar.add(binanceLabel, BorderLayout.EAST);
        add(statusBar, BorderLayout.SOUTH);

        // Cargar alertas previas de PostgreSQL
        loadPreviousAlerts();
    }

    // Actualiza o agrega una fila en la tabla (thread-safe)
    public void updatePrice(CryptoPrice cp) {
        SwingUtilities.invokeLater(() -> {
            String symbol = cp.getSymbol();
            double change = cp.getPriceChangePercent();
            String changeStr = String.format("%s%.2f%%", change >= 0 ? "+" : "", change);
            String estado = Math.abs(change) >= 3.0 ? "⚠ ALERTA" : "✓ Normal";

            if (symbolRowMap.containsKey(symbol)) {
                int row = symbolRowMap.get(symbol);
                priceTableModel.setValueAt(symbol, row, 0);
                priceTableModel.setValueAt(String.format("$%,.2f", cp.getPrice()), row, 1);
                priceTableModel.setValueAt(changeStr, row, 2);
                priceTableModel.setValueAt(estado, row, 3);
            } else {
                priceTableModel.addRow(new Object[]{
                        symbol,
                        String.format("$%,.2f", cp.getPrice()),
                        changeStr,
                        estado
                });
                symbolRowMap.put(symbol, priceTableModel.getRowCount() - 1);
            }
            statusLabel.setText("Último update: " + symbol + " @ $" + String.format("%,.2f", cp.getPrice()));
        });
    }

    // Agrega alerta al panel (thread-safe)
    public void addAlert(String alert) {
        SwingUtilities.invokeLater(() -> {
            alertListModel.add(0, "🔔 " + alert);
            if (alertListModel.size() > 50) alertListModel.remove(alertListModel.size() - 1);
        });
    }

    public void setConnected(boolean connected) {
        SwingUtilities.invokeLater(() -> {
            if (connected) {
                connectedLabel.setText("● EN VIVO");
                connectedLabel.setForeground(new Color(0, 230, 100));
            } else {
                connectedLabel.setText("● DESCONECTADO");
                connectedLabel.setForeground(new Color(255, 80, 80));
            }
        });
    }

    private void loadPreviousAlerts() {
        List<String> previous = PostgresRepository.getRecentAlerts(20);
        for (String a : previous) alertListModel.addElement("📁 " + a);
    }
}