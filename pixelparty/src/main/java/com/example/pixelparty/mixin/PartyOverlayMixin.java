package com.example.pixelparty.mixin;

import com.cobblemon.mod.common.client.gui.PartyOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.cobblemon.mod.common.client.gui.PartyOverlay", remap = false)
public abstract class PartyOverlayMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void pixelparty$onRender(CallbackInfo ci) {
        ci.cancel();
    }
}
