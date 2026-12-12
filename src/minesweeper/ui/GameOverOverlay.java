package minesweeper.ui;

import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;

/** Màn kết quả khi thua (BOOM.) hoặc thắng (CLEARED.), vẽ ngay trong cửa sổ game. */
public class GameOverOverlay extends JPanel {

    private static final String TIPS =
            "Tip: Start with numbers that have only a few closed squares around them.     ◆     "
                    + "Tip: Your first click is always safe.     ◆     "
                    + "Tip: Hold the mouse on a number to preview the squares around it.     ◆     "
                    + "Tip: Middle-click a number to open all its neighbours at once.     ◆     ";

    // ===== NHỊP KHI THUA: khớp với bản nhạc thua (100 BPM). Đổi nhạc khác thì chỉnh các số này =====
    // Mọi mốc tính bằng mili-giây, kể từ lúc đạp mìn (= lúc nhạc thua bắt đầu).
    public static final int LOSE_OPEN = 1200;        // màn tối + chữ BOOM. hiện ra
    private static final int LOSE_CARD = 1800;       // thẻ kết quả bật lên
    private static final int LOSE_BUTTONS = 2400;    // các nút hiện ra, bắt đầu đếm 3
    private static final int LOSE_DROP = 4800;       // nhạc "vào beat": đếm xong, mở khoá Play Again
    private static final int COUNTDOWN = 3;

    private final CrystalButton viewButton = new CrystalButton("View Board", CrystalButton.Kind.NORMAL, CrystalButton.Style.SETTING);
    private final CrystalButton againButton = new CrystalButton("Play Again", CrystalButton.Kind.PRIMARY);
    private final CrystalButton menuButton = new CrystalButton("Menu", CrystalButton.Kind.NORMAL, CrystalButton.Style.BACK);
    private final CrystalButton resultsButton = new CrystalButton("Results", CrystalButton.Kind.PRIMARY, CrystalButton.Style.SETTING);

    // Nội dung
    private boolean won;
    private String bigValue = "";       // "63%" hoặc "42 s"
    private String cardTitle = "";      // "You cleared..." / "Finished in"
    private String cardNote = "";       // "42 s · Easy"
    private String quote = "";

    // Các mốc thời gian của lần mở này (ms)
    private int tOpen;
    private int tTitle;
    private int tCard;
    private int tButtons;
    private int tQuote;

    // Trạng thái
    private boolean open = false;
    private boolean viewingBoard = false;
    private long startTime;              // thua: lúc đạp mìn; thắng: lúc mở màn
    private float alpha = 0f;
    private final Timer timer = new Timer(15, e -> tick());

    public GameOverOverlay() {
        setOpaque(false);
        setLayout(null);
        setVisible(false);
        addMouseListener(new MouseAdapter() { });     // chặn chuột, không cho bấm xuyên xuống bàn chơi

        viewButton.setSize(190, 50);
        againButton.setSize(250, 66);
        menuButton.setSize(170, 58);
        resultsButton.setSize(190, 50);
        viewButton.addActionListener(e -> setViewingBoard(true));
        resultsButton.addActionListener(e -> setViewingBoard(false));
        add(viewButton);
        add(againButton);
        add(menuButton);
        add(resultsButton);
    }

    /** Hai việc để GamePanel gắn vào: chơi lại, về menu. */
    public void setActions(Runnable playAgain, Runnable menu) {
        againButton.addActionListener(e -> playAgain.run());
        menuButton.addActionListener(e -> menu.run());
    }

    /** Hiện màn kết quả. */
    public void showResult(boolean won, String bigValue, String cardTitle, String cardNote, String quote) {
        this.won = won;
        this.bigValue = bigValue;
        this.cardTitle = cardTitle;
        this.cardNote = cardNote;
        this.quote = quote;

        if (won) {
            tOpen = 0;
            tTitle = 150;
            tCard = 450;
            tButtons = 800;
            tQuote = 1100;
        } else {
            tOpen = LOSE_OPEN;
            tTitle = LOSE_OPEN;
            tCard = LOSE_CARD;
            tButtons = LOSE_BUTTONS;
            tQuote = LOSE_DROP;
        }

        open = true;
        viewingBoard = false;
        startTime = System.currentTimeMillis() - tOpen;   // thua: lùi lại đúng lúc đạp mìn
        alpha = 0f;
        againButton.setEnabled(won);                  // thua thì phải chờ đếm ngược
        againButton.setText(won ? "Play Again" : String.valueOf(COUNTDOWN));
        setVisible(true);
        reposition();
        timer.start();
    }

    /** Đóng ngay (khi chơi lại hoặc về menu). */
    public void close() {
        open = false;
        timer.stop();
        setVisible(false);
    }

    private void setViewingBoard(boolean viewing) {
        viewingBoard = viewing;
        reposition();
        repaint();
    }

    /** Toàn cửa sổ khi xem kết quả; chỉ còn 1 nút nhỏ ở dưới khi đang "View Board". */
    public void reposition() {
        Container parent = getParent();
        if (parent == null) {
            return;
        }
        if (viewingBoard) {
            setBounds((parent.getWidth() - 210) / 2, parent.getHeight() - 120, 210, 70);
        } else {
            setBounds(0, 0, parent.getWidth(), parent.getHeight());
        }
        doLayout();
    }

    // ================= CHUYỂN ĐỘNG =================

    /**
     * Thời gian đã trôi (ms). Khi thua, ưu tiên lấy vị trí đang phát của nhạc thua,
     * nên hình luôn khớp tiếng kể cả khi nhạc mở chậm một chút.
     */
    private float elapsed() {
        long wall = System.currentTimeMillis() - startTime;
        if (!won) {
            long music = SoundManager.getLoseMusicMillis();
            if (music >= 0 && Math.abs(music - wall) < 1000) {
                return music;
            }
        }
        return wall;
    }

    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    /** Bằng 1 ngay lúc bắt đầu, tắt dần về 0 sau khoảng "length" ms. */
    private static float decay(float ms, float length) {
        return ms < 0 ? 0f : (float) Math.exp(-3 * ms / length);
    }

    private void tick() {
        float t = elapsed();
        alpha = ease((t - tOpen) / 450f);

        // Đếm ngược 3 → 2 → 1, hết đúng lúc nhạc vào beat thì mở Play Again
        if (!won && !againButton.isEnabled()) {
            int step = (LOSE_DROP - LOSE_BUTTONS) / COUNTDOWN;
            int left = COUNTDOWN - (int) Math.max(0, (t - LOSE_BUTTONS) / step);
            if (left <= 0) {
                againButton.setText("Play Again");
                againButton.setEnabled(true);
            } else {
                againButton.setText(String.valueOf(left));
            }
        }
        repaint();
    }

    // ================= BỐ CỤC =================

    @Override
    public void doLayout() {
        boolean full = !viewingBoard;
        viewButton.setVisible(full);
        againButton.setVisible(full);
        menuButton.setVisible(full);
        resultsButton.setVisible(!full);

        if (!full) {
            resultsButton.setLocation((getWidth() - resultsButton.getWidth()) / 2, 10);
            return;
        }
        int top = blockTop();
        int y = top + 360;
        int cx = getWidth() / 2;
        againButton.setLocation(cx - againButton.getWidth() / 2, y);
        viewButton.setLocation(cx - againButton.getWidth() / 2 - 14 - viewButton.getWidth(), y + 8);
        menuButton.setLocation(cx + againButton.getWidth() / 2 + 14, y + 4);
    }

    /** Toạ độ y của khối nội dung, để cả khối nằm giữa màn hình. */
    private int blockTop() {
        return Math.max(20, (getHeight() - 500) / 2);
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
        // Các nút hiện ra, trượt lên nhẹ
        float t = viewingBoard ? 1f : ease((elapsed() - tButtons) / 300f);
        if (t <= 0f) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, t));
        g2.translate(0, (1f - t) * 14);
        super.paintChildren(g2);
        g2.dispose();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (viewingBoard) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.getTheme();
        Color main = won ? theme.numberColors[2] : theme.danger;
        int w = getWidth();
        int cx = w / 2;
        int top = blockTop();
        float t = elapsed();

        // Nền tối phủ toàn màn hình
        g2.setColor(new Color(8, 6, 10, theme.dark ? 205 : 160));
        g2.fillRect(0, 0, w, getHeight());

        // Loé màu đúng lúc nhạc vào beat
        if (!won) {
            float drop = decay(t - LOSE_DROP, 500);
            if (drop > 0.01f) {
                g2.setColor(Gfx.withAlpha(main, (int) (80 * drop)));
                g2.fillRect(0, 0, w, getHeight());
            }
        }

        // 1. Tiêu đề trượt từ trên xuống, 2 vạch màu hai bên (đập theo nhạc)
        float ta = ease((t - tTitle) / (won ? 450f : 300f));
        if (ta > 0f) {
            Graphics2D tg = (Graphics2D) g2.create();
            tg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ta));
            int ty = top + 50 - (int) ((1f - ta) * 30);
            String title = won ? "CLEARED." : "𝓨𝓸𝓾 𝓭𝓲𝓮𝓭 𝓵𝓸𝓵.";
            tg.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 64));
            FontMetrics fm = tg.getFontMetrics();
            int tw = fm.stringWidth(title);

            tg.setColor(main);
            tg.setStroke(new BasicStroke(3f));
            tg.drawLine(cx - tw / 2 - 130, ty - 20, cx - tw / 2 - 24, ty - 20);
            tg.drawLine(cx + tw / 2 + 24, ty - 20, cx + tw / 2 + 130, ty - 20);
            tg.setColor(Color.WHITE);
            tg.drawString(title, cx - tw / 2, ty);

            // Dòng mẹo chạy ngang
            tg.setFont(new Font(GameFonts.UI, Font.PLAIN, 14));
            FontMetrics tfm = tg.getFontMetrics();
            int loop = tfm.stringWidth(TIPS);
            int offset = (int) (((t - tTitle) / 1000f) * 70) % loop;
            tg.setColor(Gfx.withAlpha(Gfx.mix(Color.WHITE, main, 0.35f), 170));
            tg.clipRect(cx - 360, ty + 18, 720, 30);
            for (int x = cx - 360 - offset; x < cx + 360; x += loop) {
                tg.drawString(TIPS, x, ty + 40);
            }
            tg.dispose();
        }

        // 2. Thẻ kết quả bật lên
        float ca = ease((t - tCard) / 350f);
        if (ca > 0f) {
            Graphics2D cg = (Graphics2D) g2.create();
            cg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ca));
            float scale = 0.85f + 0.15f * ca;
            int cardY = top + 110;
            int cw = 340;
            int ch = 210;
            cg.translate(cx, cardY + ch / 2f);
            cg.scale(scale, scale);
            cg.translate(-cx, -(cardY + ch / 2f));

            Shape card = Gfx.blade(cx - cw / 2f, cardY, cw, ch, 18);
            cg.setColor(Gfx.withAlpha(Gfx.mix(theme.button, Color.BLACK, 0.2f), 240));
            cg.fill(card);
            cg.setColor(Gfx.mix(theme.border, main, 0.6f));
            cg.setStroke(new BasicStroke(2f));
            cg.draw(card);
            cg.setColor(main);                                  // 2 góc vạch đậm
            cg.setStroke(new BasicStroke(3f));
            int l = 22;
            int x2 = cx + cw / 2;
            int y2 = cardY + ch;
            cg.drawLine(x2 - l, cardY, x2, cardY);
            cg.drawLine(x2, cardY, x2, cardY + l);
            cg.drawLine(cx - cw / 2, y2 - l, cx - cw / 2, y2);
            cg.drawLine(cx - cw / 2, y2, cx - cw / 2 + l, y2);

            drawCentered(cg, cardTitle, new Font(GameFonts.UI, Font.BOLD, 18), Gfx.mix(Color.WHITE, main, 0.3f), cx, cardY + 46);
            drawCentered(cg, bigValue, new Font(GameFonts.TITLE, Font.PLAIN, 64), Color.WHITE, cx, cardY + 128);
            drawCentered(cg, cardNote, new Font(GameFonts.UI, Font.PLAIN, 15), new Color(200, 200, 210), cx, cardY + 176);
            cg.dispose();
        }

        // 3. Câu chào cuối
        float qa = ease((t - tQuote) / 500f);
        if (qa > 0f) {
            Graphics2D qg = (Graphics2D) g2.create();
            qg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, qa));
            drawCentered(qg, quote, new Font(GameFonts.UI, Font.ITALIC, 17), main, cx, top + 470);
            qg.dispose();
        }
        g2.dispose();
    }

    private static void drawCentered(Graphics2D g2, String text, Font font, Color color, int cx, int baseline) {
        g2.setFont(font);
        g2.setColor(color);
        g2.drawString(text, cx - g2.getFontMetrics().stringWidth(text) / 2, baseline);
    }
}