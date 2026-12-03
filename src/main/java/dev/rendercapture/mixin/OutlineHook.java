package dev.rendercapture.mixin;

import dev.rendercapture.Capture;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class OutlineHook {
    @Inject(method="submitBlockOutline", at=@At("HEAD"), cancellable=true)
    private void omitOverlay(CallbackInfo ci) {
        if (Capture.armed()) ci.cancel();
    }
}
