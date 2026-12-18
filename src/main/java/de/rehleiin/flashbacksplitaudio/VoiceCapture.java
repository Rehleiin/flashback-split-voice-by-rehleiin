package de.rehleiin.flashbacksplitaudio;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.exporting.ExportSettings;
import com.moulberry.flashback.packet.FlashbackVoiceChatSound;
import com.moulberry.flashback.playback.ReplayServer;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Collects replayed voice chat while Flashback exports, and writes it next to the video. */
public final class VoiceCapture {
    private static final Logger LOGGER = LoggerFactory.getLogger("Flashback Split Audio");

    private static boolean active;
    private static Path output;
    private static long timeline;
    private static VoiceTrack me;
    private static VoiceTrack others;

    private VoiceCapture() {}

    public static synchronized void start(ExportSettings settings) {
        active = false;
        if (!SplitAudioConfig.enabled() || settings == null || settings.output() == null || !settings.recordAudio()) return;
        output = settings.output();
        timeline = 0;
        me = new VoiceTrack();
        others = new VoiceTrack();
        active = true;
    }

    /** Called after Flashback rendered a block of game audio for the video. */
    public static synchronized void advance(int samples) {
        if (active && samples > 0) timeline += samples;
    }

    /** Captures the sound; returns true if it should be kept out of the video. */
    public static synchronized boolean voice(FlashbackVoiceChatSound sound) {
        if (!active || sound == null) return false;
        UUID source = sound.source();
        boolean own = isRecordingPlayer(source);
        VoiceTrack track = (own && SplitAudioConfig.separateMe()) ? me : others;
        track.add(source, sound.samples(), timeline);
        return SplitAudioConfig.muteInVideo();
    }

    private static boolean isRecordingPlayer(UUID source) {
        if (source == null) return false;
        try {
            ReplayServer server = Flashback.getReplayServer();
            Minecraft mc = Minecraft.getInstance();
            if (server == null || mc.level == null) return false;
            Entity player = mc.level.getEntity(server.getLocalPlayerId());
            return player != null && source.equals(player.getUUID());
        } catch (Throwable t) {
            return false;
        }
    }

    public static synchronized void finish() {
        if (!active) return;
        active = false;
        try {
            String name = output.getFileName().toString();
            int dot = name.lastIndexOf('.');
            String base = dot > 0 ? name.substring(0, dot) : name;
            Path folder = output.toAbsolutePath().getParent();
            if (SplitAudioConfig.separateMe()) {
                if (!me.isEmpty()) me.write(folder.resolve(base + "_voice_me.wav"), timeline);
                if (!others.isEmpty()) others.write(folder.resolve(base + "_voice_others.wav"), timeline);
            } else if (!others.isEmpty()) {
                others.write(folder.resolve(base + "_voice.wav"), timeline);
            }
        } catch (Throwable t) {
            LOGGER.error("Could not write voice tracks", t);
        } finally {
            me = null;
            others = null;
        }
    }

    public static synchronized void cancel() {
        active = false;
        me = null;
        others = null;
    }
}
