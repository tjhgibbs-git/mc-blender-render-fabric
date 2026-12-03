package dev.rendercapture.mixin;

import dev.rendercapture.Capture;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrawableGizmoPrimitives.class)
abstract class GizmoHook {
    @Inject(method="submit", at=@At("HEAD"), cancellable=true)
    private void omitOverlay(CallbackInfo ci) {
        if (Capture.armed()) ci.cancel();
    }
}
