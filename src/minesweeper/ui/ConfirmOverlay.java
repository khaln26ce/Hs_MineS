package minesweeper.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/** Bảng hỏi "có chắc không?" vẽ ngay trong cửa sổ game (thay cho hộp thoại của Windows). */
public class ConfirmOverlay extends JPanel {

    private static final String EMBLEM = "/images/logo/emblem_white.png";

    private final JLabel titleLabel = new JLabel();
    private final JLabel messageLabel = new JLabel();
    private final CrystalButton cancelButton = new CrystalButton("Stay", CrystalButton.Kind.NORMAL);
    private final CrystalButton confirmButton = new CrystalButton("Quit", CrystalButton.Kind.DANGER);
    private final JPanel card;

    private Runnable onConfirm;
    private float alpha = 0f;            // 0 = ẩn hẳn, 1 = hiện rõ
    private boolean opening = false;
    private final Timer fade;

    public ConfirmOverlay() {
        setOpaque(false);
        setLayout(new GridBagLayout());     // để thẻ nằm chính giữa
        setVisible(false);

        // Bấm ra ngoài thẻ (vùng tối) = chọn "ở lại"
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                cancel();
            }
        });

        // ----- Thẻ ở giữa -----
        card = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                paintCard((Graphics2D) g, getWidth(), getHeight());
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(92, 40, 26, 40));   // chừa chỗ phía trên cho biểu tượng
        card.addMouseListener(new MouseAdapter() { });                     // bấm vào thẻ thì không đóng

        titleLabel.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 26));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        messageLabel.setFont(new Font(GameFonts.UI, Font.PLAIN, 15));
        messageLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel texts = new JPanel(new GridLayout(2, 1, 0, 6));
        texts.setOpaque(false);
        texts.add(titleLabel);
        texts.add(messageLabel);

        cancelButton.setPreferredSize(new Dimension(160, 58));
        confirmButton.setPreferredSize(new Dimension(160, 58));
        cancelButton.addActionListener(e -> cancel());
        confirmButton.addActionListener(e -> confirm());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        buttons.add(cancelButton);
        buttons.add(confirmButton);

        card.add(texts, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        add(card);

        updateColors();
        ThemeManager.addListener(this::updateColors);   // đổi theme thì đổi màu chữ theo

        // Hiệu ứng hiện / ẩn dần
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

    /** Hiện bảng hỏi. Bấm nút xác nhận thì chạy "onConfirm". */
    public void ask(String title, String message, String confirmText, Runnable onConfirm) {
        this.onConfirm = onConfirm;
        titleLabel.setText(title);
        messageLabel.setText(message);
        confirmButton.setText(confirmText);
        updateColors();

        opening = true;
        setVisible(true);
        fade.start();
    }

    public boolean isOpen() {
        return isVisible() && opening;
    }

    /** Chọn "ở lại": đóng bảng. */
    public void cancel() {
        opening = false;
        fade.start();
    }

    /** Chọn "đồng ý": đóng bảng rồi làm việc đã hẹn. */
    public void confirm() {
        cancel();
        if (onConfirm != null) {
            onConfirm.run();
        }
    }

    private void updateColors() {
        Theme theme = ThemeManager.getTheme();
        titleLabel.setForeground(theme.text);
        messageLabel.setForeground(Gfx.mix(theme.text, theme.border, 0.35f));
    }

    // ================= VẼ =================

    /** Cả bảng (nền tối + thẻ) mờ theo "alpha"; thẻ trượt lên nhẹ khi hiện ra. */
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

    /** Lớp tối phủ kín cửa sổ phía sau thẻ. */
    @Override
    protected void paintComponent(Graphics g) {
        Theme theme = ThemeManager.getTheme();
        g.setColor(new Color(0, 0, 0, theme.dark ? 170 : 110));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    private void paintCard(Graphics2D g, int w, int h) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        Theme theme = ThemeManager.getTheme();
        Shape shape = Gfx.blade(6, 6, w - 13, h - 13, 20);

        for (int i = 3; i >= 1; i--) {                         // quầng sáng đỏ
            g2.setColor(Gfx.withAlpha(theme.danger, 30 / i));
            g2.setStroke(new BasicStroke(i * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(shape);
        }
        g2.setColor(Gfx.mix(theme.button, theme.background, 0.15f));
        g2.fill(shape);
        g2.setColor(Gfx.mix(theme.border, theme.danger, 0.55f));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(shape);

        // 2 góc không vát có vạch đỏ đậm
        g2.setColor(theme.danger);
        g2.setStroke(new BasicStroke(3f));
        int len = 24;
        g2.drawLine(w - 7 - len, 6, w - 7, 6);
        g2.drawLine(w - 7, 6, w - 7, 6 + len);
        g2.drawLine(6, h - 7 - len, 6, h - 7);
        g2.drawLine(6, h - 7, 6 + len, h - 7);

        // Biểu tượng pha lê màu đỏ ở trên cùng
        int size = 64;
        double scale = g2.getTransform().getScaleX();
        BufferedImage emblem = Images.tinted(EMBLEM, (int) Math.ceil(size * scale), (int) Math.ceil(size * scale), theme.danger);
        if (emblem != null) {
            g2.drawImage(emblem, (w - size) / 2, 22, size, size, null);
        }
        g2.dispose();
    }
}