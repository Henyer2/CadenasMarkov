package vista;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.util.List;

public class MarkovChainView extends JFrame {
    // Paleta de colores ultra moderna (Material Design + Dracula)
    private static final Color PRIMARY = new Color(98, 114, 164);        // Azul profundo
    private static final Color SECONDARY = new Color(255, 121, 198);     // Rosa neón
    private static final Color SUCCESS = new Color(80, 250, 123);        // Verde brillante
    private static final Color DANGER = new Color(255, 85, 85);          // Rojo vivo
    private static final Color WARNING = new Color(241, 250, 140);       // Amarillo neón
    private static final Color BG_PRIMARY = new Color(40, 42, 54);       // Fondo oscuro
    private static final Color BG_SECONDARY = new Color(68, 71, 90);     // Fondo cards
    private static final Color TEXT_PRIMARY = new Color(248, 248, 242);  // Texto claro
    private static final Color TEXT_SECONDARY = new Color(139, 233, 253); // Cyan

    private JTextArea logArea;
    private JTextArea transitionMatrixArea;
    private JButton loadButton;
    private JButton manualButton;
    private JButton computeButton;
    private JTextField thresholdField;
    private JTabbedPane tabbedPane;
    private JTable iterationsTable;
    private DefaultTableModel iterationsModel;

    // PAGINACIÓN
    private int page = 0;
    private final int pageSize = 20;
    private JButton prevBtn;
    private JButton nextBtn;
    private JLabel pageLabel;
    private List<double[]> currentHistory;
    private List<Double> currentErrors;

    public MarkovChainView() {
        // Intentar usar FlatLaf si está disponible
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatDarculaLaf");
        } catch (Exception e) {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ex) {
                // noop
            }
        }

        setTitle("🎲 Sistema de Cadenas de Markov - Análisis Probabilístico");
        setSize(1300, 850);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        customizeUIDefaults();
        initComponents();
        layoutComponents();
    }

    private void customizeUIDefaults() {
        UIManager.put("Panel.background", BG_PRIMARY);
        UIManager.put("OptionPane.background", BG_PRIMARY);
        UIManager.put("Button.background", PRIMARY);
        UIManager.put("Button.foreground", TEXT_PRIMARY);
        UIManager.put("TextField.background", BG_SECONDARY);
        UIManager.put("TextField.foreground", TEXT_PRIMARY);
        UIManager.put("TextArea.background", BG_SECONDARY);
        UIManager.put("TextArea.foreground", TEXT_PRIMARY);
        UIManager.put("Table.background", BG_SECONDARY);
        UIManager.put("Table.foreground", TEXT_PRIMARY);
        UIManager.put("TableHeader.background", PRIMARY);
        UIManager.put("TableHeader.foreground", TEXT_PRIMARY);
        UIManager.put("TabbedPane.background", BG_PRIMARY);
        UIManager.put("TabbedPane.foreground", TEXT_PRIMARY);
    }

    private void initComponents() {
        loadButton = createGlassButton("📂 CARGAR ARCHIVO", PRIMARY, new Color(120, 144, 194));
        manualButton = createGlassButton("✏️ INGRESO MANUAL", SECONDARY, new Color(255, 151, 218));
        computeButton = createGlassButton("⚡ CALCULAR", SUCCESS, new Color(110, 255, 153));

        thresholdField = createStyledTextField("0.000001");

        logArea = createStyledTextArea(new Color(40, 42, 54), TEXT_SECONDARY);
        transitionMatrixArea = createStyledTextArea(new Color(30, 32, 44), new Color(189, 147, 249));

        iterationsModel = new DefaultTableModel();
        iterationsTable = new JTable(iterationsModel);
        iterationsTable.setEnabled(false);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Inter", Font.BOLD, 14));
        tabbedPane.setBackground(BG_PRIMARY);
        tabbedPane.setForeground(TEXT_SECONDARY);

        // PAGINACIÓN CONTROLES
        prevBtn = new JButton("⬅ Anterior");
        nextBtn = new JButton("Siguiente ➡");
        pageLabel = new JLabel("Estados 0–0 de 0");
        styleFooterButton(prevBtn);
        styleFooterButton(nextBtn);

        prevBtn.addActionListener(e -> {
            if (page > 0) {
                page--;
                refreshTable();
            }
        });
        nextBtn.addActionListener(e -> {
            page++;
            refreshTable();
        });
    }

    private void styleFooterButton(JButton b) {
        b.setFont(new Font("Inter", Font.BOLD, 12));
        b.setBackground(BG_SECONDARY);
        b.setForeground(TEXT_PRIMARY);
        b.setBorder(BorderFactory.createLineBorder(PRIMARY, 1));
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private JButton createGlassButton(String text, Color baseColor, Color hoverColor) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                GradientPaint gradient = new GradientPaint(
                    0, 0, getModel().isRollover() ? hoverColor : baseColor,
                    0, getHeight(), getModel().isRollover() ? hoverColor.darker() : baseColor.darker()
                );
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);

                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
                g2d.setColor(Color.WHITE);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight() / 2, 15, 15);

                g2d.dispose();
                super.paintComponent(g);
            }
        };

        button.setFont(new Font("Inter", Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(200, 45));
        button.setOpaque(false);

        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(hoverColor, 2),
                    BorderFactory.createEmptyBorder(3, 3, 3, 3)
                ));
            }
            public void mouseExited(MouseEvent e) {
                button.setBorder(null);
            }
        });

        return button;
    }

    private JTextField createStyledTextField(String text) {
        JTextField field = new JTextField(text, 15);
        field.setFont(new Font("JetBrains Mono", Font.BOLD, 14));
        field.setBackground(BG_SECONDARY);
        field.setForeground(WARNING);
        field.setCaretColor(SUCCESS);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(PRIMARY, 2),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(SUCCESS, 3),
                    BorderFactory.createEmptyBorder(7, 11, 7, 11)
                ));
            }
            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(PRIMARY, 2),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)
                ));
            }
        });

        return field;
    }

    private JTextArea createStyledTextArea(Color bg, Color fg) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font("JetBrains Mono", Font.PLAIN, 13));
        area.setBackground(bg);
        area.setForeground(fg);
        area.setCaretColor(SUCCESS);
        area.setMargin(new Insets(15, 15, 15, 15));
        area.setLineWrap(false);
        return area;
    }

    private void stylePremiumTable(JTable table) {
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Inter", Font.BOLD, 13));
        header.setBackground(PRIMARY);
        header.setForeground(TEXT_PRIMARY);
        header.setPreferredSize(new Dimension(header.getWidth(), 40));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, SUCCESS));

        table.setFont(new Font("JetBrains Mono", Font.PLAIN, 12));
        table.setRowHeight(32);
        table.setShowGrid(true);
        table.setGridColor(new Color(68, 71, 90));
        table.setSelectionBackground(SECONDARY);
        table.setSelectionForeground(Color.WHITE);
        table.setIntercellSpacing(new Dimension(1, 1));

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {

                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                // Reset defaults
                if (!isSelected) {
                    if (row % 2 == 0) {
                        c.setBackground(new Color(44, 46, 60));
                    } else {
                        c.setBackground(new Color(50, 52, 66));
                    }
                    c.setForeground(TEXT_PRIMARY);
                } else {
                    c.setBackground(new Color(30, 30, 40));
                    c.setForeground(Color.WHITE);
                }

                // Highlight column of error (last column)
                int lastCol = table.getColumnCount() - 1;
                if (column == lastCol && value != null && !value.equals("-")) {
                    setForeground(isSelected ? Color.WHITE : WARNING);
                    setFont(getFont().deriveFont(Font.BOLD));
                } else if (column == 0) {
                    setForeground(isSelected ? Color.WHITE : TEXT_SECONDARY);
                    setFont(getFont().deriveFont(Font.BOLD));
                } else {
                    setForeground(isSelected ? Color.WHITE : TEXT_PRIMARY);
                    setFont(getFont().deriveFont(Font.PLAIN));
                }

                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
                return c;
            }
        };

        // Assign renderer to each column
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private void layoutComponents() {
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG_PRIMARY);

        // Top panel with gradient
        JPanel topPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                GradientPaint gp1 = new GradientPaint(
                    0, 0, new Color(189, 147, 249),
                    getWidth() / 3, 0, new Color(255, 121, 198)
                );
                g2d.setPaint(gp1);
                g2d.fillRect(0, 0, getWidth() / 3, getHeight());

                GradientPaint gp2 = new GradientPaint(
                    getWidth() / 3, 0, new Color(255, 121, 198),
                    2 * getWidth() / 3, 0, new Color(139, 233, 253)
                );
                g2d.setPaint(gp2);
                g2d.fillRect(getWidth() / 3, 0, getWidth() / 3, getHeight());

                GradientPaint gp3 = new GradientPaint(
                    2 * getWidth() / 3, 0, new Color(139, 233, 253),
                    getWidth(), 0, new Color(80, 250, 123)
                );
                g2d.setPaint(gp3);
                g2d.fillRect(2 * getWidth() / 3, 0, getWidth() / 3, getHeight());

                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
                g2d.setColor(BG_PRIMARY);
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
            }
        };
        topPanel.setPreferredSize(new Dimension(getWidth(), 90));
        topPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 25, 22));
        topPanel.setOpaque(false);

        topPanel.add(loadButton);
        topPanel.add(manualButton);

        JPanel thresholdPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        thresholdPanel.setOpaque(false);
        JLabel thresholdLabel = new JLabel("🎯 UMBRAL:");
        thresholdLabel.setFont(new Font("Inter", Font.BOLD, 14));
        thresholdLabel.setForeground(WARNING);
        thresholdPanel.add(thresholdLabel);
        thresholdPanel.add(thresholdField);

        topPanel.add(thresholdPanel);
        topPanel.add(computeButton);

        add(topPanel, BorderLayout.NORTH);

        // Tabs
        JScrollPane logScroll = createStyledScrollPane(logArea);
        JScrollPane matrixScroll = createStyledScrollPane(transitionMatrixArea);
        JScrollPane tableScroll = createStyledScrollPane(iterationsTable);

        tabbedPane.addTab("  📋 LOG DE VALIDACIÓN  ", logScroll);
        tabbedPane.addTab("  🔢 MATRIZ Y CONFIG  ", matrixScroll);
        tabbedPane.addTab("  📊 TABLA DE ITERACIONES  ", tableScroll);

        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            tabbedPane.setBackgroundAt(i, BG_SECONDARY);
            tabbedPane.setForegroundAt(i, TEXT_PRIMARY);
        }

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(BG_PRIMARY);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        centerPanel.add(tabbedPane, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        // Footer with neon effect + pagination controls
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setPreferredSize(new Dimension(getWidth(), 56));
        bottomPanel.setOpaque(false);

        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        infoPanel.setOpaque(false);
        JLabel infoLabel = new JLabel("💡 Presione ENTER en el umbral para recalcular automáticamente");
        infoLabel.setFont(new Font("Inter", Font.ITALIC, 12));
        infoLabel.setForeground(TEXT_SECONDARY);
        infoPanel.add(infoLabel);

        JPanel pagerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        pagerPanel.setOpaque(false);
        pageLabel.setForeground(TEXT_PRIMARY);
        pageLabel.setFont(new Font("Inter", Font.BOLD, 12));
        pagerPanel.add(prevBtn);
        pagerPanel.add(pageLabel);
        pagerPanel.add(nextBtn);

        bottomPanel.add(infoPanel, BorderLayout.WEST);
        bottomPanel.add(pagerPanel, BorderLayout.EAST);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JScrollPane createStyledScrollPane(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(PRIMARY, 1),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        scroll.getViewport().setBackground(BG_SECONDARY);
        return scroll;
    }

    // --------------------- Iterations table with pagination ---------------------
    public void displayIterationsTable(List<double[]> history, List<Double> errors) {
        if (history == null || history.isEmpty()) return;

        this.currentHistory = history;
        this.currentErrors = errors;
        this.page = 0;
        refreshTable();
        tabbedPane.setSelectedIndex(2);
    }

    private void refreshTable() {
        if (currentHistory == null || currentHistory.isEmpty()) return;

        int totalStates = currentHistory.get(0).length;
        boolean usePaging = totalStates > pageSize;

        int start = usePaging ? page * pageSize : 0;
        int end = usePaging ? Math.min(start + pageSize, totalStates) : totalStates;

        if (start >= totalStates) {
            page = Math.max(0, (totalStates - 1) / pageSize);
            start = page * pageSize;
            end = Math.min(start + pageSize, totalStates);
        }

        iterationsModel.setColumnCount(0);
        iterationsModel.setRowCount(0);

        iterationsModel.addColumn("⏱️ IT");
        for (int i = start; i < end; i++) {
            iterationsModel.addColumn("P" + i);
        }
        iterationsModel.addColumn("📉 ERROR");

        for (int t = 0; t < currentHistory.size(); t++) {
            double[] state = currentHistory.get(t);
            Object[] rowData = new Object[(end - start) + 2];

            rowData[0] = t;
            for (int i = start; i < end; i++) {
                rowData[i - start + 1] = String.format("%.6f", state[i]);
            }
            rowData[(end - start) + 1] = (t == 0) ? "-" : String.format("%.9f", currentErrors.get(t));
            iterationsModel.addRow(rowData);
        }

        // Update page label and buttons
        pageLabel.setText("Estados " + start + " – " + (end - 1) + " de " + totalStates);
        prevBtn.setEnabled(page > 0);
        nextBtn.setEnabled(end < totalStates);

        // Re-style table (renderer must be reapplied after model change)
        stylePremiumTable(iterationsTable);
    }

    // --------------------- Dialogs y parsing (entrada manual) ---------------------

    public double[] showInitialStateInputDialog(int n) {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BG_PRIMARY);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(SUCCESS, 3),
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));

        JLabel titleLabel = new JLabel("🎯 Vector Inicial - La suma debe ser 1.0");
        titleLabel.setFont(new Font("Inter", Font.BOLD, 15));
        titleLabel.setForeground(TEXT_SECONDARY);
        panel.add(titleLabel, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(1, n);
        JTable table = new JTable(model);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        table.setFont(new Font("JetBrains Mono", Font.PLAIN, 13));
        table.setRowHeight(35);
        table.setBackground(BG_SECONDARY);
        table.setForeground(TEXT_PRIMARY);
        table.setGridColor(PRIMARY);

        JTableHeader header = table.getTableHeader();
        header.setBackground(PRIMARY);
        header.setForeground(TEXT_PRIMARY);
        header.setFont(new Font("Inter", Font.BOLD, 12));

        for (int i = 0; i < n; i++) {
            table.getColumnModel().getColumn(i).setHeaderValue("S" + i);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(PRIMARY, 2));
        panel.add(scroll, BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(700, 180));

        int result = JOptionPane.showConfirmDialog(this, panel,
                "Configurar Vector Inicial", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                double[] initial = new double[n];
                for (int i = 0; i < n; i++) {
                    Object val = table.getValueAt(0, i);
                    initial[i] = (val != null && !val.toString().isEmpty()) ?
                            Double.parseDouble(val.toString()) : 0.0;
                }
                return initial;
            } catch (NumberFormatException e) {
                showMessage("❌ Error en formato de números", "Error");
            }
        }
        return null;
    }

    public Object[] showFullMatrixInputDialog() {
        String sizeStr = JOptionPane.showInputDialog(this,
            "🔢 Ingrese el tamaño N de la matriz:",
            "Configuración", JOptionPane.QUESTION_MESSAGE);
        if (sizeStr == null) return null;

        try {
            int n = Integer.parseInt(sizeStr);
            if (n < 2) throw new NumberFormatException();

            JPanel panel = new JPanel(new GridLayout(2, 1, 0, 25));
            panel.setPreferredSize(new Dimension(750, 550));
            panel.setBackground(BG_PRIMARY);
            panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

            // Panel Matriz
            JPanel pTrans = new JPanel(new BorderLayout(8, 8));
            pTrans.setBackground(BG_PRIMARY);
            JLabel lblTrans = new JLabel("📊 MATRIZ DE TRANSICIÓN (" + n + "×" + n + ")");
            lblTrans.setFont(new Font("Inter", Font.BOLD, 14));
            lblTrans.setForeground(SECONDARY);
            pTrans.add(lblTrans, BorderLayout.NORTH);

            JTextArea txtTrans = new JTextArea();
            txtTrans.setFont(new Font("JetBrains Mono", Font.PLAIN, 12));
            txtTrans.setBackground(BG_SECONDARY);
            txtTrans.setForeground(TEXT_PRIMARY);
            txtTrans.setCaretColor(SUCCESS);
            JScrollPane scrollTrans = new JScrollPane(txtTrans);
            scrollTrans.setBorder(BorderFactory.createLineBorder(SECONDARY, 2));
            pTrans.add(scrollTrans, BorderLayout.CENTER);

            // Panel Vector
            JPanel pInit = new JPanel(new BorderLayout(8, 8));
            pInit.setBackground(BG_PRIMARY);
            JLabel lblInit = new JLabel("🎯 VECTOR INICIAL (1×" + n + ")");
            lblInit.setFont(new Font("Inter", Font.BOLD, 14));
            lblInit.setForeground(SUCCESS);
            pInit.add(lblInit, BorderLayout.NORTH);

            JTextArea txtInit = new JTextArea();
            txtInit.setFont(new Font("JetBrains Mono", Font.PLAIN, 12));
            txtInit.setBackground(BG_SECONDARY);
            txtInit.setForeground(TEXT_PRIMARY);
            txtInit.setCaretColor(SUCCESS);
            JScrollPane scrollInit = new JScrollPane(txtInit);
            scrollInit.setBorder(BorderFactory.createLineBorder(SUCCESS, 2));
            pInit.add(scrollInit, BorderLayout.CENTER);

            panel.add(pTrans);
            panel.add(pInit);

            int res = JOptionPane.showConfirmDialog(this, panel,
                "Pegar Datos desde Excel", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

            if (res == JOptionPane.OK_OPTION) {
                double[][] matT = parseMatrixFromText(txtTrans.getText(), n, n);
                double[] vecI = parseVectorFromText(txtInit.getText(), n);
                return new Object[]{matT, vecI};
            }
        } catch (NumberFormatException e) {
            showMessage("❌ Tamaño inválido", "Error");
        } catch (Exception e) {
            showMessage("❌ Error: " + e.getMessage(), "Error de Formato");
        }
        return null;
    }

    private double[][] parseMatrixFromText(String text, int rows, int cols) throws Exception {
        String cleanText = text.replace(",", ".").trim();
        String[] tokens = cleanText.split("\\s+");
        if (tokens.length < rows * cols) {
            throw new Exception("Faltan datos");
        }
        double[][] matrix = new double[rows][cols];
        int k = 0;
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matrix[i][j] = Double.parseDouble(tokens[k++]);
            }
        }
        return matrix;
    }

    private double[] parseVectorFromText(String text, int size) throws Exception {
        String cleanText = text.replace(",", ".").trim();
        if (cleanText.isEmpty()) return null;
        String[] tokens = cleanText.split("\\s+");
        if (tokens.length < size) throw new Exception("Vector incompleto");
        double[] vector = new double[size];
        for (int i = 0; i < size; i++) {
            vector[i] = Double.parseDouble(tokens[i]);
        }
        return vector;
    }

    // --------------------- Listeners & helpers ---------------------
    public void setLoadFileListener(ActionListener l) { loadButton.addActionListener(l); }
    public void setManualInputListener(ActionListener l) { manualButton.addActionListener(l); }
    public void setComputeListener(ActionListener l) { computeButton.addActionListener(l); }
    public void setThresholdChangeListener(ActionListener l) { thresholdField.addActionListener(l); }

    public double getThresholdValue() { return Double.parseDouble(thresholdField.getText()); }

    public void updateLog(List<String> log) {
        StringBuilder sb = new StringBuilder();
        for (String line : log) {
            sb.append(line.contains("ERROR") ? "❌ " :
                     line.contains("✓") ? "" :
                     line.contains("ADVERTENCIA") ? "⚠️  " : "").append(line).append("\n");
        }
        logArea.setText(sb.toString());
        logArea.setCaretPosition(0);
    }

    public void displayData(double[][] matrix, double[] initial) {
        if (matrix == null) {
            transitionMatrixArea.setText("⚠️  No hay datos cargados.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("╔═══════════════════════════════════════════╗\n");
        sb.append("║     🔢 MATRIZ DE TRANSICIÓN (P)          ║\n");
        sb.append("╚═══════════════════════════════════════════╝\n\n");
        for (int i = 0; i < matrix.length; i++) {
            sb.append("  ");
            for (int j = 0; j < matrix[i].length; j++) {
                sb.append(String.format("%8.4f ", matrix[i][j]));
            }
            sb.append("\n");
        }
        sb.append("\n╔═══════════════════════════════════════════╗\n");
        sb.append("║     🎯 VECTOR INICIAL (π₀)               ║\n");
        sb.append("╚═══════════════════════════════════════════╝\n\n");
        if (initial != null) {
            sb.append("  [ ");
            for (double v : initial) sb.append(String.format("%.4f ", v));
            sb.append("]\n");
        } else {
            sb.append("  ⚠️  Uniforme por defecto\n");
        }
        transitionMatrixArea.setText(sb.toString());
    }

    public void showMessage(String message, String title) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }
}
