package minesweeper.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Random;
import java.util.function.Consumer;

/** Bảng "Custom Game" vẽ ngay trong cửa sổ: chọn hàng, cột, mìn, có xem trước bàn chơi. */
public class CustomGameOverlay extends JPanel {

    public static final int MIN_SIZE = 2;
    public static final int MAX_ROWS = 50;
    public static final int MAX_COLS = 80;

    /** Các mẫu có sẵn: tên, hàng, cột, mìn. */
    private static final Object[][] PRESETS = {
            {"Classic", 9, 9, 10},
            {"Wide", 16, 30, 99},
            {"Dense", 20, 20, 100},
            {"Huge", 30, 50, 300},
    };

    private final NumberStepper rowsStepper = new NumberStepper(MIN_SIZE, MAX_ROWS, 9);
    private final NumberStepper colsStepper = new NumberStepper(MIN_SIZE, MAX_COLS, 9);
    private final NumberStepper minesStepper = new NumberStepper(1, 80, 10);

    private final JLabel titleLabel = new JLabel("CUSTOM GAME");
    private final JLabel subtitleLabel = new JLabel("Build your own minefield.");
    private final JLabel[] nameLabels = new JLabel[3];
    private final JLabel[] rangeLabels = new JLabel[3];
    private final JLabel presetLabel = new JLabel("PRESETS");
    private final JComponent preview = new Preview();

    private Consumer<int[]> onStart;
    private float alpha = 0f;
    private boolean opening = false;
    private final Timer fade;

    public CustomGameOverlay() {
        setOpaque(false);
        setLayout(new GridBagLayout());     // thẻ nằm chính giữa
        setVisible(false);

        // Bấm ra vùng tối = huỷ
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                cancel();
            }
        });

        // ----- Thẻ -----
        JPanel card = new JPanel(new BorderLayout(0, 18)) {
            @Override
            protected void paintComponent(Graphics g) {
                paintCard((Graphics2D) g, getWidth(), getHeight());
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(28, 40, 28, 40));
        card.addMouseListener(new MouseAdapter() { });     // bấm trong thẻ thì không đóng

        // Tiêu đề
        titleLabel.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 28));
        subtitleLabel.setFont(new Font(GameFonts.UI, Font.PLAIN, 14));
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 2));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 0));    // chừa chỗ cho vạch màu bên trái
        header.add(titleLabel);
        header.add(subtitleLabel);

        // 3 dòng chọn số
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addRow(form, 0, "ROWS", rowsStepper);
        addRow(form, 1, "COLUMNS", colsStepper);
        addRow(form, 2, "MINES", minesStepper);

        JPanel middle = new JPanel(new BorderLayout(30, 0));
        middle.setOpaque(false);
        middle.add(form, BorderLayout.CENTER);
        middle.add(preview, BorderLayout.EAST);

        // Mẫu có sẵn
        presetLabel.setFont(new Font(GameFonts.UI, Font.BOLD, 12));
        JPanel presets = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        presets.setOpaque(false);
        presets.add(presetLabel);
        for (Object[] p : PRESETS) {
            int r = (Integer) p[1];
            int c = (Integer) p[2];
            int m = (Integer) p[3];
            CrystalButton chip = new CrystalButton(p[0] + "  " + r + "×" + c, CrystalButton.Kind.NORMAL, CrystalButton.Style.COMPACT);
            chip.setPreferredSize(new Dimension(118, 32));
            chip.addActionListener(e -> setValues(r, c, m));
            presets.add(chip);
        }

        // Nút
        CrystalButton cancelButton = new CrystalButton("Cancel", CrystalButton.Kind.NORMAL, CrystalButton.Style.BACK);
        cancelButton.setPreferredSize(new Dimension(160, 56));
        cancelButton.addActionListener(e -> cancel());
        CrystalButton startButton = new CrystalButton("Start", CrystalButton.Kind.PRIMARY);
        startButton.setPreferredSize(new Dimension(190, 60));
        startButton.addActionListener(e -> start());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(startButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 20));
        bottom.setOpaque(false);
        bottom.add(presets, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        card.add(header, BorderLayout.NORTH);
        card.add(middle, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        add(card);

        // Đổi hàng / cột thì số mìn tối đa đổi theo
        rowsStepper.setOnChange(this::updateLimits);
        colsStepper.setOnChange(this::updateLimits);
        minesStepper.setOnChange(this::updateLimits);

        updateColors();
        ThemeManager.addListener(this::updateColors);

        fade = new Timer(15, e -> {
            float target = opening ? 1f : 0f;
            alpha += (target - alpha) * 0.22f;
            if (Math.abs(target - alpha) < 0.01f) {
                alpha = target;
                ((Timer) e.getSource()).stop();
                if (!opening) {
                    setVisible(false);
                }
            }
            repaint();
        });
    }

    private void addRow(JPanel form, int row, String name, NumberStepper stepper) {
        JLabel nameLabel = new JLabel(name);
        nameLabel.setFont(new Font(GameFonts.UI, Font.BOLD, 16));
        JLabel rangeLabel = new JLabel(" ");
        rangeLabel.setFont(new Font(GameFonts.UI, Font.PLAIN, 12));
        nameLabels[row] = nameLabel;
        rangeLabels[row] = rangeLabel;

        JPanel texts = new JPanel(new GridLayout(2, 1));
        texts.setOpaque(false);
        texts.add(nameLabel);
        texts.add(rangeLabel);

        stepper.setPreferredSize(new Dimension(196, 44));

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = row;
        gc.insets = new Insets(row == 0 ? 0 : 14, 0, 0, 0);
        gc.anchor = GridBagConstraints.WEST;
        gc.gridx = 0;
        gc.weightx = 1;
        form.add(texts, gc);
        gc.gridx = 1;
        gc.weightx = 0;
        gc.insets.left = 20;
        form.add(stepper, gc);
    }

    // ================= MỞ / ĐÓNG =================

    /** Mở bảng với số đang có. Bấm Start thì gọi onStart với {hàng, cột, mìn}. */
    public void open(int rows, int cols, int mines, Consumer<int[]> onStart) {
        this.onStart = onStart;
        setValues(rows, cols, mines);
        opening = true;
        setVisible(true);
        fade.start();
    }

    public boolean isOpen() {
        return isVisible() && opening;
    }

    public void cancel() {
        opening = false;
        fade.start();
    }

    public void start() {
        rowsStepper.commitText();
        colsStepper.commitText();
        minesStepper.commitText();
        cancel();
        if (onStart != null) {
            onStart.accept(new int[]{rowsStepper.getValue(), colsStepper.getValue(), minesStepper.getValue()});
        }
    }

    private void setValues(int rows, int cols, int mines) {
        rowsStepper.setValue(rows);
        colsStepper.setValue(cols);
        updateLimits();
        minesStepper.setValue(mines);
        updateLimits();
    }

    private void updateLimits() {
        int cells = rowsStepper.getValue() * colsStepper.getValue();
        minesStepper.setRange(1, cells - 1);
        rangeLabels[0].setText(MIN_SIZE + " – " + MAX_ROWS);
        rangeLabels[1].setText(MIN_SIZE + " – " + MAX_COLS);
        rangeLabels[2].setText("1 – " + (cells - 1));
        preview.repaint();
    }

    private void updateColors() {
        Theme theme = ThemeManager.getTheme();
        Color muted = Gfx.mix(theme.text, theme.border, 0.45f);
        titleLabel.setForeground(theme.text);
        subtitleLabel.setForeground(muted);
        presetLabel.setForeground(muted);
        for (int i = 0; i < 3; i++) {
            if (nameLabels[i] != null) {
                nameLabels[i].setForeground(theme.text);
                rangeLabels[i].setForeground(muted);
            }
        }
        repaint();
    }

    // ================= ĐỘ KHÓ THEO MẬT ĐỘ MÌN =================

    private static String levelName(float density) {
        if (density < 0.10f) return "CHILL";
        if (density < 0.14f) return "EASY";
        if (density < 0.18f) return "NORMAL";
        if (density < 0.22f) return "HARD";
        if (density < 0.30f) return "EXPERT";
        return "INSANE";
    }

    private static Color levelColor(float density, Theme theme) {
        if (density < 0.14f) return new Color(90, 205, 130);
        if (density < 0.18f) return theme.accent;
        if (density < 0.22f) return new Color(240, 165, 70);
        return theme.danger;
    }

    // ================= VẼ =================

    @Override
    public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        super.paint(g2);
        g2.dispose();
    }

    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(0, (1f - alpha) * 24);
        super.paintChildren(g2);
        g2.dispose();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Theme theme = ThemeManager.getTheme();
        g.setColor(new Color(0, 0, 0, theme.dark ? 170 : 110));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    private void paintCard(Graphics2D g, int w, int h) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Theme theme = ThemeManager.getTheme();
        Shape shape = Gfx.blade(6, 6, w - 13, h - 13, 22);

        for (int i = 3; i >= 1; i--) {                          // quầng sáng màu nhấn
            g2.setColor(Gfx.withAlpha(theme.accent, 28 / i));
            g2.setStroke(new BasicStroke(i * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(shape);
        }
        g2.setColor(Gfx.mix(theme.button, theme.background, 0.15f));
        g2.fill(shape);
        g2.setColor(Gfx.mix(theme.border, theme.accent, 0.5f));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(shape);

        // 2 góc vạch đậm
        g2.setColor(theme.accent);
        g2.setStroke(new BasicStroke(3f));
        int len = 26;
        g2.drawLine(w - 7 - len, 6, w - 7, 6);
        g2.drawLine(w - 7, 6, w - 7, 6 + len);
        g2.drawLine(6, h - 7 - len, 6, h - 7);
        g2.drawLine(6, h - 7, 6 + len, h - 7);

        // Vạch màu cạnh tiêu đề
        g2.fillRect(40, 34, 5, 48);
        g2.dispose();
    }

    /** Ô xem trước: bàn chơi thu nhỏ + thanh mật độ mìn. */
    private class Preview extends JComponent {

        private int cachedRows = -1;
        private int cachedCols = -1;
        private int cachedMines = -1;
        private boolean[] mines = new boolean[0];

        Preview() {
            setPreferredSize(new Dimension(250, 230));
        }

        /** Rải mìn giả (luôn cùng một kiểu rải) để xem trước mật độ. */
        private void layMines(int rows, int cols, int count) {
            if (rows == cachedRows && cols == cachedCols && count == cachedMines) {
                return;
            }
            cachedRows = rows;
            cachedCols = cols;
            cachedMines = count;
            int cells = rows * cols;
            int[] order = new int[cells];
            for (int i = 0; i < cells; i++) {
                order[i] = i;
            }
            Random random = new Random(7);
            for (int i = cells - 1; i > 0; i--) {              // xáo trộn
                int j = random.nextInt(i + 1);
                int t = order[i];
                order[i] = order[j];
                order[j] = t;
            }
            mines = new boolean[cells];
            for (int i = 0; i < count; i++) {
                mines[order[i]] = true;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Theme theme = ThemeManager.getTheme();
            int rows = rowsStepper.getValue();
            int cols = colsStepper.getValue();
            int count = minesStepper.getValue();
            float density = count / (float) (rows * cols);
            Color level = levelColor(density, theme);
            int w = getWidth();

            // Khung xem trước
            int boxH = 158;
            Shape box = Gfx.octagon(1, 1, w - 3, boxH, 12);
            g2.setColor(theme.inputBackground);
            g2.fill(box);
            g2.setColor(theme.border);
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(box);

            // Bàn chơi thu nhỏ
            layMines(rows, cols, count);
            float cell = Math.min((w - 28f) / cols, (boxH - 26f) / rows);
            float gridW = cell * cols;
            float gridH = cell * rows;
            float ox = (w - gridW) / 2f;
            float oy = 1 + (boxH - gridH) / 2f;
            float gap = cell >= 5 ? 1f : 0f;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    boolean mine = mines[r * cols + c];
                    g2.setColor(mine ? level : theme.cellHidden);
                    g2.fill(new java.awt.geom.Rectangle2D.Float(ox + c * cell, oy + r * cell, cell - gap, cell - gap));
                }
            }

            // Kích cỡ
            g2.setFont(new Font(GameFonts.UI, Font.PLAIN, 13));
            g2.setColor(Gfx.mix(theme.text, theme.border, 0.45f));
            String size = rows + " × " + cols + "  ·  " + (rows * cols) + " cells";
            g2.drawString(size, 2, boxH + 24);

            // Thanh mật độ (đầy thanh = 35%)
            int barY = boxH + 36;
            Shape track = Gfx.octagon(1, barY, w - 3, 10, 4);
            g2.setColor(theme.inputBackground);
            g2.fill(track);
            float fill = Math.min(1f, density / 0.35f);
            if (fill > 0f) {
                Shape bar = Gfx.octagon(1, barY, Math.max(10, (w - 3) * fill), 10, 4);
                g2.setColor(level);
                g2.fill(bar);
            }

            // Mức độ
            g2.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 15));
            g2.setColor(level);
            String text = Math.round(density * 100) + "%  " + levelName(density);
            g2.drawString(text, 2, barY + 32);
            g2.dispose();
        }
    }
}