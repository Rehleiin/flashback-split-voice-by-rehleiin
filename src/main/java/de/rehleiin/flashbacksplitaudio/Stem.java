package de.rehleiin.flashbacksplitaudio;

/** A group of game sounds that gets its own track, rendered on its own OpenAL loopback device. */
public final class Stem {
    final String suffix;
    final long device;
    final long context;
    final int channels;
    boolean closed;
    WavFile file;

    Stem(String suffix, long device, long context, int channels) {
        this.suffix = suffix;
        this.device = device;
        this.context = context;
        this.channels = channels;
    }
}
