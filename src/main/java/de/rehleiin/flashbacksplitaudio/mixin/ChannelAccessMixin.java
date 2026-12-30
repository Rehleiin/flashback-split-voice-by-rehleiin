package de.rehleiin.flashbacksplitaudio.mixin;

import de.rehleiin.flashbacksplitaudio.Stem;
import de.rehleiin.flashbacksplitaudio.Stems;
import net.minecraft.client.sounds.ChannelAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ChannelAccess.class)
public abstract class ChannelAccessMixin {
    @ModifyArg(method = "createHandle", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/Executor;execute(Ljava/lang/Runnable;)V"))
    private Runnable flashbacksplitaudio$createOnTrack(Runnable create) {
        Stem stem = Stems.requested();
        return stem == null ? create : () -> Stems.with(stem, create);
    }
}
