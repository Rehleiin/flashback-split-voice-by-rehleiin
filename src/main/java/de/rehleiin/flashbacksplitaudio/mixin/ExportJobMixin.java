package de.rehleiin.flashbacksplitaudio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.exporting.ExportJob;
import com.moulberry.flashback.exporting.ExportSettings;
import de.rehleiin.flashbacksplitaudio.Stems;
import de.rehleiin.flashbacksplitaudio.VoiceCapture;
import java.nio.FloatBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.moulberry.flashback.exporting.ExportJob", remap = false)
public abstract class ExportJobMixin {
    private static final String DO_EXPORT = "doExport(Lcom/moulberry/flashback/exporting/VideoWriter;Lcom/moulberry/flashback/exporting/SaveableFramebufferQueue;)V";

    @Inject(method = DO_EXPORT, at = @At("HEAD"), remap = false, require = 1)
    private void flashbacksplitaudio$start(CallbackInfo ci) {
        ExportSettings settings = ((ExportJob) (Object) this).getSettings();
        VoiceCapture.start(settings);
        if (settings.output() != null) Stems.start(settings.output());
    }

    @WrapOperation(method = DO_EXPORT,
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/SOFTLoopback;alcRenderSamplesSOFT(JLjava/nio/FloatBuffer;I)V"),
        remap = false, require = 1)
    private void flashbacksplitaudio$countSamples(long device, FloatBuffer buffer, int samples, Operation<Void> original) {
        original.call(device, buffer, samples);
        VoiceCapture.advance(samples);
        Stems.render(device, buffer, samples);
    }

    @Inject(method = DO_EXPORT, at = @At("RETURN"), remap = false, require = 1)
    private void flashbacksplitaudio$finish(CallbackInfo ci) {
        VoiceCapture.finish();
        Stems.finish();
    }

    @Inject(method = "run()V", at = @At("RETURN"), remap = false, require = 0)
    private void flashbacksplitaudio$cleanup(CallbackInfo ci) {
        VoiceCapture.cancel();
    }
}
