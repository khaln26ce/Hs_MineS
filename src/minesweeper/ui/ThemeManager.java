package minesweeper.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public final class ThemeManager {

    private static Theme current = Theme.LIGHT;
    private static final List<Runnable> listeners = new ArrayList<>();

    private ThemeManager() {
    }

    public static Theme getTheme() {
        return current;
    }

    public static boolean isDark() {
        return current.dark;
    }

    public static void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public static void toggle() {
        setTheme(isDark() ? Theme.LIGHT : Theme.DARK);
    }

    public static void setTheme(Theme theme) {
        current = theme;
        applyToSwing(theme);

        for (Window window : Window.getWindows()) {
            SwingUtilities.updateComponentTreeUI(window);
            window.repaint();
        }
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    private static void applyToSwing(Theme t) {
        ColorUIResource background = new ColorUIResource(t.background);
        ColorUIResource text = new ColorUIResource(t.text);
        ColorUIResource button = new ColorUIResource(t.button);
        ColorUIResource buttonPressed = new ColorUIResource(t.buttonPressed);
        ColorUIResource input = new ColorUIResource(t.inputBackground);

        String[] backgroundKeys = {
                "Panel.background", "OptionPane.background", "Viewport.background",
                "ScrollPane.background", "Slider.background", "CheckBox.background",
                "RadioButton.background", "Spinner.background", "ComboBox.background"
        };
        for (String key : backgroundKeys) {
            UIManager.put(key, background);
        }

        String[] textKeys = {
                "Label.foreground", "OptionPane.messageForeground", "Button.foreground",
                "CheckBox.foreground", "RadioButton.foreground", "Slider.foreground",
                "TitledBorder.titleColor", "TextField.foreground", "FormattedTextField.foreground",
                "TextField.caretForeground", "FormattedTextField.caretForeground", "ComboBox.foreground"
        };
        for (String key : textKeys) {
            UIManager.put(key, text);
        }

        UIManager.put("TextField.background", input);
        UIManager.put("FormattedTextField.background", input);

        UIManager.put("Button.background", button);
        UIManager.put("Button.select", buttonPressed);
        UIManager.put("Button.focus", new ColorUIResource(t.border));
        // Same color top to bottom = flat button (no shiny gradient)
        UIManager.put("Button.gradient", List.of(0.3f, 0.0f, button, button, button));

        Border buttonBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(t.border),
                BorderFactory.createEmptyBorder(4, 14, 4, 14));
        UIManager.put("Button.border", new BorderUIResource(buttonBorder));
    }
}