package de.rehleiin.flashbacksplitaudio;

import com.moulberry.flashback.Flashback;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTThreadLocalContext;
import org.lwjgl.openal.SOFTLoopback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Music and ambience on their own tracks. While Flashback exports, its sound engine plays into a loopback device.
 * Each track gets a second device of the same kind: the sounds that belong to it are created there instead,
 * and every block Flashback renders is rendered from the track's device too.
 */
public final class Stems {
    private static final Logger LOGGER = LoggerFactory.getLogger("Flashback Split Audio");
    private static final int AL_SOURCE_DISTANCE_MODEL = 512;
    private static final int ALC_MAX_AUXILIARY_SENDS = 0x20003;

    private static final ThreadLocal<Stem> CURRENT = new ThreadLocal<>();
    private static final ThreadLocal<Stem> NEXT = new ThreadLocal<>();

    private static volatile Stem music;
    private static volatile Stem ambience;
    private static long mainDevice;
    private static boolean removeFromVideo;
    private static FloatBuffer block;

    private Stems() {}

    // ---- devices ----

    /** Called when the sound engine has opened its device. */
    public static synchronized void open(long device) {
        close();
        if (!SplitAudioConfig.music() && !SplitAudioConfig.ambience()) return;
        if (!Flashback.isExporting() || !Flashback.EXPORT_JOB.getSettings().recordAudio()) return;
        try {
            if (!ALC10.alcIsExtensionPresent(0L, "ALC_EXT_thread_local_context")) {
                LOGGER.error("No separate music and ambience tracks: this OpenAL has no thread local contexts");
                return;
            }
            mainDevice = device;
            removeFromVideo = SplitAudioConfig.muteStemsInVideo();
            if (SplitAudioConfig.music()) music = create("_music");
            if (SplitAudioConfig.ambience()) ambience = create("_ambience");
        } catch (Throwable t) {
            LOGGER.error("Could not prepare separate music and ambience tracks", t);
            close();
        }
    }

    private static Stem create(String suffix) {
        int channelFormat = ALC10.alcGetInteger(mainDevice, SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT);
        int channels = channelFormat == SOFTLoopback.ALC_STEREO_SOFT ? 2 : 1;
        long device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((CharSequence) null);
        if (device == 0L) throw new IllegalStateException("No loopback device");
        long context = ALC10.alcCreateContext(device, new int[]{
            SOFTLoopback.ALC_FORMAT_TYPE_SOFT, SOFTLoopback.ALC_FLOAT_SOFT,
            SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT, channels == 2 ? SOFTLoopback.ALC_STEREO_SOFT : SOFTLoopback.ALC_MONO_SOFT,
            ALC10.ALC_FREQUENCY, VoiceTrack.SAMPLE_RATE,
            ALC_MAX_AUXILIARY_SENDS, 4,
            0});
        if (context == 0L) {
            ALC10.alcCloseDevice(device);
            throw new IllegalStateException("No context for loopback device");
        }
        Stem stem = new Stem(suffix, device, context, channels);
        with(stem, () -> {
            AL10.alEnable(AL_SOURCE_DISTANCE_MODEL);
            initSoundPhysics();
        });
        return stem;
    }

    /**
     * Sound Physics Remastered keeps its reverb slots and filters in static fields. Creating them in the same order on
     * a fresh device gives them the same ids, so its reverb also works for sounds on a separate track. The game's own
     * device is set up after this and has the last word on those fields.
     */
    private static void initSoundPhysics() {
        if (!FabricLoader.getInstance().isModLoaded("sound_physics_remastered")) return;
        try {
            Class.forName("com.sonicether.soundphysics.SoundPhysics").getMethod("init").invoke(null);
        } catch (Throwable t) {
            LOGGER.warn("Sound Physics reverb is missing on the separate tracks: {}", t.toString());
        }
    }

    /** Called when the sound engine has closed its device and all channels are gone. */
    public static synchronized void close() {
        finish();
        Stem[] old = {music, ambience};
        music = null;
        ambience = null;
        block = null;
        for (Stem stem : old) {
            if (stem == null) continue;
            stem.closed = true;
            ALC10.alcDestroyContext(stem.context);
            ALC10.alcCloseDevice(stem.device);
        }
    }

    public static boolean active() {
        return music != null || ambience != null;
    }

    // ---- routing ----

    public static Stem current() {
        return CURRENT.get();
    }

    /** Runs OpenAL calls on the track's device, or on the game's own device for null. */
    public static <T> T with(Stem stem, Supplier<T> action) {
        Stem before = CURRENT.get();
        if (before == stem || (stem != null && stem.closed)) return action.get();
        select(stem);
        try {
            return action.get();
        } finally {
            select(before);
        }
    }

    public static void with(Stem stem, Runnable action) {
        if (stem != null && stem.closed) return;
        with(stem, () -> {
            action.run();
            return null;
        });
    }

    private static void select(Stem stem) {
        EXTThreadLocalContext.alcSetThreadContext(stem == null ? 0L : stem.context);
        CURRENT.set(stem);
    }

    /** The channel that is requested inside action is created on the track of the sound. */
    public static <T> T requesting(Stem stem, Supplier<T> action) {
        NEXT.set(stem);
        try {
            return action.get();
        } finally {
            NEXT.remove();
        }
    }

    public static Stem requested() {
        return NEXT.get();
    }

    public static Stem music() {
        return music;
    }

    public static Stem of(SoundInstance sound) {
        if (!active()) return null;
        SoundSource source = sound.getSource();
        if (source == SoundSource.MUSIC || source == SoundSource.RECORDS) return music;
        return isAmbience(source, sound.getIdentifier()) ? ambience : null;
    }

    /** Weather and ambient sounds, plus the sounds that blocks in the landscape make on their own. */
    static boolean isAmbience(SoundSource source, Identifier id) {
        if (source == SoundSource.AMBIENT || source == SoundSource.WEATHER) return true;
        if (id.getNamespace().equals("ambientsounds")) return true;
        if (source != SoundSource.BLOCKS) return false;
        String path = id.getPath();
        return path.endsWith("ambient") || path.endsWith(".idle") || path.endsWith("lava.pop")
            || path.endsWith("campfire.crackle") || path.contains("dripstone.drip") || path.contains("ambient_");
    }

    /**
     * With the music slider at 0 there would be nothing to put on the music track, so the track then ignores the slider.
     * Only if the music stays out of the video: nobody who turned music off wants to hear it there.
     */
    public static boolean ignoresMusicSlider() {
        return music != null && removeFromVideo;
    }

    // ---- recording ----

    public static synchronized void start(Path output) {
        for (Stem stem : new Stem[]{music, ambience}) {
            if (stem == null) continue;
            try {
                stem.file = new WavFile(VoiceCapture.beside(output, stem.suffix), stem.channels);
            } catch (IOException e) {
                LOGGER.error("Could not create the {} track", stem.suffix, e);
            }
        }
    }

    /** Called after Flashback rendered a block of game audio for the video. */
    public static synchronized void render(long device, FloatBuffer video, int samples) {
        if (!active() || device != mainDevice || samples <= 0) return;
        List<Stem> stems = new ArrayList<>(2);
        if (music != null) stems.add(music);
        if (ambience != null) stems.add(ambience);

        float[] gain = new float[1], position = new float[3], velocity = new float[3], orientation = new float[6];
        AL10.alGetListenerf(AL10.AL_GAIN, gain);
        AL10.alGetListenerfv(AL10.AL_POSITION, position);
        AL10.alGetListenerfv(AL10.AL_VELOCITY, velocity);
        AL10.alGetListenerfv(AL10.AL_ORIENTATION, orientation);

        for (Stem stem : stems) {
            with(stem, () -> {
                AL10.alListenerf(AL10.AL_GAIN, gain[0]);
                AL10.alListenerfv(AL10.AL_POSITION, position);
                AL10.alListenerfv(AL10.AL_VELOCITY, velocity);
                AL10.alListenerfv(AL10.AL_ORIENTATION, orientation);
            });
            int count = samples * stem.channels;
            if (block == null || block.capacity() < count) {
                block = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            }
            SOFTLoopback.alcRenderSamplesSOFT(stem.device, block, samples);
            if (!removeFromVideo) {
                int base = video.position();
                for (int i = 0; i < count; i++) video.put(base + i, video.get(base + i) + block.get(i));
            }
            if (stem.file == null) continue;
            try {
                for (int i = 0; i < count; i++) stem.file.sample(block.get(i));
            } catch (IOException e) {
                LOGGER.error("Could not write the {} track", stem.suffix, e);
                finish(stem);
            }
        }
    }

    public static synchronized void finish() {
        finish(music);
        finish(ambience);
    }

    private static void finish(Stem stem) {
        if (stem == null || stem.file == null) return;
        WavFile file = stem.file;
        stem.file = null;
        try {
            file.close();
        } catch (IOException e) {
            LOGGER.error("Could not finish the {} track", stem.suffix, e);
        }
    }
}
