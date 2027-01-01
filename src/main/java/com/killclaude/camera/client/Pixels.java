package com.killclaude.camera.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

/** Where on a texture there is anything: most of a skin's outer layer is empty, and so are the corners of an item's picture. For {@link Cubes}. */
abstract class Pixels {
    /** One larger than this is not read back. All of it counts as there. */
    private static final int LARGEST = 1024;
    private static final int THERE = 25;

    private static final Map<ResourceLocation, Pixels> READ = new HashMap<>();

    static Pixels of(ResourceLocation texture) {
        return READ.computeIfAbsent(texture, name -> {
            AbstractTexture found = Minecraft.getInstance().getTextureManager().getTexture(name);
            return found instanceof TextureAtlas atlas ? new Atlas(atlas) : Whole.read(found);
        });
    }

    static void forget() {
        READ.clear();
    }

    abstract int wide();

    abstract int high();

    /**
     * @param middle is set to the middle of the pixel there
     * @return whether there is a pixel
     */
    abstract boolean at(float u, float v, float[] middle);

    /** A texture of its own. The game keeps those on the graphics card only. */
    private static final class Whole extends Pixels {
        private final int wide, high;
        private final boolean @Nullable [] there;

        private Whole(int wide, int high, boolean @Nullable [] there) {
            this.wide = wide;
            this.high = high;
            this.there = there;
        }

        private static Whole read(AbstractTexture texture) {
            RenderSystem.bindTexture(texture.getId());
            int wide = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH), high = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            if (wide <= 0 || high <= 0 || wide > LARGEST || high > LARGEST) return new Whole(Math.max(1, wide), Math.max(1, high), null);
            boolean[] there = new boolean[wide * high];
            try (NativeImage image = new NativeImage(wide, high, false)) {
                image.downloadTexture(0, false);
                for (int i = 0; i < there.length; i++) there[i] = image.getPixelRGBA(i % wide, i / wide) >>> 24 > THERE;
            }
            return new Whole(wide, high, there);
        }

        @Override
        int wide() {
            return wide;
        }

        @Override
        int high() {
            return high;
        }

        @Override
        boolean at(float u, float v, float[] middle) {
            int x = Mth.clamp((int) (u * wide), 0, wide - 1), y = Mth.clamp((int) (v * high), 0, high - 1);
            middle[0] = (x + 0.5f) / wide;
            middle[1] = (y + 0.5f) / high;
            return there == null || there[y * wide + x];
        }
    }

    /** The one large texture all items are on. It is far too large to read back, but the game still has each picture by itself. */
    private static final class Atlas extends Pixels {
        private final TextureAtlas atlas;
        /** Those asked for, the last one first. */
        private final List<TextureAtlasSprite> known = new ArrayList<>();

        private Atlas(TextureAtlas atlas) {
            this.atlas = atlas;
        }

        @Override
        int wide() {
            return 1;
        }

        @Override
        int high() {
            return 1;
        }

        private static boolean on(TextureAtlasSprite sprite, float u, float v) {
            return u >= sprite.getU0() && u <= sprite.getU1() && v >= sprite.getV0() && v <= sprite.getV1();
        }

        private @Nullable TextureAtlasSprite sprite(float u, float v) {
            for (int i = 0; i < known.size(); i++) {
                TextureAtlasSprite sprite = known.get(i);
                if (!on(sprite, u, v)) continue;
                if (i > 0) known.addFirst(known.remove(i));
                return sprite;
            }
            for (TextureAtlasSprite sprite : atlas.getTextures().values()) {
                if (!on(sprite, u, v)) continue;
                known.addFirst(sprite);
                return sprite;
            }
            return null;
        }

        @Override
        boolean at(float u, float v, float[] middle) {
            TextureAtlasSprite sprite = sprite(u, v);
            if (sprite == null) return false;
            int wide = sprite.contents().width(), high = sprite.contents().height();
            int x = Mth.clamp((int) ((u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * wide), 0, wide - 1);
            int y = Mth.clamp((int) ((v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * high), 0, high - 1);
            middle[0] = Mth.lerp((x + 0.5f) / wide, sprite.getU0(), sprite.getU1());
            middle[1] = Mth.lerp((y + 0.5f) / high, sprite.getV0(), sprite.getV1());
            return sprite.getPixelRGBA(0, x, y) >>> 24 > THERE;
        }
    }
}
