package minesweeper.audio;

import javax.sound.sampled.*;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class SoundManager {

    public static final String SFX_CLICK = "click";
    public static final String SFX_FLAG = "flag";
    public static final String SFX_EXPLOSION = "explosion";
    public static final String SFX_WIN = "win";
    public static final String SFX_HOVER = "hover";
    public static final String SFX_PRESS = "press";
    private static final String[] SFX_NAMES = {SFX_CLICK, SFX_FLAG, SFX_EXPLOSION, SFX_WIN, SFX_HOVER, SFX_PRESS};

    private static final List<Runnable> listeners = new ArrayList<>();
    private static final Map<String, LoadedSound> sfx = new HashMap<>();

    private static final MusicPlayer menuMusic = new MusicPlayer("menu_music", 45, SoundManager::notifyListeners);
    private static final MusicPlayer gameMusic = new MusicPlayer("music", 45, SoundManager::notifyListeners);
    private static final MusicPlayer loseMusic = new MusicPlayer("lose_music", 45, SoundManager::notifyListeners);
    private static boolean gameMode = false;

    private static int sfxVolume = 80;

    /** 1 = old behaviour (loud at low %), 3 = natural for human ears. Higher = quieter at low %. */
    private static final double VOLUME_CURVE = 3.0;
    private static final double MUSIC_CURVE = 2.4;     // nhỏ hơn VOLUME_CURVE = nhạc to hơn ở mức giữa

    /** A sound file already decoded into memory. */
    record LoadedSound(AudioFormat format, byte[] data) {
    }

    private SoundManager() {
    }

    // ================= SETUP =================

    public static void init() {
        menuMusic.loadPlaylist();
        gameMusic.loadPlaylist();
        loseMusic.loadPlaylist();
        loseMusic.preload();

        for (String name : SFX_NAMES) {
            LoadedSound sound = load("/sfx/" + name + ".wav");
            if (sound != null) {
                sfx.put(name, sound);
            } else {
                System.out.println("[Sound] Missing sfx: sfx/" + name + ".wav (skipped)");
            }
        }
    }

    public static void addListener(Runnable listener) {
        listeners.add(listener);
    }

    private static void notifyListeners() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    // ================= MENU MUSIC <-> GAME MUSIC =================

    /** true = in a game (game music), false = in the menus (menu music). */
    public static void setGameMode(boolean inGame) {
        gameMode = inGame;
        loseMusic.suspend();
        inactive().suspend();
        active().activate();
        notifyListeners();
    }

    public static boolean isGameMode() {
        return gameMode;
    }

    private static MusicPlayer active() {
        return gameMode ? gameMusic : menuMusic;
    }

    private static MusicPlayer inactive() {
        return gameMode ? menuMusic : gameMusic;
    }

    // ================= NHẠC THUA =================

    /** Tắt nhạc game, phát nhạc thua từ đầu. Trả về false nếu thư mục lose_music trống. */
    public static boolean playLoseMusic() {
        if (!loseMusic.hasMusic()) {
            return false;
        }
        gameMusic.suspend();
        menuMusic.suspend();
        loseMusic.restart();
        return true;
    }

    /** Nhạc thua đang phát tới mili-giây thứ mấy (-1 nếu không phát). */
    public static long getLoseMusicMillis() {
        return loseMusic.positionMillis();
    }

    /** Tắt nhạc thua, cho nhạc game / menu chạy tiếp. */
    public static void stopLoseMusic() {
        loseMusic.suspend();
        active().activate();
        notifyListeners();
    }

    // ================= CONTROLS (used by the Now Playing popup) =================

    public static void playMusic() {
        active().activate();
    }

    public static void togglePause() {
        active().togglePause();
    }

    public static void nextTrack() {
        active().nextTrack();
    }

    public static void previousTrack() {
        active().previousTrack();
    }

    public static boolean isMusicPlaying() {
        return active().isPlaying();
    }

    public static boolean hasMusic() {
        return active().hasMusic();
    }

    public static String getCurrentTrackName() {
        return active().getCurrentTrackName();
    }

    // ================= VOLUME (0 - 100) =================

    public static int getMenuMusicVolume() {
        return menuMusic.getVolume();
    }

    public static void setMenuMusicVolume(int volume) {
        menuMusic.setVolume(volume);
    }

    public static int getGameMusicVolume() {
        return gameMusic.getVolume();
    }

    public static void setGameMusicVolume(int volume) {
        gameMusic.setVolume(volume);
        loseMusic.setVolume(volume);
    }

    public static int getSfxVolume() {
        return sfxVolume;
    }

    public static void setSfxVolume(int volume) {
        sfxVolume = Math.max(0, Math.min(100, volume));
    }

    // ================= SOUND EFFECTS =================

    public static void playSfx(String name) {
        LoadedSound sound = sfx.get(name);
        if (sound == null || sfxVolume == 0) {
            return;
        }
        try {
            Clip clip = AudioSystem.getClip();
            clip.open(sound.format(), sound.data(), 0, sound.data().length);
            applyVolume(clip, sfxVolume);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception e) {
            System.out.println("[Sound] Cannot play sfx '" + name + "': " + e.getMessage());
        }
    }

    // ================= HELPERS (also used by MusicPlayer) =================

    /** Âm lượng cho tiếng hiệu ứng (sfx). */
    static void applyVolume(Clip clip, int volume) {
        applyVolume(clip, volume, VOLUME_CURVE);
    }

    /** Âm lượng cho nhạc (menu, game, nhạc thua): to hơn sfx một chút ở cùng mức chỉnh. */
    static void applyMusicVolume(Clip clip, int volume) {
        applyVolume(clip, volume, MUSIC_CURVE);
    }

    private static void applyVolume(Clip clip, int volume, double curve) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);

        float dB;
        if (volume <= 0) {
            dB = gain.getMinimum();
        } else {
            double amplitude = Math.pow(volume / 100.0, curve);
            dB = (float) (20 * Math.log10(amplitude));
        }
        dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
        gain.setValue(dB);
    }

    static LoadedSound load(String resourcePath) {
        URL url = SoundManager.class.getResource(resourcePath);
        if (url == null) {
            return null;
        }
        try (AudioInputStream original = AudioSystem.getAudioInputStream(url)) {
            AudioFormat base = original.getFormat();
            AudioFormat pcm = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    base.getSampleRate(), 16, base.getChannels(),
                    base.getChannels() * 2, base.getSampleRate(), false);

            try (AudioInputStream converted = AudioSystem.getAudioInputStream(pcm, original)) {
                return new LoadedSound(pcm, converted.readAllBytes());
            }
        } catch (UnsupportedAudioFileException | IOException | IllegalArgumentException e) {
            System.out.println("[Sound] Cannot load " + resourcePath + ": " + e.getMessage());
            return null;
        }
    }

    static List<String> listResources(String folder, String extension) {
        List<String> result = new ArrayList<>();
        URL url = SoundManager.class.getResource("/" + folder);
        if (url == null) {
            System.out.println("[Sound] Folder not found: " + folder
                    + " (is 'resource' marked as Resources Root?)");
            return result;
        }

        try {
            URI uri = url.toURI();
            FileSystem jarFileSystem = null;
            Path dir;
            if ("jar".equals(uri.getScheme())) {
                jarFileSystem = FileSystems.newFileSystem(uri, Map.of());
                dir = jarFileSystem.getPath("/" + folder);
            } else {
                dir = Paths.get(uri);
            }

            try (Stream<Path> files = Files.list(dir)) {
                files.map(p -> p.getFileName().toString())
                        .filter(name -> name.toLowerCase().endsWith(extension))
                        .sorted()
                        .forEach(name -> result.add("/" + folder + "/" + name));
            } finally {
                if (jarFileSystem != null) {
                    jarFileSystem.close();
                }
            }
        } catch (Exception e) {
            System.out.println("[Sound] Cannot read folder " + folder + ": " + e.getMessage());
        }
        return result;
    }
}