package minesweeper.ui;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/** Tải ảnh từ thư mục resource một lần, rồi giữ lại trong bộ nhớ để dùng tiếp. */
public final class Images {

    // "Kho" chứa ảnh đã tải: tên ảnh -> ảnh
    private static final Map<String, BufferedImage> cache = new HashMap<>();

    private Images() {
    }

    /** Tải một ảnh, ví dụ load("/images/app_icon.png"). Không có file thì trả về null. */
    public static BufferedImage load(String path) {
        if (cache.containsKey(path)) {
            return cache.get(path);           // đã tải rồi thì lấy ra dùng luôn
        }

        BufferedImage image = null;
        URL url = Images.class.getResource(path);
        if (url == null) {
            System.out.println("[Images] Missing: " + path);
        } else {
            try {
                image = ImageIO.read(url);
            } catch (IOException e) {
                System.out.println("[Images] Cannot read " + path + ": " + e.getMessage());
            }
        }

        cache.put(path, image);   // nhớ cả trường hợp "không có", để khỏi tìm lại
        return image;
    }

    /** Icon trong game theo theme hiện tại, thu nhỏ thành size x size. Ví dụ: icon("flag", 32). */
    public static BufferedImage icon(String name, int size) {
        String folder = ThemeManager.isDark() ? "dark" : "light";
        return scaled("/images/icons/" + folder + "/" + name + ".png", size, size);
    }

    /** Ảnh đã đổi kích thước mượt mà (kết quả cũng được nhớ lại). */
    public static BufferedImage scaled(String path, int width, int height) {
        String key = path + "@" + width + "x" + height;
        if (cache.containsKey(key)) {
            return cache.get(key);
        }

        BufferedImage original = load(path);
        BufferedImage result = (original == null) ? null : resize(original, width, height);
        cache.put(key, result);
        return result;
    }

    /** Thu nhỏ từng nửa một, để icon nhỏ vẫn sắc nét. */
    private static BufferedImage resize(BufferedImage image, int width, int height) {
        BufferedImage current = image;
        int w = image.getWidth();
        int h = image.getHeight();

        while (true) {
            w = Math.max(width, w / 2);
            h = Math.max(height, h / 2);

            BufferedImage next = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = next.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(current, 0, 0, w, h, null);
            g.dispose();

            current = next;
            if (w == width && h == height) {
                return current;
            }
        }
    }
}