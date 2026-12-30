package de.rehleiin.flashbacksplitaudio.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.audio.Channel;
import de.rehleiin.flashbacksplitaudio.Stem;
import de.rehleiin.flashbacksplitaudio.StemChannel;
import de.rehleiin.flashbacksplitaudio.Stems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A channel remembers the device it was created on. These methods are also called outside of ChannelHandle.execute. */
@Mixin(Channel.class)
public abstract class ChannelMixin implements StemChannel {
    @Unique private final Stem flashbacksplitaudio$stem = Stems.current();

    @Override
    public Stem flashbacksplitaudio$stem() {
        return this.flashbacksplitaudio$stem;
    }

    @WrapMethod(method = {"destroy", "play", "pause", "unpause", "stop", "updateStream"})
    private void flashbacksplitaudio$onOwnDevice(Operation<Void> original) {
        Stems.with(this.flashbacksplitaudio$stem, () -> { original.call(); });
    }

    @WrapMethod(method = "getState")
    private int flashbacksplitaudio$stateOnOwnDevice(Operation<Integer> original) {
        return Stems.with(this.flashbacksplitaudio$stem, () -> original.call());
    }
}
