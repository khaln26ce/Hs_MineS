package minesweeper;

/** Lưu kỷ lục của người chơi vào file cài đặt. */
public final class StatsManager {

    // Chữ dành riêng cho chế độ Custom
    public static final String CUSTOM = "CUSTOM";

    private StatsManager() {
    }

    // Ghép tên key. Ví dụ: key("EASY", "won") cho ra "stats.EASY.won"
    private static String key(String mode, String name) {
        return "stats." + mode + "." + name;
    }

    // ================= ĐỌC KỶ LỤC =================

    /** Số ván đã chơi (chưa chơi lần nào thì là 0). */
    public static int getPlayed(String mode) {
        return SettingConfig.getInt(key(mode, "played"), 0);
    }

    /** Số ván thắng. */
    public static int getWon(String mode) {
        return SettingConfig.getInt(key(mode, "won"), 0);
    }

    /** Thời gian tốt nhất (giây). Trả về -1 nếu chưa thắng lần nào. */
    public static int getBestTime(String mode) {
        return SettingConfig.getInt(key(mode, "best"), -1);
    }

    /** Chuỗi thắng hiện tại. */
    public static int getStreak(String mode) {
        return SettingConfig.getInt(key(mode, "streak"), 0);
    }

    /** Chuỗi thắng dài nhất từ trước tới giờ. */
    public static int getBestStreak(String mode) {
        return SettingConfig.getInt(key(mode, "bestStreak"), 0);
    }

    // ================= GHI KỶ LỤC =================

    /**
     * Gọi khi một ván vừa kết thúc.
     * Trả về true nếu đây là kỷ lục thời gian mới.
     */
    public static boolean recordGame(String mode, boolean won, int seconds) {
        // 1. Ván nào cũng tăng số ván đã chơi thêm 1
        SettingConfig.put(key(mode, "played"), getPlayed(mode) + 1);

        boolean newRecord = false;

        if (won) {
            // 2. Thắng: tăng số ván thắng
            SettingConfig.put(key(mode, "won"), getWon(mode) + 1);

            // 3. Tăng chuỗi thắng, nếu dài hơn kỷ lục chuỗi thì lưu lại
            int streak = getStreak(mode) + 1;
            SettingConfig.put(key(mode, "streak"), streak);
            if (streak > getBestStreak(mode)) {
                SettingConfig.put(key(mode, "bestStreak"), streak);
            }

            // 4. Kiểm tra kỷ lục thời gian (Custom thì bỏ qua)
            if (!mode.equals(CUSTOM)) {
                int best = getBestTime(mode);
                if (best == -1 || seconds < best) {
                    SettingConfig.put(key(mode, "best"), seconds);
                    newRecord = true;
                }
            }
        } else {
            // 5. Thua: chuỗi thắng về 0
            SettingConfig.put(key(mode, "streak"), 0);
        }

        // 6. Ghi ra file ngay, để lỡ game bị tắt đột ngột cũng không mất
        SettingConfig.save();
        return newRecord;
    }

    /** Tỉ lệ thắng từ 0 đến 100. Trả về -1 nếu chưa chơi ván nào. */
    public static int getWinRate(String mode) {
        int played = getPlayed(mode);
        if (played == 0) {
            return -1;   // chưa chơi thì không chia được
        }
        return Math.round(getWon(mode) * 100f / played);
    }

    /** Xoá toàn bộ kỷ lục của một chế độ. */
    public static void resetMode(String mode) {
        SettingConfig.remove(key(mode, "played"));
        SettingConfig.remove(key(mode, "won"));
        SettingConfig.remove(key(mode, "best"));
        SettingConfig.remove(key(mode, "streak"));
        SettingConfig.remove(key(mode, "bestStreak"));
        SettingConfig.save();
    }
}