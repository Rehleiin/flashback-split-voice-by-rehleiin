package de.rehleiin.flashbacksplitaudio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Library;
import de.rehleiin.flashbacksplitaudio.Stems;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Options;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @WrapOperation(method = "play", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/sounds/ChannelAccess;createHandle(Lcom/mojang/blaze3d/audio/Library$Pool;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<ChannelAccess.ChannelHandle> flashbacksplitaudio$chooseTrack(ChannelAccess channels, Library.Pool pool,
            Operation<CompletableFuture<ChannelAccess.ChannelHandle>> original, SoundInstance instance) {
        return Stems.requesting(Stems.of(instance), () -> original.call(channels, pool));
    }

    @WrapOperation(method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Options;getFinalSoundSourceVolume(Lnet/minecraft/sounds/SoundSource;)F"))
    private float flashbacksplitaudio$musicTrackWithoutSlider(Options options, SoundSource source, Operation<Float> original) {
        float volume = original.call(options, source);
        return volume == 0f && source == SoundSource.MUSIC && Stems.ignoresMusicSlider()
            ? original.call(options, SoundSource.MASTER) : volume;
    }
}
