package com.killclaude.meta.unlock.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;

/**
 * Draws a model as nothing but its outline filled with one gray: its shape can be seen, its colours and its glint can't. A
 * {@code BufferSource} with buffers of its own, because GeckoLib draws a gun into the game's own as soon as it is given anything else.
 */
public final class Shadow extends MultiBufferSource.BufferSource {
    private static final int GRAY = 0x6E;
    /** The shader of the glowing outline does just this: one colour wherever the texture isn't clear. */
    private static final RenderType FLAT = RenderType.create("killclaude_shadow", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_OUTLINE_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false))
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false));
    private static final Set<RenderType> ITEMS = Set.of(Sheets.cutoutBlockSheet(), Sheets.solidBlockSheet(), Sheets.translucentCullBlockSheet(), Sheets.translucentItemSheet());

    public Shadow() {
        super(new ByteBufferBuilder(1536), new Object2ObjectLinkedOpenHashMap<>(Map.of(FLAT, new ByteBufferBuilder(1536))));
    }

    private VertexConsumer real(RenderType type) {
        return super.getBuffer(type);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        if (ITEMS.contains(type)) return new Gray(this, FLAT);
        // Guns have a texture of their own and keep their way of being drawn.
        if (type.format() == DefaultVertexFormat.NEW_ENTITY) return new Gray(this, type);
        return Nothing.INSTANCE;
    }

    private static final class Gray implements VertexConsumer {
        /** The white flash of a creeper on black texture, as strong as it takes to come out at {@link #GRAY}. */
        private static final int FLASH_U = 9, FLASH_V = 10, BRIGHT = 15 << 4;

        private final Shadow source;
        private final RenderType type;
        private VertexConsumer to;

        Gray(Shadow source, RenderType type) {
            this.source = source;
            this.type = type;
            this.to = source.real(type);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            // A gun draws its parts in between, and that closes the buffer of the rest.
            to = source.real(type);
            int gray = type == FLAT ? GRAY : 0;
            to.addVertex(x, y, z).setColor(gray, gray, gray, 255);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(FLASH_U, FLASH_V);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(BRIGHT, BRIGHT);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }

    /** For the glint. */
    private enum Nothing implements VertexConsumer {
        INSTANCE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
