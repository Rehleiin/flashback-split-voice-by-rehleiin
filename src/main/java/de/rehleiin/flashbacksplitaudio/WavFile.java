package de.rehleiin.flashbacksplitaudio;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** A 48 kHz 16 bit WAV file that is written while the export runs, so long exports need no extra memory. */
final class WavFile {
    private static final int HEADER = 44;

    private final Path path;
    private final int channels;
    private final FileChannel out;
    private final ByteBuffer pending = ByteBuffer.allocateDirect(1 << 20).order(ByteOrder.LITTLE_ENDIAN);
    private long dataBytes;
    private boolean audible;

    WavFile(Path path, int channels) throws IOException {
        this.path = path;
        this.channels = channels;
        this.out = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        writeHeader();
        out.position(HEADER);
    }

    void sample(float value) throws IOException {
        int v = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value * 32767f)));
        if (v != 0) audible = true;
        if (pending.remaining() < 2) flush();
        pending.putShort((short) v);
    }

    /** Also updates the header, so the file stays playable if the game crashes during the export. */
    private void flush() throws IOException {
        pending.flip();
        dataBytes += pending.remaining();
        while (pending.hasRemaining()) out.write(pending);
        pending.clear();
        writeHeader();
    }

    private void writeHeader() throws IOException {
        int frame = channels * 2;
        ByteBuffer h = ByteBuffer.allocate(HEADER).order(ByteOrder.LITTLE_ENDIAN);
        h.put(new byte[]{'R', 'I', 'F', 'F'}).putInt((int) (36 + dataBytes));
        h.put(new byte[]{'W', 'A', 'V', 'E', 'f', 'm', 't', ' '}).putInt(16).putShort((short) 1).putShort((short) channels);
        h.putInt(VoiceTrack.SAMPLE_RATE).putInt(VoiceTrack.SAMPLE_RATE * frame).putShort((short) frame).putShort((short) 16);
        h.put(new byte[]{'d', 'a', 't', 'a'}).putInt((int) dataBytes).flip();
        out.write(h, 0);
    }

    /** Finishes the file; a track without any sound is removed again. */
    void close() throws IOException {
        try (out) {
            flush();
        }
        if (!audible) Files.deleteIfExists(path);
    }
}
