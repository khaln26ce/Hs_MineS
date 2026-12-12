package minesweeper.audio;

import javax.sound.sampled.Clip;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineEvent;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

/** Plays one playlist (one folder of .wav files), looping forever. */
class MusicPlayer {

    private final String folder;
    private final Runnable onChange;
    private final List<String> playlist = new ArrayList<>();

    private volatile Clip clip;
    private volatile boolean paused = false;     // the player pressed pause
    private volatile boolean suspended = false;  // another playlist is playing right now
    private int trackIndex = 0;
    private int volume;

    MusicPlayer(String folder, int volume, Runnable onChange) {
        this.folder = folder;
        this.volume = volume;
        this.onChange = onChange;
    }

    void loadPlaylist() {
        playlist.clear();
        playlist.addAll(SoundManager.listResources(folder, ".wav"));
        System.out.println("[Sound] " + folder + ": " + playlist.size() + " track(s) found");
    }

    // ================= SWITCHING BETWEEN MENU AND GAME =================

    /** Start (or continue from where it stopped). */
    void activate() {
        suspended = false;
        Clip current = clip;
        if (current == null) {
            if (!paused) {
                playTrack(trackIndex);
            }
        } else if (!paused) {
            current.start();
        }
    }

    /** Mở sẵn bài hiện tại nhưng chưa phát, để lúc cần là phát được ngay. */
    void preload() {
        suspended = true;
        if (clip == null) {
            playTrack(trackIndex);
        }
    }

    /** Phát lại từ đầu bài hiện tại (dùng cho nhạc thua). */
    void restart() {
        suspended = false;
        paused = false;
        Clip current = clip;
        if (current == null) {
            playTrack(trackIndex);
            return;
        }
        current.setFramePosition(0);     // tua về đầu bài, không cần đọc lại file
        current.start();
        onChange.run();
    }

    /** Stop for now but remember the position, so activate() continues from there. */
    void suspend() {
        suspended = true;
        Clip current = clip;
        if (current != null) {
            current.stop();
        }
    }

    // ================= CONTROLS =================

    void togglePause() {
        Clip current = clip;
        if (current == null) {
            paused = false;
            playTrack(trackIndex);
            return;
        }
        if (paused) {
            paused = false;
            current.start();
        } else {
            paused = true;
            current.stop();
        }
        onChange.run();
    }

    void nextTrack() {
        playTrack(trackIndex + 1);
    }

    void previousTrack() {
        playTrack(trackIndex - 1);
    }

    private void playTrack(int index) {
        stopClip();
        if (playlist.isEmpty()) {
            onChange.run();
            return;
        }

        trackIndex = Math.floorMod(index, playlist.size());
        SoundManager.LoadedSound sound = SoundManager.load(playlist.get(trackIndex));
        if (sound == null) {
            playlist.remove(trackIndex);
            playTrack(trackIndex);
            return;
        }

        try {
            Clip newClip = AudioSystem.getClip();
            newClip.open(sound.format(), sound.data(), 0, sound.data().length);
            newClip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    SwingUtilities.invokeLater(() -> {
                        boolean endedByItself = newClip == clip && !paused && !suspended;
                        if (endedByItself) {
                            nextTrack();
                        }
                    });
                }
            });

            SoundManager.applyMusicVolume(newClip, volume);
            paused = false;
            clip = newClip;
            if (!suspended) {
                newClip.start();
            }
        } catch (Exception e) {
            System.out.println("[Sound] Cannot play music: " + e.getMessage());
        }
        onChange.run();
    }

    private void stopClip() {
        Clip old = clip;
        clip = null;
        if (old != null) {
            old.stop();
            old.close();
        }
    }

    // ================= INFO & VOLUME =================

    boolean isPlaying() {
        return clip != null && !paused && !suspended;
    }

    /** Đang phát tới mili-giây thứ mấy của bài (-1 nếu không phát). */
    long positionMillis() {
        Clip current = clip;
        if (current == null || !isPlaying()) {
            return -1;
        }
        return (long) (current.getFramePosition() * 1000L / current.getFormat().getFrameRate());
    }

    boolean hasMusic() {
        return !playlist.isEmpty();
    }

    String getCurrentTrackName() {
        if (playlist.isEmpty()) {
            return "No music in '" + folder + "'";
        }
        String path = playlist.get(trackIndex);
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        return fileName.substring(0, fileName.length() - 4).replace('_', ' ');
    }

    int getVolume() {
        return volume;
    }

    void setVolume(int volume) {
        this.volume = Math.max(0, Math.min(100, volume));
        Clip current = clip;
        if (current != null) {
            SoundManager.applyMusicVolume(current, this.volume);
        }
    }
}