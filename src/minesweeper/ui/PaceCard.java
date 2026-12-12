package minesweeper.ui;

import java.awt.*;

/** Thẻ "RECORD CHASE": còn bao nhiêu giây để phá kỷ lục. */
public class PaceCard extends SideCard {

    /** GOOD = đang kịp (xanh), BAD = đã chậm (đỏ), NONE = chưa có kỷ lục (mờ). */
    public enum Mood { GOOD, BAD, NONE }

    private String main = "";
    private String note = "";
    private Mood mood = Mood.NONE;

    public PaceCard() {
        super("RECORD CHASE", 112);
    }

    public void setPace(String main, String note, Mood mood) {
        this.main = main;
        this.note = note;
        this.mood = mood;
        repaint();
    }

    @Override
    protected void paintContent(Graphics2D g2, int w, int h, Theme theme) {
        Color color = switch (mood) {
            case GOOD -> theme.numberColors[2];   // xanh lá
            case BAD -> theme.danger;             // đỏ
            case NONE -> dim(theme);
        };
        g2.setColor(color);
        g2.setFont(new Font(GameFonts.TITLE, Font.PLAIN, 22));
        g2.drawString(main, 20, 66);

        g2.setColor(dim(theme));
        g2.setFont(new Font(GameFonts.UI, Font.PLAIN, 13));
        g2.drawString(note, 20, 92);
    }
}