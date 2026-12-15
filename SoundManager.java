package visual;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SoundManager {
    private static final ExecutorService SOUND_POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Game-Sound-Thread");
        t.setDaemon(true);
        return t;
    });

    public static void playWaterSpawn() {
        playTone(540, 45, 0.15);
    }

    public static void playFireSpawn() {
        playTone(320, 45, 0.15);
    }

    public static void playSplash() {
        playTone(260, 60, 0.18);
    }

    public static void playGateBonus() {
        playTone(740, 80, 0.2);
    }

    public static void playGatePenalty() {
        playTone(190, 90, 0.2);
    }

    public static void playVictory() {
        SOUND_POOL.submit(() -> {
            beepSync(523, 110, 0.25);
            beepSync(659, 110, 0.25);
            beepSync(784, 220, 0.28);
        });
    }

    private static void playTone(int hz, int durationMs, double volume) {
        SOUND_POOL.submit(() -> beepSync(hz, durationMs, volume));
    }

    private static void beepSync(int hz, int durationMs, double volume) {
        try {
            float sampleRate = 22050f;
            int numSamples = (int) ((durationMs / 1000.0) * sampleRate);
            byte[] buffer = new byte[numSamples];
            for (int i = 0; i < numSamples; i++) {
                double angle = 2.0 * Math.PI * i * hz / sampleRate;
                double envelope = 1.0 - (i / (double) numSamples);
                buffer[i] = (byte) (Math.sin(angle) * 127.0 * volume * envelope);
            }
            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format);
                line.start();
                line.write(buffer, 0, buffer.length);
                line.drain();
            }
        } catch (Exception ignored) {
        }
    }
}