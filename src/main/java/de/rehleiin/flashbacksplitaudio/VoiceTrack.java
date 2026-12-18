package de.rehleiin.flashbacksplitaudio;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A mono 48 kHz track that speakers are mixed into. */
final class VoiceTrack {
    static final int SAMPLE_RATE = 48000;
    /** Packets that arrive up to this late are joined seamlessly instead of leaving a gap. */
    private static final long JOIN_TOLERANCE = SAMPLE_RATE * 3 / 10;

    private int[] mix = new int[SAMPLE_RATE * 60];
    private long length;
    private final Map<UUID, Long> speakerEnd = new HashMap<>();

    boolean isEmpty() { return length == 0; }

    void add(UUID speaker, short[] samples, long timelinePos) {
        if (samples == null || samples.length == 0) return;
        Long end = speakerEnd.get(speaker);
        long start;
        if (end == null || end < timelinePos - JOIN_TOLERANCE) {
            start = timelinePos;
        } else {
            start = end;
        }
        ensure(start + samples.length);
        int s = (int) start;
        for (int i = 0; i < samples.length; i++) mix[s + i] += samples[i];
        speakerEnd.put(speaker, start + samples.length);
        length = Math.max(length, start + samples.length);
    }

    private void ensure(long needed) {
        if (needed > Integer.MAX_VALUE - 8) throw new IllegalStateException("Voice track too long");
        if (needed <= mix.length) return;
        int size = mix.length;
        while (size < needed) size = (int) Math.min((long) size * 2, Integer.MAX_VALUE - 8);
        mix = Arrays.copyOf(mix, size);
    }

    void write(Path file, long totalSamples) throws IOException {
        long frames = Math.max(length, totalSamples);
        ensure(frames);
        long dataBytes = frames * 2;
        try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(file), 1 << 16)) {
            out.write(new byte[]{'R', 'I', 'F', 'F'});
            le32(out, 36 + dataBytes);
            out.write(new byte[]{'W', 'A', 'V', 'E', 'f', 'm', 't', ' '});
            le32(out, 16);
            le16(out, 1);
            le16(out, 1);
            le32(out, SAMPLE_RATE);
            le32(out, SAMPLE_RATE * 2L);
            le16(out, 2);
            le16(out, 16);
            out.write(new byte[]{'d', 'a', 't', 'a'});
            le32(out, dataBytes);
            for (long i = 0; i < frames; i++) {
                int v = mix[(int) i];
                if (v > Short.MAX_VALUE) v = Short.MAX_VALUE;
                if (v < Short.MIN_VALUE) v = Short.MIN_VALUE;
                out.write(v & 0xFF);
                out.write((v >> 8) & 0xFF);
            }
        }
    }

    private static void le16(OutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }

    private static void le32(OutputStream out, long v) throws IOException {
        out.write((int) (v & 0xFF));
        out.write((int) ((v >> 8) & 0xFF));
        out.write((int) ((v >> 16) & 0xFF));
        out.write((int) ((v >> 24) & 0xFF));
    }
}
