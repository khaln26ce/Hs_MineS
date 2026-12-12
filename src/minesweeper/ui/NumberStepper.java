package minesweeper.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Ô chọn số kiểu pha lê: [ − ]  số  [ + ].
 * Giữ chuột trên nút để tăng / giảm liên tục, lăn chuột cũng được (giữ Shift = 10 một lần),
 * bấm vào số để gõ trực tiếp.
 */
public class NumberStepper extends JPanel {

    private int min;
    private int max;
    private int value;
    private Runnable onChange;

    private final CrystalButton minusButton = new CrystalButton("−", CrystalButton.Kind.NORMAL, CrystalButton.Style.COMPACT);
    private final CrystalButton plusButton = new CrystalButton("+", CrystalButton.Kind.NORMAL, CrystalButton.Style.COMPACT);
    private final JTextField field;

    // Giữ chuột để lặp
    private final Timer repeat;
    private int repeatDirection;
    private int repeatCount;

    public NumberStepper(int min, int max, int value) {
        this.min = min;
        this.max = max;
        this.value = clamp(value);

        setOpaque(false);
        setLayout(new BorderLayout(6, 0));

        // Ô số ở giữa: tự vẽ nền bát giác
        field = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Theme theme = ThemeManager.getTheme();
                Shape shape = Gfx.octagon(1, 1, getWidth() - 3, getHeight() - 3, 8);
                g2.setColor(theme.inputBackground);
                g2.fill(shape);
                g2.setColor(hasFocus() ? theme.accent : theme.border);
                g2.setStroke(new BasicStroke(hasFocus() ? 2f : 1.4f));
                g2.draw(shape);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        field.setHorizontalAlignment(SwingConstants.CENTER);
        field.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 20));
        field.setText(String.valueOf(this.value));

        // Chỉ cho gõ chữ số, tối đa 4 chữ số
        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                boolean tooLong = field.getText().length() >= 4 && field.getSelectedText() == null;
                if (Character.isDigit(c) && tooLong) {
                    e.consume();
                } else if (!Character.isDigit(c) && c != KeyEvent.VK_BACK_SPACE) {
                    e.consume();
                }
            }
        });
        field.addActionListener(e -> commitText());                // Enter = xác nhận số vừa gõ
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.selectAll();
                field.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                commitText();
                field.repaint();
            }
        });

        minusButton.setPreferredSize(new Dimension(42, 42));
        plusButton.setPreferredSize(new Dimension(42, 42));
        minusButton.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 20));    // dấu − + to, dễ nhìn
        plusButton.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 20));
        holdToRepeat(minusButton, -1);
        holdToRepeat(plusButton, +1);

        add(minusButton, BorderLayout.WEST);
        add(field, BorderLayout.CENTER);
        add(plusButton, BorderLayout.EAST);

        // Lăn chuột trên cả ô: lên = tăng, xuống = giảm
        addMouseWheelListener(e -> {
            int step = e.isShiftDown() ? 10 : 1;
            setValue(value - e.getWheelRotation() * step);
        });

        // Lặp: chờ 400ms rồi mới chạy, càng giữ lâu bước càng lớn
        repeat = new Timer(55, e -> {
            repeatCount++;
            int step = repeatCount > 30 ? 10 : repeatCount > 12 ? 5 : 1;
            setValue(value + repeatDirection * step);
        });
        repeat.setInitialDelay(400);

        updateColors();
        ThemeManager.addListener(this::updateColors);
        updateButtons();
    }

    private void holdToRepeat(CrystalButton button, int direction) {
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || !button.isEnabled()) {
                    return;
                }
                commitText();
                setValue(value + direction);
                repeatDirection = direction;
                repeatCount = 0;
                repeat.restart();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                repeat.stop();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                repeat.stop();
            }
        });
    }

    // ================= GIÁ TRỊ =================

    public int getValue() {
        return value;
    }

    public void setValue(int newValue) {
        newValue = clamp(newValue);
        field.setText(String.valueOf(newValue));
        if (newValue != value) {
            value = newValue;
            updateButtons();
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /** Đổi khoảng cho phép (ví dụ số mìn tối đa thay đổi theo kích cỡ bàn). */
    public void setRange(int min, int max) {
        this.min = min;
        this.max = max;
        setValue(value);
        updateButtons();
    }

    public int getMaximum() {
        return max;
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    /** Đọc số người chơi vừa gõ; gõ sai / để trống thì trả về số cũ. */
    public void commitText() {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            setValue(value);
            return;
        }
        try {
            setValue(Integer.parseInt(text));
        } catch (NumberFormatException e) {
            setValue(value);
        }
    }

    private int clamp(int v) {
        return Math.max(min, Math.min(max, v));
    }

    private void updateButtons() {
        minusButton.setEnabled(value > min);
        plusButton.setEnabled(value < max);
    }

    private void updateColors() {
        Theme theme = ThemeManager.getTheme();
        field.setForeground(theme.text);
        field.setCaretColor(theme.accent);
        field.setSelectionColor(Gfx.withAlpha(theme.accent, 120));
        field.setSelectedTextColor(theme.text);
        repaint();
    }
}