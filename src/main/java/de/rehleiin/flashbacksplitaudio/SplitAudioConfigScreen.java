package de.rehleiin.flashbacksplitaudio;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class SplitAudioConfigScreen extends Screen {
    private final Screen parent;

    public SplitAudioConfigScreen(Screen parent) {
        super(Component.translatable("flashback_split_audio.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        StringWidget heading = new StringWidget(0, 20, this.title, this.font);
        heading.setX((this.width - heading.getWidth()) / 2);
        this.addRenderableWidget(heading);

        Component on = Component.translatable("flashback_split_audio.config.on");
        Component off = Component.translatable("flashback_split_audio.config.off");

        this.addRenderableWidget(CycleButton.booleanBuilder(on, off, SplitAudioConfig.enabled())
            .create(this.width / 2 - 125, this.height / 2 - 50, 250, 20,
                Component.translatable("flashback_split_audio.config.enabled"),
                (button, value) -> SplitAudioConfig.setEnabled(value)));

        this.addRenderableWidget(CycleButton.booleanBuilder(on, off, SplitAudioConfig.separateMe())
            .create(this.width / 2 - 125, this.height / 2 - 24, 250, 20,
                Component.translatable("flashback_split_audio.config.separate"),
                (button, value) -> SplitAudioConfig.setSeparateMe(value)));

        this.addRenderableWidget(CycleButton.booleanBuilder(on, off, SplitAudioConfig.muteInVideo())
            .create(this.width / 2 - 125, this.height / 2 + 2, 250, 20,
                Component.translatable("flashback_split_audio.config.mute_in_video"),
                (button, value) -> SplitAudioConfig.setMuteInVideo(value)));

        this.addRenderableWidget(CycleButton.booleanBuilder(on, off, SplitAudioConfig.directional())
            .create(this.width / 2 - 125, this.height / 2 + 28, 250, 20,
                Component.translatable("flashback_split_audio.config.directional"),
                (button, value) -> SplitAudioConfig.setDirectional(value)));

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
            .bounds(this.width / 2 - 100, this.height - 27, 200, 20).build());
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
