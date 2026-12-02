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

        t.background = new Color(0xEEEEEE);
        t.text = new Color(0x222222);
        t.button = new Color(0xFFFFFF);
        t.buttonPressed = new Color(0xD5DCE5);
        t.border = new Color(0xA0A8B3);
        t.inputBackground = new Color(0xFFFFFF);

        t.cellHidden = new Color(0xB8C4D6);
        t.cellHiddenHover = new Color(0xCCD6E4);
        t.cellRevealed = new Color(0xF7F7F7);
        t.gridLine = new Color(0x8E99A8);
        t.exploded = new Color(0xFF6B6B);
        t.mine = new Color(0x222222);
        t.mineShine = Color.WHITE;
        t.flag = new Color(0xE53935);
        t.cross = new Color(0x111111);
        t.numberColors = new Color[]{
                null,
                new Color(0x1E63D6), // 1
                new Color(0x2E7D32), // 2
                new Color(0xD32F2F), // 3
                new Color(0x283593), // 4
                new Color(0x8D1C1C), // 5
                new Color(0x00838F), // 6
                new Color(0x212121), // 7
                new Color(0x757575)  // 8
        };
        return t;
    }

    private static Theme createDark() {
        Theme t = new Theme();
        t.name = "Dark";
        t.dark = true;

        t.background = new Color(0x1E1F22);
        t.text = new Color(0xE6E6E6);
        t.button = new Color(0x2F3237);
        t.buttonPressed = new Color(0x41454C);
        t.border = new Color(0x55595F);
        t.inputBackground = new Color(0x2B2D30);

        t.cellHidden = new Color(0x4A5568);
        t.cellHiddenHover = new Color(0x5C6980);
        t.cellRevealed = new Color(0x2B2D31);
        t.gridLine = new Color(0x16171A);
        t.exploded = new Color(0xC0392B);
        t.mine = new Color(0xE8E8E8);
        t.mineShine = new Color(0x1E1F22);
        t.flag = new Color(0xFF5252);
        t.cross = new Color(0xF5F5F5);
        t.numberColors = new Color[]{
                null,
                new Color(0x6CA8FF), // 1
                new Color(0x6BCB77), // 2
                new Color(0xFF6B6B), // 3
                new Color(0xB39DFF), // 4
                new Color(0xFF9F43), // 5
                new Color(0x4DD0E1), // 6
                new Color(0xEEEEEE), // 7
                new Color(0x9E9E9E)  // 8
        };
        return t;
    }
}