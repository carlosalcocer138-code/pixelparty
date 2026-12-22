package com.example.pixelparty.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class PartySelection {

    private static final String CATEGORY = "category.pixelparty";

    private static KeyBinding moveUpKey;
    private static KeyBinding moveDownKey;
    private static int selectedIndex = 0;

    private PartySelection() {}

    public static void init() {
        moveUpKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pixelparty.up",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UP,
                CATEGORY
        ));

        moveDownKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pixelparty.down",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_DOWN,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(PartySelection::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) {
            return;
        }

        while (moveUpKey.wasPressed()) {
            selectedIndex--;
        }
        while (moveDownKey.wasPressed()) {
            selectedIndex++;
        }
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
