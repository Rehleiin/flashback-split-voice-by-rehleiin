package de.rehleiin.flashbacksplitaudio.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.audio.SoundBuffer;
import de.rehleiin.flashbacksplitaudio.Stem;
import de.rehleiin.flashbacksplitaudio.Stems;
import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.OptionalInt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game uploads a sound once and shares it. Devices cannot share, so each track uploads its own copy. */
@Mixin(SoundBuffer.class)
public abstract class SoundBufferMixin {
    @Shadow private ByteBuffer data;
    @Shadow private boolean hasAlBuffer;
    @Shadow private int alBuffer;

    @Unique private ByteBuffer flashbacksplitaudio$samples;
    @Unique private Map<Stem, Integer> flashbacksplitaudio$copies;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void flashbacksplitaudio$keepSamples(CallbackInfo ci) {
        if (Stems.active()) this.flashbacksplitaudio$samples = this.data;
    }

    @WrapMethod(method = "getAlBuffer")
    private OptionalInt flashbacksplitaudio$ownCopy(Operation<OptionalInt> original) {
        Stem stem = Stems.current();
        if (stem == null) return original.call();
        if (this.flashbacksplitaudio$copies == null) this.flashbacksplitaudio$copies = new IdentityHashMap<>(2);
        Integer copy = this.flashbacksplitaudio$copies.get(stem);
        if (copy != null) return OptionalInt.of(copy);

        ByteBuffer dataBefore = this.data;
        boolean hadBuffer = this.hasAlBuffer;
        int bufferBefore = this.alBuffer;
        this.data = this.flashbacksplitaudio$samples;
        this.hasAlBuffer = false;
        try {
            OptionalInt id = original.call();
            if (id.isPresent()) this.flashbacksplitaudio$copies.put(stem, id.getAsInt());
            return id;
        } finally {
            this.data = dataBefore;
            this.hasAlBuffer = hadBuffer;
            this.alBuffer = bufferBefore;
        }
    }
}
