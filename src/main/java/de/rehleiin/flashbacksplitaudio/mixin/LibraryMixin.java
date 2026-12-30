package de.rehleiin.flashbacksplitaudio.mixin;

import com.mojang.blaze3d.audio.Library;
import de.rehleiin.flashbacksplitaudio.Stems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Library.class)
public abstract class LibraryMixin {
    @Shadow private long currentDevice;

    @Inject(method = "init", at = @At("RETURN"))
    private void flashbacksplitaudio$open(CallbackInfo ci) {
        Stems.open(this.currentDevice);
    }

    @Inject(method = "cleanup", at = @At("RETURN"))
    private void flashbacksplitaudio$close(CallbackInfo ci) {
        Stems.close();
    }
}
