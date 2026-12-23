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

    private static final int BACKING_W = 20;
    private static final int SLOT_H = 31;
    private static final int BALL_R = 12;
    private static final int PANEL_H = 24;
    private static final int PANEL_W = 112;
    private static final int CHAMFER = 6;
    private static final int SPRITE_SIZE = 20;

    private static final int BACKING_BLACK = 0xE0141619;
    private static final int PANEL_FILL = 0xB85C6066;
    private static final int PANEL_FILL_ACTIVE = 0xC86A7480;
    private static final int PANEL_BORDER = 0xE622252A;
    private static final int SELECTED_GLOW = 0x9938BDF8;
    private static final int SELECTED_CORE = 0xAA7DD3FC;
    private static final int TEXT_MAIN = 0xFFFFFFFF;
    private static final int TEXT_SUB = 0xFFE5E7EB;
    private static final int MALE_COLOR = 0xFF38BDF8;
    private static final int FEMALE_COLOR = 0xFFE879F9;
    private static final int EMPTY_BALL = 0xFF71767D;
    private static final int EMPTY_LINE = 0xFF3A3F46;

    private PartyHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (CobblemonClient.INSTANCE.getBattle() != null) return;

        hideCobblemonPartyOverlay();

        ClientParty party = CobblemonClient.INSTANCE.getStorage().getParty();
        List<Pokemon> slots = party.getSlots();
        int selectedIndex = resolveSelectedSlot(slots.size());

        int totalH = 6 * SLOT_H;
        int startY = (mc.getWindow().getScaledHeight() - totalH) / 2;

        RenderSystem.enableBlend();
        ctx.fill(0, startY - 4, BACKING_W, startY + totalH + 4, BACKING_BLACK);

        for (int i = 0; i < 6; i++) {
            Pokemon p = i < slots.size() ? slots.get(i) : null;
            boolean selected = (p != null && i == selectedIndex);
            int cx = 14;
            int cy = startY + i * SLOT_H + SLOT_H / 2;
            drawSlot(ctx, mc.textRenderer, p, cx, cy, selected);
        }
    }

    private static void hideCobblemonPartyOverlay() {
        try {
            Class<?> overlayClass = Class.forName("com.cobblemon.mod.common.client.gui.PartyOverlay");
            Object instance = null;
            try {
                Field instField = overlayClass.getField("INSTANCE");
                instance = instField.get(null);
            } catch (NoSuchFieldException ignored) {}

            for (String fieldName : new String[]{"passed", "hidden", "isHidden"}) {
                try {
                    Field f = overlayClass.getDeclaredField(fieldName);
                    f.setAccessible(true);
                    if (f.getType() == boolean.class) {
                        f.setBoolean(instance, true);
                    }
                } catch (NoSuchFieldException ignored) {}
            }

            Object client = CobblemonClient.INSTANCE;
            Method getOverlay = client.getClass().getMethod("getPartyOverlay");
            Object overlay = getOverlay.invoke(client);
            if (overlay != null) {
                for (String fieldName : new String[]{"passed", "hidden", "isHidden"}) {
                    try {
                        Field f = overlay.getClass().getDeclaredField(fieldName);
                        f.setAccessible(true);
                        if (f.getType() == boolean.class) {
                            f.setBoolean(overlay, true);
                        }
                    } catch (NoSuchFieldException ignored) {}
                }
            }
        } catch (Throwable ignored) {}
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
            drawEmptyPokeball(ctx, cx, cy, BALL_R - 2);
            return;
        }

        int panelLeft = cx + 2;
        int panelTop = cy - PANEL_H / 2;
        int panelRight = panelLeft + PANEL_W;
        int panelBottom = panelTop + PANEL_H;

        drawChamferedPanel(ctx, panelLeft, panelTop, panelRight, panelBottom, CHAMFER,
                selected ? PANEL_FILL_ACTIVE : PANEL_FILL, PANEL_BORDER);
        drawPokeball(ctx, cx, cy, BALL_R, selected);
        drawSprite(ctx, font, p, cx, cy);

        int tx = cx + BALL_R + 5;
        String name = p.getSpecies().getTranslatedName().getString();
        int nameX = tx;
        if (p.getShiny()) {
            ctx.drawText(font, "★", nameX, panelTop + 3, 0xFFFACC15, true);
            nameX += font.getWidth("★") + 1;
        }
        ctx.drawText(font, name, nameX, panelTop + 3, TEXT_MAIN, true);

        Gender g = p.getGender();
        int genderX = nameX + font.getWidth(name) + 3;
        if (g == Gender.MALE) {
            ctx.drawText(font, "♂", genderX, panelTop + 3, MALE_COLOR, true);
        } else if (g == Gender.FEMALE) {
            ctx.drawText(font, "♀", genderX, panelTop + 3, FEMALE_COLOR, true);
        }

        int hp = p.getCurrentHealth();
        int max = Math.max(1, p.getMaxHealth());
        String info = hp <= 0
                ? "Lvl: " + p.getLevel() + " (Debilitado)"
                : "Lvl: " + p.getLevel() + " PS: " + hp + "/" + max;

        ctx.getMatrices().push();
        ctx.getMatrices().scale(0.85f, 0.85f, 1f);
        ctx.drawText(font, info, (int) (tx / 0.85f), (int) ((panelTop + 14) / 0.85f),
                hp <= 0 ? 0xFFFCA5A5 : TEXT_SUB, true);
        ctx.getMatrices().pop();
    }

    private static void drawChamferedPanel(DrawContext ctx, int x1, int y1, int x2, int y2, int cut, int fill, int border) {
        int h = y2 - y1;
        for (int dy = 0; dy < h; dy++) {
            int rowY = y1 + dy;
            int rightX = dy < cut ? (x2 - (cut - dy)) : x2;

            ctx.fill(x1, rowY, rightX, rowY + 1, fill);

            if (dy < 2 || dy >= h - 2) {
                ctx.fill(x1, rowY, rightX, rowY + 1, border);
            } else {
                ctx.fill(rightX - 2, rowY, rightX, rowY + 1, border);
            }
        }
    }

    private static void drawPokeball(DrawContext ctx, int cx, int cy, int r, boolean selected) {
        int ring = 0xFF1F2227;
        int top = 0xFFD93829;
        int bottom = 0xFFF3F4F6;

        if (selected) {
            int gr = r + 3;
            for (int dy = -gr; dy <= gr; dy++) {
                int span = (int) Math.sqrt(gr * gr - dy * dy);
                ctx.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, SELECTED_GLOW);
            }
        }

        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - outer, cy + dy, cx + outer + 1, cy + dy + 1, ring);

            int ri = r - 2;
            if (Math.abs(dy) <= ri) {
                int inner = (int) Math.sqrt(ri * ri - dy * dy);
                int c;
                if (Math.abs(dy) <= 1) {
                    c = ring;
                } else if (selected && dy < 0) {
                    c = SELECTED_CORE;
                } else {
                    c = dy < 0 ? top : bottom;
                }
                ctx.fill(cx - inner, cy + dy, cx + inner + 1, cy + dy + 1, c);
            }
        }

        ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, ring);
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, bottom);
    }

    private static void drawEmptyPokeball(DrawContext ctx, int cx, int cy, int r) {
        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - outer, cy + dy, cx + outer + 1, cy + dy + 1, EMPTY_BALL);

            int ri = r - 2;
            if (Math.abs(dy) <= ri) {
                int inner = (int) Math.sqrt(ri * ri - dy * dy);
                int c = Math.abs(dy) <= 1 ? EMPTY_LINE : 0xFF525860;
                ctx.fill(cx - inner, cy + dy, cx + inner + 1, cy + dy + 1, c);
            }
        }
        ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, EMPTY_LINE);
    }

    private static void drawSprite(DrawContext ctx, TextRenderer font, Pokemon p, int cx, int cy) {
        SpriteCache.Sprite s = SpriteCache.resolve(p);
        if (s == null || s.id() == null) {
            ctx.drawCenteredTextWithShadow(font, "?", cx, cy - 4, TEXT_MAIN);
            return;
        }
        int x = Math.round(cx - SPRITE_SIZE / 2f);
        int y = Math.round(cy - SPRITE_SIZE / 2f) - 1;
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
