package com.example.pixelparty.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class PartySelection {

    private static int selectedIndex = 0;
    private static boolean upWasDown = false;
    private static boolean downWasDown = false;

    private PartySelection() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(PartySelection::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) {
            upWasDown = false;
            downWasDown = false;
            return;
        }

        long window = client.getWindow().getHandle();
        boolean upDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS;
        boolean downDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_DOWN) == GLFW.GLFW_PRESS;

        if (upDown && !upWasDown) {
            selectedIndex--;
        }
        if (downDown && !downWasDown) {
            selectedIndex++;
        }

        upWasDown = upDown;
        downWasDown = downDown;
    }

    public static int getSelectedIndex(int partySize) {
        if (partySize <= 0) {
            selectedIndex = 0;
            return 0;
        }
        if (selectedIndex < 0) {
            selectedIndex = partySize - 1;
        } else if (selectedIndex >= partySize) {
            selectedIndex = 0;
        }
        return selectedIndex;
    }
}
