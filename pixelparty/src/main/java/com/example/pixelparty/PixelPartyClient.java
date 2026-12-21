package com.example.pixelparty;

import com.example.pixelparty.hud.PartyHudRenderer;
import com.example.pixelparty.hud.PartySelection;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class PixelPartyClient implements ClientModInitializer {
    public static final String MOD_ID = "pixelparty";

    @Override
    public void onInitializeClient() {
        PartySelection.init();
        HudRenderCallback.EVENT.register(PartyHudRenderer::render);
    }
}
