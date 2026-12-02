package minesweeper.ui;

import minesweeper.audio.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class NowPlayingPanel extends JPanel {

    private static final int MARGIN = 16;
    private static final int DRAG_THRESHOLD = 4;
    private static final boolean SHOWN_BY_DEFAULT = false;

    private final JPanel card = new JPanel(new BorderLayout(0, 6));
    private final JLabel trackLabel = new JLabel();
    private final JButton playPauseButton;
    private final JButton showButton;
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

        // ----- Expanded card -----
        JLabel header = new JLabel("NOW PLAYING");
        header.setFont(new Font("SansSerif", Font.BOLD, 11));

        JButton hideButton = smallButton("x", e -> setCollapsed(true));
        hideButton.setToolTipText("Minimize");

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(header, BorderLayout.WEST);
        top.add(hideButton, BorderLayout.EAST);

        trackLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        trackLabel.setPreferredSize(new Dimension(230, 22));

        playPauseButton = smallButton("||", e -> SoundManager.togglePause());
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        controls.setOpaque(false);
        controls.add(smallButton("<<", e -> SoundManager.previousTrack()));
        controls.add(playPauseButton);
        controls.add(smallButton(">>", e -> SoundManager.nextTrack()));

        card.add(top, BorderLayout.NORTH);
        card.add(trackLabel, BorderLayout.CENTER);
        card.add(controls, BorderLayout.SOUTH);

        // ----- Collapsed button -----
        showButton = smallButton("Music", e -> {
            if (!dragged) {
                setCollapsed(false);
            }
        });
        showButton.setToolTipText("Show Now Playing (drag to move)");

        add(card, BorderLayout.CENTER);

        // ----- Drag & drop: these parts can be grabbed to move the popup -----
        Cursor move = Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR);
        for (JComponent part : new JComponent[]{card, top, header, trackLabel, controls, showButton}) {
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

    private JButton smallButton(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setMargin(new Insets(2, 8, 2, 8));
        button.addActionListener(action);
        return button;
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
        playPauseButton.setText(SoundManager.isMusicPlaying() ? "||" : ">");
        playPauseButton.setEnabled(SoundManager.hasMusic());
    }

    private void updateColors() {
        // The hidden part is not on screen, so the theme change missed it: update it by hand
        SwingUtilities.updateComponentTreeUI(collapsed ? card : showButton);

        Theme theme = ThemeManager.getTheme();
        card.setBackground(theme.button);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.border),
                BorderFactory.createEmptyBorder(8, 12, 10, 12)));
        repaint();
    }
}