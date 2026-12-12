package minesweeper.ui;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import java.awt.Component;
import java.awt.Graphics;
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

    /** Icon cho JLabel, luôn nét kể cả khi Windows phóng to 125% / 150%. Không có file thì trả về null. */
    public static Icon sharpIcon(String path, int width, int height) {
        if (load(path) == null) {
            return null;
        }
        return new Icon() {
            @Override
            public int getIconWidth() {
                return width;
            }

            @Override
            public int getIconHeight() {
                return height;
            }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g;
                double scale = g2.getTransform().getScaleX();
                BufferedImage image = scaled(path, (int) Math.ceil(width * scale), (int) Math.ceil(height * scale));
                g2.drawImage(image, x, y, width, height, null);
            }
        };
    }

    /** Ảnh trắng được tô lại bằng một màu (giữ nguyên phần trong suốt). Kết quả được nhớ lại. */
    public static BufferedImage tinted(String path, int width, int height, java.awt.Color color) {
        String key = path + "@" + width + "x" + height + "#" + Integer.toHexString(color.getRGB());
        if (cache.containsKey(key)) {
            return cache.get(key);
        }
        BufferedImage source = scaled(path, width, height);
        BufferedImage result = null;
        if (source != null) {
            result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = result.createGraphics();
            g.drawImage(source, 0, 0, null);
            g.setComposite(java.awt.AlphaComposite.SrcAtop);   // chỉ tô lên phần đã có hình
            g.setColor(color);
            g.fillRect(0, 0, width, height);
            g.dispose();
        }
        cache.put(key, result);
        return result;
    }
}