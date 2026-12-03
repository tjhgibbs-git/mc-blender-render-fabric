package dev.rendercapture.mixin;

import dev.rendercapture.Capture;

import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class FrameHook {
    @ModifyArg(method="renderLevel", at=@At(value="INVOKE", target="Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"), index=0)
    private Matrix4f rememberProjection(Matrix4f matrix) {
        Capture.projection(matrix);
        return matrix;
    }

    @Inject(method="render3dHud", at=@At("HEAD"), cancellable=true)
    private void omitHandsAndDebugCrosshair(CallbackInfo ci) {
        if (Capture.armed()) ci.cancel();
    }

    @Inject(method="render", at=@At(value="INVOKE", target="Lnet/minecraft/client/renderer/GameRenderer;applyPostEffects()V", shift=At.Shift.AFTER))
    private void photograph(CallbackInfo ci) {
        Capture.readFrame((GameRenderer)(Object)this);
    }
}
