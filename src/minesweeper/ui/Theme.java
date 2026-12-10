package minesweeper.ui;

import java.awt.Color;

public class Theme {

    public static final Theme LIGHT = createLight();
    public static final Theme DARK = createDark();

    public String name;
    public boolean dark;

    // General UI
    public Color background;
    public Color text;
    public Color button;
    public Color buttonPressed;
    public Color border;
    public Color inputBackground;
    public Color buttonHover;
    public Color accent;
    public Color danger;

    // Board
    public Color cellHidden;
    public Color cellHiddenHover;
    public Color cellRevealed;
    public Color gridLine;
    public Color exploded;
    public Color mine;
    public Color mineShine;
    public Color flag;
    public Color cross;
    public Color[] numberColors;

    private static Theme createLight() {
        Theme t = new Theme();
        t.name = "Light";
        t.dark = false;

        t.background = new Color(0xECEDF3);
        t.text = new Color(0x23252F);
        t.button = new Color(0xFAFAFD);
        t.buttonPressed = new Color(0xDCDAF5);
        t.border = new Color(0xB4B8C8);
        t.inputBackground = new Color(0xFFFFFF);
        t.buttonHover = new Color(0xF0EFFF);
        t.accent = new Color(0x5B54D6);
        t.danger = new Color(0xD6302A);

        t.cellHidden = new Color(0xB5BBD2);
        t.cellHiddenHover = new Color(0xC8CDE3);
        t.cellRevealed = new Color(0xF7F7FA);
        t.gridLine = new Color(0x8A91AA);
        t.exploded = new Color(0xF4AAA4);
        t.mine = new Color(0x23252F);
        t.mineShine = Color.WHITE;
        t.flag = new Color(0xE53935);
        t.cross = new Color(0x111111);
        t.numberColors = new Color[]{
                null,
                new Color(0x3F51D6), // 1
                new Color(0x2E7D32), // 2
                new Color(0xD32F2F), // 3
                new Color(0x5B2DA8), // 4
                new Color(0x8D1C1C), // 5
                new Color(0x00838F), // 6
                new Color(0x23252F), // 7
                new Color(0x757575)  // 8
        };
        return t;
    }

    private static Theme createDark() {
        Theme t = new Theme();
        t.name = "Dark";
        t.dark = true;

        t.background = new Color(0x17181F);
        t.text = new Color(0xE8E9F0);
        t.button = new Color(0x1F2029);
        t.buttonPressed = new Color(0x34364A);
        t.border = new Color(0x41445A);
        t.inputBackground = new Color(0x1F2029);
        t.buttonHover = new Color(0x272939);
        t.accent = new Color(0x9D97FF);
        t.danger = new Color(0xFF5C50);

        t.cellHidden = new Color(0x3A3F57);
        t.cellHiddenHover = new Color(0x4B5172);
        t.cellRevealed = new Color(0x22232C);
        t.gridLine = new Color(0x111218);
        t.exploded = new Color(0x5E1B24);
        t.mine = new Color(0xE8E9F0);
        t.mineShine = new Color(0x17181F);
        t.flag = new Color(0xFF5252);
        t.cross = new Color(0xF5F5F5);
        t.numberColors = new Color[]{
                null,
                new Color(0x7DAEFF), // 1
                new Color(0x6BCB77), // 2
                new Color(0xFF6B6B), // 3
                new Color(0xB9A6FF), // 4
                new Color(0xFF9F43), // 5
                new Color(0x4DD0E1), // 6
                new Color(0xEEEEF5), // 7
                new Color(0x9EA0AA)  // 8
        };
        return t;
    }
}