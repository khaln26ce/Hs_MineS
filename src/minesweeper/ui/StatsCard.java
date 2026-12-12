package minesweeper.ui;

import java.awt.*;

/** Thẻ "THIS MODE": kỷ lục của chế độ đang chơi. */
public class StatsCard extends SideCard {

    private String best = "-";
    private String winRate = "-";
    private String streak = "0";
    private String played = "0";

    public StatsCard() {
        super("THIS MODE", 236);
    }

    public void setStats(String best, String winRate, String streak, String played) {
        this.best = best;
        this.winRate = winRate;
        this.streak = streak;
        this.played = played;
        repaint();
    }

    @Override
    protected void paintContent(Graphics2D g2, int w, int h, Theme theme) {
        drawRow(g2, 74, w, "Best time", best, theme.accent, true);
        drawRow(g2, 122, w, "Win rate", winRate, theme.text, true);
        drawRow(g2, 170, w, "Streak", streak, theme.text, true);
        drawRow(g2, 218, w, "Played", played, theme.text, false);
    }
}