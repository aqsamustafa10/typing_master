package com.typingmaster.service;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Sound Service:
 * Synthesizes dynamic keyboard audio effects (key clicks, error beeps, finish chimes)
 * using standard javax.sound.sampled API. Zero external audio file dependencies.
 */
public class SoundService {
    private static boolean soundEnabled = true;

    public static boolean isSoundEnabled() {
        return soundEnabled;
    }

    public static void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
    }

    public static void playKeyClick() {
        if (!soundEnabled) return;
        new Thread(() -> playTone(750, 20, 0.15, ToneType.NOISE)).start();
    }

    public static void playErrorBeep() {
        if (!soundEnabled) return;
        new Thread(() -> playTone(240, 70, 0.35, ToneType.SQUARE)).start();
    }

    public static void playCompletionChime() {
        if (!soundEnabled) return;
        new Thread(() -> {
            playTone(523, 100, 0.3, ToneType.SINE); // C5
            try { Thread.sleep(90); } catch (InterruptedException ignored) {}
            playTone(659, 100, 0.3, ToneType.SINE); // E5
            try { Thread.sleep(90); } catch (InterruptedException ignored) {}
            playTone(784, 180, 0.4, ToneType.SINE); // G5
        }).start();
    }

    private enum ToneType { SINE, SQUARE, NOISE }

    private static void playTone(int frequency, int durationMs, double volume, ToneType type) {
        try {
            float sampleRate = 44100f;
            int numSamples = (int) (sampleRate * (durationMs / 1000.0));
            byte[] buffer = new byte[numSamples];

            for (int i = 0; i < numSamples; i++) {
                double time = i / sampleRate;
                double sample = 0;
                switch (type) {
                    case SINE -> sample = Math.sin(2.0 * Math.PI * frequency * time);
                    case SQUARE -> sample = Math.sin(2.0 * Math.PI * frequency * time) >= 0 ? 1.0 : -1.0;
                    case NOISE -> sample = (Math.random() * 2.0 - 1.0) * Math.exp(-time * 80.0);
                }
                // Fade out to prevent popping
                double decay = 1.0 - ((double) i / numSamples);
                short val = (short) (sample * decay * volume * Short.MAX_VALUE);
                buffer[i] = (byte) (val >> 8);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, true);
            SourceDataLine line = AudioSystem.getSourceDataLine(format);
            line.open(format, buffer.length);
            line.start();
            line.write(buffer, 0, buffer.length);
            line.drain();
            line.close();
        } catch (Exception ignored) {
            // Audio synthesis gracefully ignored if audio device unavailable
        }
    }
}

