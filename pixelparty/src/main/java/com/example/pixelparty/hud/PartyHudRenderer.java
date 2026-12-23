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

    private static final int BACKING_W = 24;
    private static final int SLOT_H = 38;
    private static final int BALL_R = 16;
    private static final int PANEL_H = 30;
    private static final int PANEL_W = 132;
    private static final int CHAMFER = 7;
    private static final int SPRITE_SIZE = 32;

    // Paleta estilo Pixelmon
    private static final int BACKING_BLACK = 0xD8141619;
    private static final int PANEL_FILL = 0xB86A6E73;
    private static final int PANEL_FILL_ACTIVE = 0xD87D8288;
    private static final int PANEL_BORDER = 0xE622252A;
    private static final int PANEL_BORDER_ACTIVE = 0xFFFACC15;
    private static final int TEXT_MAIN = 0xFFFFFFFF;
    private static final int TEXT_SUB = 0xFFE5E7EB;
    private static final int MALE_COLOR = 0xFF38BDF8;
    private static final int FEMALE_COLOR = 0xFFF472B6;
    private static final int EMPTY_RING = 0x661C1F24;
    private static final int EMPTY_FILL = 0x552A2E35;

    private PartyHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (CobblemonClient.INSTANCE.getBattle() != null) return;

        ClientParty party = CobblemonClient.INSTANCE.getStorage().getParty();
        List<Pokemon> slots = party.getSlots();
        int selectedIndex = resolveSelectedSlot(slots.size());

        int totalH = 6 * SLOT_H;
        int startY = (mc.getWindow().getScaledHeight() - totalH) / 2;

        RenderSystem.enableBlend();

        // Columna negra vertical de fondo (como en el diseño de referencia)
        ctx.fill(0, startY - 6, BACKING_W, startY + totalH + 6, BACKING_BLACK);

        for (int i = 0; i < 6; i++) {
            Pokemon p = i < slots.size() ? slots.get(i) : null;
            boolean selected = (p != null && i == selectedIndex);
            int cx = 18 + (selected ? 3 : 0);
            int cy = startY + i * SLOT_H + SLOT_H / 2;
            drawSlot(ctx, mc.textRenderer, p, cx, cy, selected);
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

    private static void drawSlot(DrawContext ctx, TextRenderer font, Pokemon p, int cx, int cy, boolean selected) {
        if (p == null) {
            drawEmptyBall(ctx, cx, cy, BALL_R - 2);
            return;
        }

        int panelLeft = cx + 4;
        int panelTop = cy - PANEL_H / 2;
        int panelRight = panelLeft + PANEL_W;
        int panelBottom = panelTop + PANEL_H;

        int fill = selected ? PANEL_FILL_ACTIVE : PANEL_FILL;
        int border = selected ? PANEL_BORDER_ACTIVE : PANEL_BORDER;

        // Placa gris con esquina derecha superior recortada en diagonal (chaflán)
        drawChamferedPanel(ctx, panelLeft, panelTop, panelRight, panelBottom, CHAMFER, fill, border);

        // Pokébola circular a la izquierda (roja arriba, blanca abajo)
        drawPokeball(ctx, cx, cy, BALL_R, selected);

        // Sprite del Pokémon encima de la Pokébola
        drawSprite(ctx, font, p, cx, cy);

        // Texto: Nombre + Género
        int tx = cx + BALL_R + 6;
        String name = p.getSpecies().getTranslatedName().getString();
        int nameX = tx;
        if (p.getShiny()) {
            ctx.drawText(font, "★", nameX, panelTop + 5, 0xFFFACC15, true);
            nameX += font.getWidth("★") + 2;
        }
        ctx.drawText(font, name, nameX, panelTop + 5, TEXT_MAIN, true);

        Gender g = p.getGender();
        int genderX = nameX + font.getWidth(name) + 4;
        if (g == Gender.MALE) {
            ctx.drawText(font, "♂", genderX, panelTop + 5, MALE_COLOR, true);
        } else if (g == Gender.FEMALE) {
            ctx.drawText(font, "♀", genderX, panelTop + 5, FEMALE_COLOR, true);
        }

        // Texto inferior: Lvl: X HP: Y/Z
        int hp = p.getCurrentHealth();
        int max = Math.max(1, p.getMaxHealth());
        String info = "Lvl: " + p.getLevel() + " HP: " + hp + "/" + max;
        ctx.drawText(font, info, tx, panelTop + 17, TEXT_SUB, true);
    }

    private static void drawChamferedPanel(DrawContext ctx, int x1, int y1, int x2, int y2, int cut, int fill, int border) {
        int h = y2 - y1;
        for (int dy = 0; dy < h; dy++) {
            int rowY = y1 + dy;
            int rightX = dy < cut ? (x2 - (cut - dy)) : x2;

            // Relleno de la fila
            ctx.fill(x1, rowY, rightX, rowY + 1, fill);

            // Borde superior e inferior (grosor 2px como en la referencia)
            if (dy < 2 || dy >= h - 2) {
                ctx.fill(x1, rowY, rightX, rowY + 1, border);
            } else {
                // Borde derecho diagonal/vertical (2px)
                ctx.fill(rightX - 2, rowY, rightX, rowY + 1, border);
            }
        }
    }

    private static void drawPokeball(DrawContext ctx, int cx, int cy, int r, boolean selected) {
        int ring = selected ? PANEL_BORDER_ACTIVE : 0xFF1F2227;
        int top = 0xFFD93829;
        int bottom = 0xFFF3F4F6;
        int band = 0xFF1F2227;

        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - outer, cy + dy, cx + outer + 1, cy + dy + 1, ring);

            int ri = r - 2;
            if (Math.abs(dy) <= ri) {
                int inner = (int) Math.sqrt(ri * ri - dy * dy);
                int c;
                if (Math.abs(dy) <= 1) {
                    c = band;
                } else {
                    c = dy < 0 ? top : bottom;
                }
                ctx.fill(cx - inner, cy + dy, cx + inner + 1, cy + dy + 1, c);
            }
        }

        // Botón central de la Pokébola
        ctx.fill(cx - 3, cy - 3, cx + 4, cy + 4, band);
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, bottom);
    }

    private static void drawEmptyBall(DrawContext ctx, int cx, int cy, int r) {
        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - outer, cy + dy, cx + outer + 1, cy + dy + 1, EMPTY_RING);

            int ri = r - 2;
            if (Math.abs(dy) <= ri) {
                int inner = (int) Math.sqrt(ri * ri - dy * dy);
                int c = Math.abs(dy) <= 1 ? EMPTY_RING : EMPTY_FILL;
                ctx.fill(cx - inner, cy + dy, cx + inner + 1, cy + dy + 1, c);
            }
        }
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
