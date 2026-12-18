package de.rehleiin.flashbacksplitaudio.mixin;

import com.moulberry.flashback.packet.FlashbackVoiceChatSound;
import de.rehleiin.flashbacksplitaudio.VoiceCapture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.moulberry.flashback.compat.simple_voice_chat.SimpleVoiceChatPlayback", remap = false)
public abstract class VoicePlaybackMixin {
    @Inject(method = "play(Lcom/moulberry/flashback/packet/FlashbackVoiceChatSound;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void flashbacksplitaudio$capture(FlashbackVoiceChatSound sound, CallbackInfo ci) {
        if (VoiceCapture.voice(sound)) ci.cancel();
    }
}
