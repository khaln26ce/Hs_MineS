package minesweeper.ui;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;

/** Font riêng của game: tải từ resource/fonts và đăng ký với Java (người chơi không cần cài). */
public final class GameFonts {

    /** Font cho tiêu đề lớn và chữ số trên bàn chơi (cùng font với logo). */
    public static final String TITLE = "Archivo Black";

    /** Font cho chữ trên nút, nhãn, đoạn văn. */
    public static final String UI = "Chakra Petch";

    private static final String[] FILES = {
            "ArchivoBlack-Regular.ttf",
            "ChakraPetch-Regular.ttf",
            "ChakraPetch-Medium.ttf",
            "ChakraPetch-SemiBold.ttf",
            "ChakraPetch-Bold.ttf",
            "ChakraPetch-Italic.ttf"
    };

    private GameFonts() {
    }

    /** Gọi 1 lần lúc mở game, TRƯỚC khi tạo cửa sổ. */
    public static void install() {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (String file : FILES) {
            try (InputStream in = GameFonts.class.getResourceAsStream("/fonts/" + file)) {
                if (in == null) {
                    System.out.println("[Fonts] Missing: /fonts/" + file);
                    continue;
                }
                ge.registerFont(Font.createFont(Font.TRUETYPE_FONT, in));
            } catch (Exception e) {
                System.out.println("[Fonts] Cannot load " + file + ": " + e.getMessage());
            }
        }

        // Đổi font mặc định của MỌI thứ trong Swing (hộp thoại, ô nhập số...) sang Chakra Petch
        for (Object key : UIManager.getLookAndFeelDefaults().keySet()) {
            if (key.toString().endsWith(".font")) {
                Font old = UIManager.getFont(key);
                int size = old == null ? 14 : Math.max(13, old.getSize());
                UIManager.put(key, new FontUIResource(new Font(UI, Font.PLAIN, size)));
            }
        }
    }

    /** Font cho các con số trên bàn chơi. */
    public static Font numbers(float size) {
        return new Font(TITLE, Font.PLAIN, 12).deriveFont(size);
    }
}