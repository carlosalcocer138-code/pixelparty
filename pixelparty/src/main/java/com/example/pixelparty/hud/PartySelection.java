package com.example.pixelparty.hud;

import com.cobblemon.mod.common.client.CobblemonClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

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

        boolean changed = false;
        while (moveUpKey.wasPressed()) {
            selectedIndex--;
            changed = true;
        }
        while (moveDownKey.wasPressed()) {
            selectedIndex++;
            changed = true;
        }

        if (changed) {
            int partySize = CobblemonClient.INSTANCE.getStorage().getParty().getSlots().size();
            int clamped = getSelectedIndex(partySize);
            syncWithCobblemon(clamped);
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

    private static void syncWithCobblemon(int slot) {
        try {
            Object storage = CobblemonClient.INSTANCE.getStorage();
            // 1. Intenta métodos en ClientStorage (Cobblemon suele tener setSelectedSlot)
            for (String name : new String[]{"setSelectedSlot", "setSelectedIndex", "setCurrentSlot"}) {
                try {
                    Method m = storage.getClass().getMethod(name, int.class);
                    m.invoke(storage, slot);
                    return;
                } catch (NoSuchMethodException ignored) {}
            }

            // 2. Intenta campos en ClientStorage
            for (String fieldName : new String[]{"selectedSlot", "selectedIndex", "currentSlot"}) {
                try {
                    Field f = storage.getClass().getDeclaredField(fieldName);
                    f.setAccessible(true);
                    f.setInt(storage, slot);
                    return;
                } catch (NoSuchFieldException ignored) {}
            }

            // 3. Fallback: intenta en PartyOverlay
            Class<?> overlayClass = Class.forName("com.cobblemon.mod.common.client.gui.PartyOverlay");
            Object instance = null;
            try {
                instance = overlayClass.getField("INSTANCE").get(null);
            } catch (NoSuchFieldException ignored) {}

            for (String name : new String[]{"setSelectedSlot", "setSelectedIndex", "setCurrentSlot"}) {
                try {
                    Method m = overlayClass.getMethod(name, int.class);
                    m.invoke(instance, slot);
                    return;
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Throwable ignored) {}
    }
}
