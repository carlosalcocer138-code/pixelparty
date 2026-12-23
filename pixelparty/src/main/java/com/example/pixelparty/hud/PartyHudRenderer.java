package com.example.pixelparty.hud;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.storage.ClientParty;
import com.cobblemon.mod.common.pokemon.Gender;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public final class PartyHudRenderer {

    private static final int MARGIN_X = 8;
    private static final int SLOT_GAP = 4;
    private static final int CARD_W = 132;
    private static final int CARD_H = 30;
    private static final int ICON_BOX = 26;
    private static final int SPRITE_SIZE = 28;

    // Paleta oscura minimalista estilo consola moderna
    private static final int BG_IDLE = 0xB810141A;
    private static final int BG_ACTIVE = 0xDC16202A;
    private static final int ICON_BG_IDLE = 0xCC181E27;
    private static final int ICON_BG_ACTIVE = 0xEE1C2B38;
    private static final int BORDER_IDLE = 0x55FFFFFF;
    private static final int ACCENT = 0xFF38BDF8;
    private static final int EMPTY_BG = 0x5510141A;
    private static final int EMPTY_BORDER = 0x33FFFFFF;
    private static final int TEXT_MAIN = 0xFFF8FAFC;
    private static final int TEXT_SUB = 0xFFB0BAC5;

    private PartyHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (CobblemonClient.INSTANCE.getBattle() != null) return;

        ClientParty party = CobblemonClient.INSTANCE.getStorage().getParty();
        List<Pokemon> slots = party.getSlots();
        int selectedIndex = resolveSelectedSlot(slots.size());

        int totalH = 6 * CARD_H + 5 * SLOT_GAP;
        int startY = (mc.getWindow().getScaledHeight() - totalH) / 2;

        RenderSystem.enableBlend();
        for (int i = 0; i < 6; i++) {
            Pokemon p = i < slots.size() ? slots.get(i) : null;
            boolean selected = (p != null && i == selectedIndex);
            int x = MARGIN_X + (selected ? 5 : 0);
            int y = startY + i * (CARD_H + SLOT_GAP);
            drawSlot(ctx, mc.textRenderer, p, x, y, selected);
        }
    }

    private static int resolveSelectedSlot(int partySize) {
        if (partySize <= 0) return -1;
        try {
            Class<?> overlayClass = Class.forName("com.cobblemon.mod.common.client.gui.PartyOverlay");
            Object instance = null;
            try {
                Field instField = overlayClass.getField("INSTANCE");
                instance = instField.get(null);
            } catch (NoSuchFieldException ignored) {}

            for (String name : new String[]{"getSelectedIndex", "getSelectedSlot", "getCurrentSlot"}) {
                try {
                    Method m = overlayClass.getMethod(name);
                    Object res = m.invoke(instance);
                    if (res instanceof Integer idx && idx >= 0 && idx < partySize) {
                        return idx;
                    }
                } catch (NoSuchMethodException ignored) {}
            }

            for (String fieldName : new String[]{"selectedIndex", "selectedSlot", "currentSlot"}) {
                try {
                    Field f = overlayClass.getDeclaredField(fieldName);
                    f.setAccessible(true);
                    Object res = f.get(instance);
                    if (res instanceof Integer idx && idx >= 0 && idx < partySize) {
                        return idx;
                    }
                } catch (NoSuchFieldException ignored) {}
            }
        } catch (Throwable ignored) {}
        return PartySelection.getSelectedIndex(partySize);
    }

    private static void drawSlot(DrawContext ctx, TextRenderer font, Pokemon p, int x, int y, boolean selected) {
        if (p == null) {
            // Slot vacío compacto y discreto
            int ex = x;
            int ey = y + (CARD_H - 18) / 2;
            ctx.fill(ex, ey, ex + 18, ey + 18, EMPTY_BG);
            drawRectBorder(ctx, ex, ey, ex + 18, ey + 18, EMPTY_BORDER);
            ctx.fill(ex + 6, ey + 8, ex + 12, ey + 10, 0x33FFFFFF);
            return;
        }

        int right = x + CARD_W;
        int bottom = y + CARD_H;

        // Sombra suave
        ctx.fill(x + 1, y + 1, right + 1, bottom + 1, 0x44000000);
        // Fondo principal
        ctx.fill(x, y, right, bottom, selected ? BG_ACTIVE : BG_IDLE);
        // Borde fino
        drawRectBorder(ctx, x, y, right, bottom, selected ? ACCENT : BORDER_IDLE);

        // Barra vertical de selección en el borde izquierdo
        if (selected) {
            ctx.fill(x, y, x + 3, bottom, ACCENT);
        }

        // Contenedor del icono
        int iconX = x + 4;
        int iconY = y + (CARD_H - ICON_BOX) / 2;
        ctx.fill(iconX, iconY, iconX + ICON_BOX, iconY + ICON_BOX, selected ? ICON_BG_ACTIVE : ICON_BG_IDLE);
        drawSprite(ctx, font, p, iconX + ICON_BOX / 2, iconY + ICON_BOX / 2);

        // Zona de texto (bien separada del icono, sin nada encimado)
        int tx = iconX + ICON_BOX + 6;

        String name = p.getSpecies().getTranslatedName().getString();
        int nameX = tx;
        if (p.getShiny()) {
            ctx.drawText(font, "★", nameX, y + 4, 0xFFFACC15, true);
            nameX += font.getWidth("★") + 2;
        }
        ctx.drawText(font, name, nameX, y + 4, TEXT_MAIN, true);

        Gender g = p.getGender();
        int genderX = nameX + font.getWidth(name) + 3;
        if (g == Gender.MALE) {
            ctx.drawText(font, "♂", genderX, y + 4, 0xFF60A5FA, true);
        } else if (g == Gender.FEMALE) {
            ctx.drawText(font, "♀", genderX, y + 4, 0xFFF472B6, true);
        }

        // Nivel a la derecha arriba (pequeño)
        int hp = p.getCurrentHealth();
        int max = Math.max(1, p.getMaxHealth());
        String lvl = "Nv." + p.getLevel();
        ctx.getMatrices().push();
        ctx.getMatrices().scale(0.75f, 0.75f, 1f);
        int lvlW = font.getWidth(lvl);
        ctx.drawText(font, lvl, (int) ((right - 6) / 0.75f) - lvlW, (int) ((y + 5) / 0.75f), TEXT_SUB, true);
        ctx.drawText(font, hp + "/" + max + " HP", (int) (tx / 0.75f), (int) ((y + 15) / 0.75f), TEXT_SUB, true);
        ctx.getMatrices().pop();

        // Barra de HP limpia y continua
        int barX = tx;
        int barY = y + CARD_H - 6;
        int barW = right - tx - 6;
        float ratio = Math.max(0f, Math.min(1f, (float) hp / max));
        int hpColor = ratio > 0.5f ? 0xFF34D399 : ratio > 0.2f ? 0xFFFACC15 : 0xFFEF4444;

        ctx.fill(barX, barY, barX + barW, barY + 3, 0xFF1E293B);
        ctx.fill(barX, barY, barX + (int) (barW * ratio), barY + 3, hpColor);
    }

    private static void drawRectBorder(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, y2 - 1, x2, y2, color);
        ctx.fill(x1, y1, x1 + 1, y2, color);
        ctx.fill(x2 - 1, y1, x2, y2, color);
    }

    private static void drawSprite(DrawContext ctx, TextRenderer font, Pokemon p, int cx, int cy) {
        SpriteCache.Sprite s = SpriteCache.resolve(p);
        if (s == null || s.id() == null) {
            ctx.drawCenteredTextWithShadow(font, "?", cx, cy - 4, TEXT_MAIN);
            return;
        }
        int x = cx - SPRITE_SIZE / 2;
        int y = cy - SPRITE_SIZE / 2;
        ctx.drawTexture(
                s.id(),
                x, y,
                SPRITE_SIZE, SPRITE_SIZE,
                0f, 0f,
                s.width(), s.height(),
                s.width(), s.height()
        );
    }
}
