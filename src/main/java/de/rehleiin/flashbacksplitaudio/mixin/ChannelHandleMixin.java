package de.rehleiin.flashbacksplitaudio.mixin;

import com.mojang.blaze3d.audio.Channel;
import de.rehleiin.flashbacksplitaudio.StemChannel;
import de.rehleiin.flashbacksplitaudio.Stems;
import java.util.function.Consumer;
import net.minecraft.client.sounds.ChannelAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChannelAccess.ChannelHandle.class)
public abstract class ChannelHandleMixin {
    @ModifyVariable(method = "execute", at = @At("HEAD"), argsOnly = true)
    private Consumer<Channel> flashbacksplitaudio$onOwnDevice(Consumer<Channel> action) {
        if (!Stems.active()) return action;
        return channel -> Stems.with(((StemChannel) channel).flashbacksplitaudio$stem(), () -> action.accept(channel));
    }
}
