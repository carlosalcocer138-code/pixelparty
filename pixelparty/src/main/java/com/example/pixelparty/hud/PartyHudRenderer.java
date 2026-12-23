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

    private static final int MARGIN_X = 6;
    private static final int SLOT_H = 36;
    private static final int RADIUS = 14;
    private static final int PANEL_W = 116;
    private static final int PANEL_H = 28;
    private static final int SPRITE_SIZE = 40;

    // Paleta consola portátil
    private static final int CONSOLE_BG = 0xD811151C;
    private static final int CONSOLE_ACTIVE_BG = 0xF017222B;
    private static final int BEZEL_IDLE = 0xFF2D3542;
    private static final int BEZEL_ACTIVE = 0xFF38BDF8;
    private static final int ACCENT_CYAN = 0xFF38BDF8;
    private static final int ACCENT_MINT = 0xFF34D399;
    private static final int TEXT_MAIN = 0xFFF8FAFC;
    private static final int TEXT_SUB = 0xFF94A3B8;
    private static final int BALL_SHELL = 0xFF1E242D;
    private static final int BALL_EMPTY = 0xFF151920;

    private PartyHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (CobblemonClient.INSTANCE.getBattle() != null) return;

        ClientParty party = CobblemonClient.INSTANCE.getStorage().getParty();
        List<Pokemon> slots = party.getSlots();
        int selectedIndex = resolveSelectedSlot(slots.size());

        int total = 6 * SLOT_H;
        int startY = (mc.getWindow().getScaledHeight() - total) / 2;

        RenderSystem.enableBlend();
        for (int i = 0; i < 6; i++) {
            Pokemon p = i < slots.size() ? slots.get(i) : null;
            boolean selected = (p != null && i == selectedIndex);
            int cx = MARGIN_X + RADIUS + (selected ? 7 : 0);
            int cy = startY + i * SLOT_H + SLOT_H / 2;
            drawSlot(ctx, mc.textRenderer, p, i, cx, cy, selected);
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

    private static void drawSlot(DrawContext ctx, TextRenderer font, Pokemon p, int index, int cx, int cy, boolean selected) {
        if (p == null) {
            drawBall(ctx, cx, cy, RADIUS - 3, true, false);
            return;
        }

        int px = cx + RADIUS - 1;
        int py = cy - PANEL_H / 2;
        int panelRight = px + PANEL_W;
        int panelBottom = py + PANEL_H;

        // Sombra dura de consola + cuerpo
        ctx.fill(px + 2, py + 2, panelRight + 2, panelBottom + 2, 0x88000000);
        ctx.fill(px, py, panelRight, panelBottom, selected ? CONSOLE_ACTIVE_BG : CONSOLE_BG);

        // Barra lateral de selección (estilo Switch / OLED)
        int barColor = selected ? ACCENT_CYAN : 0xFF334155;
        ctx.fill(px, py, px + 4, panelBottom, barColor);
        drawRectBorder(ctx, px, py, panelRight, panelBottom, selected ? BEZEL_ACTIVE : BEZEL_IDLE);

        if (selected) {
            ctx.drawText(font, "▶", cx - RADIUS - 8, cy - 4, ACCENT_CYAN, true);
        }

        // Cápsula circular
        drawBall(ctx, cx, cy, RADIUS, false, selected);
        drawSprite(ctx, font, p, cx, cy);

        int tx = cx + RADIUS + 8;

        // Índice de slot tipo consola (01, 02...) + nombre
        String slotTag = String.format("%02d", index + 1);
        ctx.getMatrices().push();
        ctx.getMatrices().scale(0.7f, 0.7f, 1f);
        ctx.drawText(font, slotTag, (int) ((px + 6) / 0.7f), (int) ((py + 3) / 0.7f), selected ? ACCENT_CYAN : TEXT_SUB, true);
        ctx.getMatrices().pop();

        String name = p.getSpecies().getTranslatedName().getString();
        int nameX = tx;
        if (p.getShiny()) {
            ctx.drawText(font, "★", nameX, py + 3, 0xFFFACC15, true);
            nameX += font.getWidth("★") + 2;
        }
        ctx.drawText(font, name, nameX, py + 3, TEXT_MAIN, true);

        Gender g = p.getGender();
        int genderX = nameX + font.getWidth(name) + 4;
        if (g == Gender.MALE) {
            ctx.drawText(font, "♂", genderX, py + 3, 0xFF60A5FA, true);
        } else if (g == Gender.FEMALE) {
            ctx.drawText(font, "♀", genderX, py + 3, 0xFFF472B6, true);
        }

        // Nivel y HP
        int hp = p.getCurrentHealth();
        int max = Math.max(1, p.getMaxHealth());
        ctx.getMatrices().push();
        ctx.getMatrices().scale(0.75f, 0.75f, 1f);
        String info = "Nv." + p.getLevel() + "  " + hp + "/" + max;
        ctx.drawText(font, info, (int) (tx / 0.75f), (int) ((py + 14) / 0.75f), TEXT_SUB, true);
        ctx.getMatrices().pop();

        // Barra de HP segmentada (10 segmentos)
        int segs = 10;
        int gap = 1;
        int barX = tx;
        int barY = py + 23;
        int totalW = panelRight - tx - 6;
        int segW = Math.max(2, (totalW - gap * (segs - 1)) / segs);
        float ratio = Math.max(0f, Math.min(1f, (float) hp / max));
        int lit = Math.round(ratio * segs);
        int activeSegColor = ratio > 0.5f ? ACCENT_MINT : ratio > 0.2f ? 0xFFFACC15 : 0xFFEF4444;

        for (int s = 0; s < segs; s++) {
            int sx = barX + s * (segW + gap);
            int color = s < lit ? activeSegColor : 0xFF1E293B;
            ctx.fill(sx, barY, sx + segW, barY + 3, color);
        }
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

    private static void drawBall(DrawContext ctx, int cx, int cy, int r, boolean empty, boolean selected) {
        int top = empty ? BALL_EMPTY : (selected ? ACCENT_CYAN : 0xFFDC2626);
        int bottom = empty ? 0xFF101318 : 0xFFE2E8F0;
        int ring = selected ? ACCENT_CYAN : BALL_SHELL;

        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - outer, cy + dy, cx + outer + 1, cy + dy + 1, ring);

            int ri = r - 2;
            if (Math.abs(dy) <= ri) {
                int inner = (int) Math.sqrt(ri * ri - dy * dy);
                int c = Math.abs(dy) <= 1 ? BALL_SHELL : (dy < 0 ? top : bottom);
                ctx.fill(cx - inner, cy + dy, cx + inner + 1, cy + dy + 1, c);
            }
        }
        ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, ring);
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, empty ? BALL_EMPTY : TEXT_MAIN);
    }
}
