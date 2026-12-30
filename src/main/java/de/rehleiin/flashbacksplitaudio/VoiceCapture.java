package de.rehleiin.flashbacksplitaudio;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.exporting.ExportSettings;
import com.moulberry.flashback.packet.FlashbackVoiceChatSound;
import com.moulberry.flashback.playback.ReplayServer;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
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
        me = new VoiceTrack(1);
        others = new VoiceTrack(SplitAudioConfig.directional() ? 2 : 1);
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
        float[] gains = (own || !SplitAudioConfig.directional()) ? FULL : directionalGains(sound);
        track.add(source, sound.samples(), timeline, gains[0], gains[1]);
        return SplitAudioConfig.muteInVideo();
    }

    private static final float[] FULL = {1f, 1f};

    /** Others as heard from the export camera: quieter with distance, left/right by direction. */
    private static float[] directionalGains(FlashbackVoiceChatSound sound) {
        try {
            Vec3 at;
            float range;
            if (sound instanceof FlashbackVoiceChatSound.SoundLocational located) {
                at = located.position();
                range = located.distance();
            } else if (sound instanceof FlashbackVoiceChatSound.SoundEntity entity) {
                Minecraft mc = Minecraft.getInstance();
                Player player = mc.level == null ? null : mc.level.getPlayerByUUID(entity.source());
                if (player == null) return FULL;
                at = player.getEyePosition();
                range = entity.distance();
            } else {
                return FULL;
            }
            Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
            Vec3 cam = camera.position();
            if (at == null || cam == null) return FULL;
            return Spatial.gains(cam.x, cam.y, cam.z, camera.yRot(), at.x, at.y, at.z, range);
        } catch (Throwable t) {
            return FULL;
        }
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

    /** my-video.mp4 becomes my-video_suffix.wav in the same folder. */
    static Path beside(Path output, String suffix) {
        String name = output.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        return output.toAbsolutePath().getParent().resolve(base + suffix + ".wav");
    }

    public static synchronized void finish() {
        if (!active) return;
        active = false;
        try {
            if (SplitAudioConfig.separateMe()) {
                if (!me.isEmpty()) me.write(beside(output, "_voice_me"), timeline);
                if (!others.isEmpty()) others.write(beside(output, "_voice_others"), timeline);
            } else if (!others.isEmpty()) {
                others.write(beside(output, "_voice"), timeline);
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
