package de.rehleiin.flashbacksplitaudio;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class SplitAudioConfig {
    private static boolean loaded;
    private static boolean enabled = true;
    private static boolean separateMe = true;
    private static boolean muteInVideo = true;
    private static boolean directional = false;
    private static boolean music = false;
    private static boolean ambience = false;
    private static boolean muteStemsInVideo = true;

    private SplitAudioConfig() {}

    public static boolean enabled() { ensure(); return enabled; }
    public static boolean separateMe() { ensure(); return separateMe; }
    public static boolean muteInVideo() { ensure(); return muteInVideo; }
    public static boolean directional() { ensure(); return directional; }
    public static boolean music() { ensure(); return music; }
    public static boolean ambience() { ensure(); return ambience; }
    public static boolean muteStemsInVideo() { ensure(); return muteStemsInVideo; }

    public static void setEnabled(boolean v) { ensure(); enabled = v; save(); }
    public static void setSeparateMe(boolean v) { ensure(); separateMe = v; save(); }
    public static void setMuteInVideo(boolean v) { ensure(); muteInVideo = v; save(); }
    public static void setDirectional(boolean v) { ensure(); directional = v; save(); }
    public static void setMusic(boolean v) { ensure(); music = v; save(); }
    public static void setAmbience(boolean v) { ensure(); ambience = v; save(); }
    public static void setMuteStemsInVideo(boolean v) { ensure(); muteStemsInVideo = v; save(); }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("flashback-split-audio.properties");
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("separate_own_voice", Boolean.toString(separateMe));
        p.setProperty("remove_voice_from_video", Boolean.toString(muteInVideo));
        p.setProperty("directional_voices", Boolean.toString(directional));
        p.setProperty("music_track", Boolean.toString(music));
        p.setProperty("ambience_track", Boolean.toString(ambience));
        p.setProperty("remove_music_and_ambience_from_video", Boolean.toString(muteStemsInVideo));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Flashback Split Audio");
        } catch (IOException ignored) {}
    }

    private static boolean read(Properties p, String key) {
        return !"false".equalsIgnoreCase(p.getProperty(key, "true").trim());
    }

    private static boolean readOff(Properties p, String key) {
        return "true".equalsIgnoreCase(p.getProperty(key, "false").trim());
    }

    private static synchronized void ensure() {
        if (loaded) return;
        loaded = true;
        Path f = file();
        if (!Files.exists(f)) { save(); return; }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f)) { p.load(r); } catch (IOException ignored) {}
        enabled = read(p, "enabled");
        separateMe = read(p, "separate_own_voice");
        muteInVideo = read(p, "remove_voice_from_video");
        directional = readOff(p, "directional_voices");
        music = readOff(p, "music_track");
        ambience = readOff(p, "ambience_track");
        muteStemsInVideo = read(p, "remove_music_and_ambience_from_video");
        save();
    }
}
