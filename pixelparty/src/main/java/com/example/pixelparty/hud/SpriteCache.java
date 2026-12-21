package com.example.pixelparty.hud;

import com.cobblemon.mod.common.pokemon.Pokemon;
import com.example.pixelparty.PixelPartyClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class SpriteCache {
    public record Sprite(Identifier id, int width, int height) {
        public boolean isValid() {
            return id != null && width > 0 && height > 0;
        }
    }

    private static final Map<Identifier, Sprite> CACHE = new HashMap<>();
    private static final Sprite NONE = new Sprite(null, 0, 0);

    private SpriteCache() {}

    public static Sprite resolve(Pokemon pokemon) {
        String name = pokemon.getSpecies().getResourceIdentifier().getPath().toLowerCase(Locale.ROOT);
        int dex = pokemon.getSpecies().getNationalPokedexNumber();
        boolean shiny = pokemon.getShiny();

        String[] candidates = shiny
                ? new String[]{"shiny/" + name, "shiny/" + dex, name, String.valueOf(dex)}
                : new String[]{name, String.valueOf(dex)};

        for (String c : candidates) {
            Sprite s = load(c);
            if (s != null && s.isValid()) return s;
        }

        Sprite missing = load("missing");
        return (missing != null && missing.isValid()) ? missing : NONE;
    }

    private static Sprite load(String path) {
        Identifier id = Identifier.of(PixelPartyClient.MOD_ID, "textures/sprites/" + path + ".png");
        Sprite cached = CACHE.get(id);
        if (cached != null) return cached == NONE ? null : cached;

        Optional<Resource> res = MinecraftClient.getInstance().getResourceManager().getResource(id);
        if (res.isEmpty()) {
            CACHE.put(id, NONE);
            return null;
        }

        try (InputStream in = res.get().getInputStream(); NativeImage img = NativeImage.read(in)) {
            if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
                CACHE.put(id, NONE);
                return null;
            }
            Sprite s = new Sprite(id, img.getWidth(), img.getHeight());
            CACHE.put(id, s);
            return s;
        } catch (Exception e) {
            CACHE.put(id, NONE);
            return null;
        }
    }

    public static void clear() {
        CACHE.clear();
    }
}
