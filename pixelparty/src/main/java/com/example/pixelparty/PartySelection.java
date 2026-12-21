package com.example.pixelparty.hud;

import com.cobblemon.mod.common.client.CobblemonClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class PartySelection {

    private static int selectedIndex = 0;
    private static int cooldownTicks = 0;
    private static boolean upWasDown = false;
    private static boolean downWasDown = false;
    private static boolean registered = false;

    private PartySelection() {}

    public static void init() {
        if (registered) return;
        registered = true;

        ClientTickEvents.END_CLIENT_TICK.register(PartySelection::onClientTick);
    }

    public static int getSelectedIndex(int partySize) {
        if (partySize <= 0) {
            selectedIndex = 0;
            return -1;
        }
        if (selectedIndex < 0) selectedIndex = 0;
        if (selectedIndex >= partySize) selectedIndex = partySize - 1;
        return selectedIndex;
    }

    private static void onClientTick(MinecraftClient mc) {
        if (cooldownTicks > 0) cooldownTicks--;

        if (mc.player == null || mc.currentScreen != null) {
            upWasDown = false;
            downWasDown = false;
            return;
        }

        if (CobblemonClient.INSTANCE.getBattle() != null) return;

        int partySize = 0;
        try {
            partySize = CobblemonClient.INSTANCE.getStorage().getParty().getSlots().size();
        } catch (Throwable ignored) {}

        if (partySize <= 0) {
            selectedIndex = 0;
            return;
        }

        long window = mc.getWindow().getHandle();
        boolean upDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS;
        boolean downDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_DOWN) == GLFW.GLFW_PRESS;

        if (upDown && (!upWasDown || cooldownTicks == 0)) {
            selectedIndex = (selectedIndex - 1 + partySize) % partySize;
            cooldownTicks = 3;
            syncToCobblemon(selectedIndex);
        } else if (downDown && (!downWasDown || cooldownTicks == 0)) {
            selectedIndex = (selectedIndex + 1) % partySize;
            cooldownTicks = 3;
            syncToCobblemon(selectedIndex);
        }

        upWasDown = upDown;
        downWasDown = downDown;
    }

    private static void syncToCobblemon(int index) {
        try {
            Class<?> overlayClass = Class.forName("com.cobblemon.mod.common.client.gui.PartyOverlay");
            Object instance = overlayClass.getField("INSTANCE").get(null);
            for (String methodName : new String[]{"setSelectedIndex", "selectSlot"}) {
                try {
                    var m = overlayClass.getMethod(methodName, int.class);
                    m.invoke(instance, index);
                    return;
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Throwable ignored) {}
    }
}
