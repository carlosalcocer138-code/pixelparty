package com.example.pixelparty.hud;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.storage.ClientParty;
import com.cobblemon.mod.common.pokemon.Gender;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.List;

public final class PartyHudRenderer {

    private static final int MARGIN_X = 4;
    private static final int SLOT_H = 34;
    private static final int RADIUS = 15;
    private static final int PANEL_W = 106;
    private static final int PANEL_H = 26;
    private static final int SPRITE_SIZE = 40;

    private static final int RED = 0xFFD8352A;
    private static final int WHITE = 0xFFF2F2F2;
    private static final int DARK = 0xFF1E1E1E;
    private static final int GREY = 0xFF6B6B6B;
    private static final int PANEL_BG = 0xA0000000;

    private PartyHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (CobblemonClient.INSTANCE.getBattle() != null) return;

        ClientParty party = CobblemonClient.INSTANCE.getStorage().getMyParty();
        List<Pokemon> slots = party.getSlots();

        int total = 6 * SLOT_H;
        int startY = (mc.getWindow().getScaledHeight() - total) / 2;

        for (int i = 0; i < 6; i++) {
            Pokemon p = i < slots.size() ? slots.get(i) : null;
            int cx = MARGIN_X + RADIUS;
            int cy = startY + i * SLOT_H + SLOT_H / 2;
            drawSlot(ctx, mc.textRenderer, p, cx, cy);
        }
    }

    private static void drawSlot(DrawContext ctx, TextRenderer font, Pokemon p, int cx, int cy) {
        if (p == null) {
            drawBall(ctx, cx, cy, RADIUS, true);
            return;
        }

        int px = cx + RADIUS - 4;
        int py = cy - PANEL_H / 2;
        ctx.fill(px, py, px + PANEL_W + 4, py + PANEL_H, PANEL_BG);

        drawBall(ctx, cx, cy, RADIUS, false);
        drawSprite(ctx, font, p, cx, cy);
        int tx = cx + RADIUS + 2;

        String name = p.getSpecies().getTranslatedName().getString();
        int nameX = tx;
        if (p.getShiny()) {
            ctx.drawText(font, "★", nameX, py + 3, 0xFFFFD700, true);
            nameX += font.getWidth("★") + 1;
        }
        ctx.drawText(font, name, nameX, py + 3, 0xFFFFFFFF, true);

        Gender g = p.getGender();
        if (g == Gender.MALE) {
            ctx.drawText(font, "♂", nameX + font.getWidth(name) + 3, py + 3, 0xFF55AAFF, true);
        } else if (g == Gender.FEMALE) {
            ctx.drawText(font, "♀", nameX + font.getWidth(name) + 3, py + 3, 0xFFFF77CC, true);
        }

        int hp = p.getCurrentHealth();
        int max = Math.max(1, p.getMaxHealth());
        ctx.getMatrices().push();
        ctx.getMatrices().scale(0.75f, 0.75f, 1f);
        String info = "Lvl: " + p.getLevel() + "  HP: " + hp + "/" + max;
        ctx.drawText(font, info, (int) (tx / 0.75f), (int) ((py + 14) / 0.75f), 0xFFDDDDDD, true);
        ctx.getMatrices().pop();

        int barX = tx;
        int barY = py + 21;
        int barW = PANEL_W - RADIUS - 8;
        float ratio = Math.min(1f, (float) hp / max);
        int color = ratio > 0.5f ? 0xFF4CD04C : ratio > 0.2f ? 0xFFE8C32E : 0xFFD83A3A;
        ctx.fill(barX, barY, barX + barW, barY + 2, 0xFF303030);
        ctx.fill(barX, barY, barX + (int) (barW * ratio), barY + 2, color);
    }

    private static void drawSprite(DrawContext ctx, TextRenderer font, Pokemon p, int cx, int cy) {
        SpriteCache.Sprite s = SpriteCache.resolve(p);
        if (s == null) {
            ctx.drawCenteredTextWithShadow(font, "?", cx, cy - 4, 0xFFFFFFFF);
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

    private static void drawBall(DrawContext ctx, int cx, int cy, int r, boolean empty) {
        int top = empty ? GREY : RED;
        int bottom = empty ? 0xFF4A4A4A : WHITE;
        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - outer, cy + dy, cx + outer + 1, cy + dy + 1, DARK);

            int ri = r - 2;
            if (Math.abs(dy) <= ri) {
                int inner = (int) Math.sqrt(ri * ri - dy * dy);
                int c = Math.abs(dy) <= 1 ? DARK : (dy < 0 ? top : bottom);
                ctx.fill(cx - inner, cy + dy, cx + inner + 1, cy + dy + 1, c);
            }
        }
        ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, DARK);
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, empty ? GREY : WHITE);
    }
}
