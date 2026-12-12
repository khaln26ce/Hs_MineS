package minesweeper.ui;

import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Popup nhạc: thẻ pha lê kéo thả được, thu nhỏ thành 1 nút nốt nhạc. */
public class NowPlayingPanel extends JPanel {

    private static final int MARGIN = 16;
    private static final int DRAG_THRESHOLD = 4;

    // Thẻ khi mở rộng: tự vẽ nền pha lê
    private final JPanel card = new JPanel(new BorderLayout(0, 8)) {
        @Override
        protected void paintComponent(Graphics g) {
            paintCard((Graphics2D) g, getWidth(), getHeight());
        }
    };
    private final JLabel header = new JLabel();
    private final JLabel trackLabel = new JLabel();
    private final EqualizerBars equalizer = new EqualizerBars();
    private final MediaButton playPauseButton = new MediaButton(MediaButton.Glyph.PAUSE, CrystalButton.Kind.PRIMARY);
    private final MediaButton showButton = new MediaButton(MediaButton.Glyph.NOTE, CrystalButton.Kind.NORMAL);
    private final List<Runnable> visibilityListeners = new ArrayList<>();

    private boolean collapsed = false;

    // Dragging
    private Point customLocation = null;   // null = default corner (bottom-left)
    private Point dragStartMouse;
    private Point dragStartLocation;
    private boolean dragged = false;

    public NowPlayingPanel() {
        setOpaque(false);
        setLayout(new BorderLayout());

        // ----- Hàng trên: "NOW PLAYING · MENU" + nút thu nhỏ -----
        header.setFont(new Font(GameFonts.UI, Font.BOLD, 11));
        MediaButton hideButton = new MediaButton(MediaButton.Glyph.MINIMIZE, CrystalButton.Kind.NORMAL);
        hideButton.setPreferredSize(new Dimension(40, 32));
        hideButton.setToolTipText("Minimize");
        hideButton.addActionListener(e -> setCollapsed(true));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(header, BorderLayout.WEST);
        top.add(hideButton, BorderLayout.EAST);

        // ----- Giữa: cột nhảy theo nhạc + tên bài -----
        trackLabel.setFont(new Font(GameFonts.UI, Font.BOLD, 16));
        trackLabel.setPreferredSize(new Dimension(210, 22));
        JPanel middle = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        middle.setOpaque(false);
        middle.add(equalizer);
        middle.add(trackLabel);

        // ----- Dưới: lùi bài, phát/tạm dừng, qua bài -----
        MediaButton previousButton = new MediaButton(MediaButton.Glyph.PREVIOUS, CrystalButton.Kind.NORMAL);
        MediaButton nextButton = new MediaButton(MediaButton.Glyph.NEXT, CrystalButton.Kind.NORMAL);
        previousButton.setPreferredSize(new Dimension(52, 42));
        nextButton.setPreferredSize(new Dimension(52, 42));
        playPauseButton.setPreferredSize(new Dimension(64, 48));
        previousButton.setToolTipText("Previous track");
        nextButton.setToolTipText("Next track");
        previousButton.addActionListener(e -> SoundManager.previousTrack());
        playPauseButton.addActionListener(e -> SoundManager.togglePause());
        nextButton.addActionListener(e -> SoundManager.nextTrack());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        controls.setOpaque(false);
        controls.add(previousButton);
        controls.add(playPauseButton);
        controls.add(nextButton);

        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(12, 18, 14, 12));
        card.add(top, BorderLayout.NORTH);
        card.add(middle, BorderLayout.CENTER);
        card.add(controls, BorderLayout.SOUTH);

        // ----- Khi thu nhỏ: chỉ còn 1 nút nốt nhạc -----
        showButton.setPreferredSize(new Dimension(56, 46));
        showButton.setToolTipText("Show Now Playing (drag to move, shortcut M)");
        showButton.addActionListener(e -> {
            if (!dragged) {
                setCollapsed(false);
            }
        });

        add(card, BorderLayout.CENTER);

        // ----- Kéo thả: nắm vào những phần này để di chuyển popup -----
        Cursor move = Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR);
        for (JComponent part : new JComponent[]{card, top, header, middle, trackLabel, controls, showButton}) {
            part.addMouseListener(dragHandler);
            part.addMouseMotionListener(dragHandler);
            if (part != showButton) {
                part.setCursor(move);
            }
        }

        updateInfo();
        updateColors();
        SoundManager.addListener(this::updateInfo);
        ThemeManager.addListener(this::updateColors);
        setCollapsed(true);
    }

    /** Nền thẻ: hình vát góc, viền tím, quầng sáng nhẹ. */
    private void paintCard(Graphics2D g, int w, int h) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Theme theme = ThemeManager.getTheme();
        Shape shape = Gfx.blade(3, 3, w - 7, h - 7, 14);

        for (int i = 2; i >= 1; i--) {
            g2.setColor(Gfx.withAlpha(theme.accent, 26 / i));
            g2.setStroke(new BasicStroke(i * 4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(shape);
        }
        g2.setColor(Gfx.withAlpha(Gfx.mix(theme.button, theme.background, 0.2f), 245));
        g2.fill(shape);
        g2.setColor(Gfx.mix(theme.border, theme.accent, 0.5f));
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(shape);
        g2.dispose();
    }

    // ================= DRAG & DROP =================

    private final MouseAdapter dragHandler = new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent e) {
            dragStartMouse = e.getLocationOnScreen();
            dragStartLocation = getLocation();
            dragged = false;
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (dragStartMouse == null) {
                return;
            }
            Point now = e.getLocationOnScreen();
            int dx = now.x - dragStartMouse.x;
            int dy = now.y - dragStartMouse.y;

            // A tiny movement still counts as a click, not a drag
            if (!dragged && Math.abs(dx) + Math.abs(dy) < DRAG_THRESHOLD) {
                return;
            }
            dragged = true;
            customLocation = new Point(dragStartLocation.x + dx, dragStartLocation.y + dy);
            reposition();
        }
    };

    /** Places the popup: at the dragged spot, or the bottom-left corner. Never outside the window. */
    public void reposition() {
        Container parent = getParent();
        if (parent == null) {
            return;
        }
        Dimension size = getPreferredSize();

        int x;
        int y;
        if (customLocation == null) {
            x = MARGIN;
            y = parent.getHeight() - size.height - MARGIN;
        } else {
            x = customLocation.x;
            y = customLocation.y;
        }
        x = Math.max(0, Math.min(x, parent.getWidth() - size.width));
        y = Math.max(0, Math.min(y, parent.getHeight() - size.height));

        setBounds(x, y, size.width, size.height);
        revalidate();
        repaint();
    }

    /** Where the player dragged the popup, or null if it is in the default corner. */
    public Point getCustomLocation() {
        return customLocation == null ? null : new Point(customLocation);
    }

    /** Puts the popup back the way it was saved last time. */
    public void restoreState(boolean shown, boolean collapsed, Point location) {
        customLocation = null;
        setCollapsed(collapsed);
        customLocation = location;
        reposition();
        setPopupShown(shown);
    }

    public void resetPosition() {
        customLocation = null;
        reposition();
    }

    // ================= MINIMIZE / SHOW / HIDE =================

    public void setCollapsed(boolean collapsed) {
        int oldBottom = getY() + getHeight();

        this.collapsed = collapsed;
        removeAll();
        add(collapsed ? showButton : card, BorderLayout.CENTER);

        // Keep the bottom edge in the same place when the size changes
        if (customLocation != null) {
            customLocation = new Point(getX(), oldBottom - getPreferredSize().height);
        }
        reposition();
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public boolean isPopupShown() {
        return isVisible();
    }

    public void setPopupShown(boolean shown) {
        setVisible(shown);
        if (shown) {
            reposition();
        }
        for (Runnable listener : visibilityListeners) {
            listener.run();
        }
    }

    public void togglePopupShown() {
        setPopupShown(!isPopupShown());
    }

    public void addVisibilityListener(Runnable listener) {
        visibilityListeners.add(listener);
    }

    // ================= UPDATE =================

    private void updateInfo() {
        String name = SoundManager.getCurrentTrackName();
        trackLabel.setText(name);
        trackLabel.setToolTipText(name + "  (drag to move)");
        header.setText("NOW PLAYING  ·  " + (SoundManager.isGameMode() ? "GAME" : "MENU"));
        playPauseButton.setGlyph(SoundManager.isMusicPlaying() ? MediaButton.Glyph.PAUSE : MediaButton.Glyph.PLAY);
        playPauseButton.setEnabled(SoundManager.hasMusic());
        equalizer.repaint();
    }

    private void updateColors() {
        // The hidden part is not on screen, so the theme change missed it: update it by hand
        SwingUtilities.updateComponentTreeUI(collapsed ? card : showButton);

        Theme theme = ThemeManager.getTheme();
        header.setForeground(Gfx.mix(theme.text, theme.border, 0.45f));
        trackLabel.setForeground(theme.text);
        repaint();
    }
}