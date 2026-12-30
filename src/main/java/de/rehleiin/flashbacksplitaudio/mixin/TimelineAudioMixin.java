package de.rehleiin.flashbacksplitaudio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Library;
import de.rehleiin.flashbacksplitaudio.Stems;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.sounds.ChannelAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Audio files on Flashback's timeline belong to the music track. */
@Mixin(targets = "com.moulberry.flashback.sound.FlashbackAudioManager", remap = false)
public abstract class TimelineAudioMixin {
    @WrapOperation(method = "playAt", remap = false, require = 0, at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/client/sounds/ChannelAccess;createHandle(Lcom/mojang/blaze3d/audio/Library$Pool;)Ljava/util/concurrent/CompletableFuture;"))
    private static CompletableFuture<ChannelAccess.ChannelHandle> flashbacksplitaudio$musicTrack(ChannelAccess channels, Library.Pool pool,
            Operation<CompletableFuture<ChannelAccess.ChannelHandle>> original) {
        return Stems.requesting(Stems.music(), () -> original.call(channels, pool));
    }
}
