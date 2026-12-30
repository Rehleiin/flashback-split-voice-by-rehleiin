package de.rehleiin.flashbacksplitaudio;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class SplitAudioConfigScreen extends Screen {
    private final Screen parent;
    private int row;

    public SplitAudioConfigScreen(Screen parent) {
        super(Component.translatable("flashback_split_audio.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        StringWidget heading = new StringWidget(0, 20, this.title, this.font);
        heading.setX((this.width - heading.getWidth()) / 2);
        this.addRenderableWidget(heading);

        this.row = Math.max(36, this.height / 2 - 84);
        toggle("enabled", SplitAudioConfig.enabled(), SplitAudioConfig::setEnabled);
        toggle("separate", SplitAudioConfig.separateMe(), SplitAudioConfig::setSeparateMe);
        toggle("mute_in_video", SplitAudioConfig.muteInVideo(), SplitAudioConfig::setMuteInVideo);
        toggle("directional", SplitAudioConfig.directional(), SplitAudioConfig::setDirectional);
        toggle("music", SplitAudioConfig.music(), SplitAudioConfig::setMusic);
        toggle("ambience", SplitAudioConfig.ambience(), SplitAudioConfig::setAmbience);
        toggle("mute_stems_in_video", SplitAudioConfig.muteStemsInVideo(), SplitAudioConfig::setMuteStemsInVideo);

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
            .bounds(this.width / 2 - 100, this.height - 27, 200, 20).build());
    }

    private void toggle(String key, boolean value, Consumer<Boolean> setter) {
        this.addRenderableWidget(CycleButton.booleanBuilder(
                Component.translatable("flashback_split_audio.config.on"),
                Component.translatable("flashback_split_audio.config.off"), value)
            .create(this.width / 2 - 140, this.row, 280, 20,
                Component.translatable("flashback_split_audio.config." + key),
                (button, newValue) -> setter.accept(newValue)));
        this.row += 24;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
