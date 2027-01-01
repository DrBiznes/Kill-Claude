package com.killclaude.rooms.chest.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Ui;
import com.killclaude.items.ItemText;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.items.client.ItemHud;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.chest.ChestBlockEntity;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestModule;
import com.killclaude.rooms.chest.ChestPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The chest, and over it what is in it for us, its price, and a friend's glow. All of it from {@link ChestViews}. */
final class ChestRenderer extends GeoBlockRenderer<ChestBlockEntity> {
    /** Ticks from the chest to our hands. */
    static final int FLIGHT = 6;
    private static final int BEAM = 130;
    private static final double PRICE_FROM = 14, NOTE_FROM = 9;
    private static final ResourceLocation GLOW = KcIds.id("textures/entity/chest_glow.png"), COIN = KcIds.id("textures/item/token_coin.png");

    ChestRenderer(BlockEntityRendererProvider.Context context) {
        super(new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class Model extends GeoModel<ChestBlockEntity> {
        private static ResourceLocation file(ChestBlockEntity chest, String folder, String end) {
            return KcIds.id(folder + "/block/" + chest.kind().model() + end);
        }

        @Override
        public ResourceLocation getModelResource(ChestBlockEntity chest) {
            return file(chest, "geo", ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(ChestBlockEntity chest) {
            return file(chest, "textures", ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(ChestBlockEntity chest) {
            return file(chest, "animations", ".animation.json");
        }
    }

    // ---- The chest -------------------------------------------------------------------------------

    @Override
    public void preRender(PoseStack pose, ChestBlockEntity chest, BakedGeoModel model, MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again, float partial, int light,
            int overlay, int colour) {
        ChestView view = ChestViews.at(chest.getBlockPos());
        // Inside a crack it is a sheet, over an open chest it is real light (see broken).
        model.getBone("light").ifPresent(bone -> bone.setHidden(view != null && lit(view, ChestViews.now()) > 0));
        model.getBone("note").ifPresent(bone -> bone.setHidden(view == null || view.note == null || view.open));
        super.preRender(pose, chest, model, buffers, buffer, again, partial, light, overlay, colour);
    }

    /** The light in its seams is white while it strains, and takes the colour of the best thing inside just before it bursts. */
    @Override
    public void renderRecursively(PoseStack pose, ChestBlockEntity chest, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, boolean again, float partial, int light,
            int overlay, int colour) {
        super.renderRecursively(pose, chest, bone, type, buffers, buffer, again, partial, light, overlay, bone.getName().equals("light") ? glow(chest) : colour);
    }

    private static int glow(ChestBlockEntity chest) {
        ChestView view = ChestViews.at(chest.getBlockPos());
        if (view == null) return -1;
        if (view.open) return view.tells(ChestViews.now()) ? colour(view.tier) : -1;
        return view.friendOpens(ChestViews.now()) ? colour(view.friendTier) : -1;
    }

    private static int colour(int tier) {
        return tier < 0 ? -1 : 0xFF000000 | Tier.values()[tier].color;
    }

    // ---- Over it ---------------------------------------------------------------------------------

    /** For the chest being drawn: where our eye is and which way to turn to it, in the grid it stands in. On the sand turtle that moves and turns. */
    private static Vec3 eye = Vec3.ZERO;
    private static Quaternionf towardsUs = new Quaternionf();

    private static void placed(Minecraft mc, BlockPos chest, float partial) {
        eye = SableBridge.seenFrom(mc.level, chest, mc.gameRenderer.getMainCamera().getPosition(), partial);
        towardsUs = new Quaternionf(SableBridge.turnedAt(mc.level, chest, partial).conjugate()).mul(mc.getEntityRenderDispatcher().cameraOrientation());
    }

    /** A point of the world, from the middle of the chest's floor. */
    private static Vec3 fromChest(Minecraft mc, ChestView view, Vec3 point, float partial) {
        return SableBridge.seenFrom(mc.level, view.pos, point, partial).subtract(Vec3.atBottomCenterOf(view.pos));
    }

    @Override
    public void render(ChestBlockEntity chest, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        ChestView view = ChestViews.at(chest.getBlockPos());
        double now = ChestViews.now();
        placed(mc, chest.getBlockPos(), partial);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (view != null) strain(pose, view, now);
        pose.translate(-0.5, 0, -0.5);
        super.render(chest, partial, pose, buffers, light, overlay);
        pose.popPose();
        if (mc.player == null || chest.getLevel() == null) return;
        double far = Math.sqrt(chest.getBlockPos().distToCenterSqr(eye));
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (view == null || !view.open) {
            int price = view == null ? 0 : view.price;
            double y = chest.kind().top() + 0.45;
            // Its light fades out up close, so a weapon chest says its rarity there too.
            double above = chest.kind().weapon() ? 0.25 : 0;
            if (above > 0 && far < PRICE_FROM) text(pose, buffers, ChestModule.block(chest.kind()).getName(), new Vec3(0, y + above, 0), 0.02f, 0xFF000000 | chest.kind().glow);
            if (price > 0 && far < PRICE_FROM) {
                int colour = ItemHud.tokens() < price ? Ui.RED : 0xFF000000 | ItemText.GOLD;
                text(pose, buffers, Component.translatable("killclaude.loot.price", price), new Vec3(0, y, 0), 0.022f, colour);
            }
            if (view != null && view.note != null && far < NOTE_FROM) {
                text(pose, buffers, view.note, new Vec3(0, y + above + 0.3, 0), 0.018f, Ui.IVORY);
                for (int i = 0; i < view.items.size(); i++) {
                    ChestPayload.Item item = view.items.get(i);
                    Vec3 side = Vec3.atLowerCornerOf(view.facing.getClockWise().getNormal()).scale((i - (view.items.size() - 1) / 2.0) * 0.36);
                    item(mc, pose, buffers, item.stack(), side.add(0, y + above + 0.62, 0), 0.28f, (float) now * 2, light);
                }
            }
        }
        if (view != null) {
            broken(pose, buffers, view, now);
            coins(mc, pose, buffers, view, partial, now);
            if (view.open) for (ChestPayload.Item item : view.items) shown(mc, pose, buffers, view, item, now);
            for (ChestView.Flying f : view.flying) {
                float p = (float) Mth.clamp((now - f.since()) / FLIGHT, 0, 1);
                Vec3 from = f.from().subtract(Vec3.atBottomCenterOf(view.pos)), to = fromChest(mc, view, mc.player.getPosition(partial).add(0, 0.9, 0), partial);
                item(mc, pose, buffers, f.stack(), from.lerp(to, p * p), 0.5f * (1 - 0.6f * p), (float) now * 20, LightTexture.FULL_BRIGHT);
            }
            beam(chest, view, pose, buffers, partial, now);
        }
        pose.popPose();
    }

    /** It can't hold what is in it: it shakes harder and harder and sinks, stays down while it unseals, and jumps as it bursts. */
    private static void strain(PoseStack pose, ChestView view, double now) {
        double age = now - view.openedAt, wind = view.wind(), burst = view.bursts();
        if (!view.open || wind == 0 || age > burst + 10) return;
        if (age < burst) {
            float p = (float) Math.min(1, age / wind);
            if (age < wind) {
                pose.mulPose(Axis.ZP.rotationDegrees(4 * p * (float) Math.sin(age * 2.6)));
                pose.mulPose(Axis.XP.rotationDegrees(2 * p * (float) Math.sin(age * 3.7)));
            }
            float low = 0.14f * p * p;
            pose.scale(1 + low * 0.6f, 1 - low, 1 + low * 0.6f);
        } else {
            double since = age - burst;
            float jump = (float) (0.22 * Math.exp(-since * 0.4) * Math.cos(since * 1.1));
            pose.scale(1 - jump * 0.5f, 1 + jump, 1 - jump * 0.5f);
        }
    }

    /** 0 to 1: how much light comes out of it. For us as long as something is in it, for a friend's chest as long as we see it open. */
    private static float lit(ChestView view, double now) {
        if (view.open && !view.items.isEmpty()) return (float) Mth.clamp((now - view.openedAt - view.bursts() - 1) / 4, 0, 1);
        return view.friendOpens(now) ? (float) Mth.clamp((now - view.friendAt - 2) / 4, 0, 1) : 0;
    }

    /** The light that breaks out: a glow that stays while something is inside, and rays until the best one is up. */
    private static void broken(PoseStack pose, MultiBufferSource buffers, ChestView view, double now) {
        float lit = lit(view, now);
        ChestKind kind = view.kind;
        int tier = view.open ? view.tier : view.friendTier, colour = view.open && !view.tells(now) ? 0xFFFFFF : tier < 0 ? kind.glow : colour(tier);
        if (lit > 0) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-view.facing.toYRot()));
            float x = kind.width / 32 * 0.78f, z = kind.depth / 32 * 0.72f, breath = 0.92f + 0.08f * (float) Math.sin(now * 0.15);
            ChestLight.column(pose, buffers, colour, 0.75f * lit * breath, 2, kind.from * 0.8f, 1.1f * lit, x, z, x * 1.25f);
            pose.popPose();
        }
        if (!view.open) return;
        double age = now - view.openedAt, burst = view.bursts(), last = view.bestLands() + 14;
        if (age > last) return;
        // Thin ones through the cracks while it shakes, then all at once.
        float out = age < burst ? 0.35f * (float) (age / Math.max(1, burst)) : (float) Math.min(1, 0.35 + (age - burst) / 5), fades = (float) Mth.clamp((last - age) / 14, 0, 1);
        float most = tier >= Tier.RARE.ordinal() ? 2.9f : tier >= 0 ? 2.1f : 1.5f;
        ChestLight.rays(pose, buffers, towardsUs, colour, new Vec3(0, kind.from, 0), most * out, (age < burst ? 0.8f : 0.55f) * fades, now);
    }

    /** What we pay flies from us into the lid. */
    private static void coins(Minecraft mc, PoseStack pose, MultiBufferSource buffers, ChestView view, float partial, double now) {
        if (!view.winding(now) || view.price == 0) return;
        Vec3 from = fromChest(mc, view, mc.player.getPosition(partial).add(mc.player.getViewVector(partial).scale(0.8)).add(0, 1, 0), partial), to = new Vec3(0, view.kind.top() * 0.8, 0);
        for (int i = 0; i < ChestView.COINS; i++) {
            double p = (now - view.openedAt - i) / ChestView.COIN;
            if (p < 0 || p > 1) continue;
            Vec3 at = from.lerp(to, p).add(0.35 * Math.sin(i * 2.4) * Math.sin(Math.PI * p), 0.7 * Math.sin(Math.PI * p), 0.35 * Math.cos(i * 2.4) * Math.sin(Math.PI * p));
            sprite(pose, buffers, COIN, at, 0.2f, -1);
        }
    }

    private static void shown(Minecraft mc, PoseStack pose, MultiBufferSource buffers, ChestView view, ChestPayload.Item item, double now) {
        float up = view.up(item, now);
        if (up <= 0) return;
        Vec3 at = view.offset(item, now);
        boolean looked = ChestHand.pointsAt(view, item);
        float size = view.size(item) * Mth.lerp(up, 0.3f, 1) * (looked ? 1.2f : 1), turn = (float) (now * 2.2 + view.slot(item) * 40);
        Tier tier = ItemTiers.of(item.stack());
        int colour = ChestViews.colour(tier);
        boolean rare = tier != null && tier.compareTo(Tier.RARE) >= 0;
        // The tier before anything else: it draws a ribbon of its colour through the air, and keeps a star of it.
        double age = now - view.openedAt - view.starts(item), landed = age - view.rise();
        if (landed < ChestView.TRAIL) {
            List<Vec3> way = new ArrayList<>();
            for (double back = 0; back <= ChestView.TRAIL; back += 0.5) if (age - back > 0) way.add(view.offset(item, Math.min(now - back, view.openedAt + view.starts(item) + view.rise())));
            ChestLight.ribbon(pose, buffers, colour, way, rare ? 0.17f : 0.12f, eye.subtract(Vec3.atBottomCenterOf(view.pos)));
        }
        if (up < 1) {
            // Nothing but the drop: its colour, and a white heart.
            float round = rare ? 0.75f : 0.55f;
            shine(pose, buffers, at, round, 0xFF000000 | colour);
            shine(pose, buffers, at, round * 0.45f, -1);
            return;
        }
        landed(pose, buffers, tier, at, landed, now);
        if (tier != null) shine(pose, buffers, at, size * (tier == Tier.COMMON && !looked ? 1.5f : 1.9f), 0xFF000000 | colour);
        // It grows as the pieces jump into it, and the number counts them.
        float counted = (float) Mth.clamp(landed / 8, 0, 1);
        int number = Math.max(1, Math.round(item.count() * counted)), pieces = number == 1 ? 1 : number < 8 ? 2 : number < 32 ? 3 : 4;
        for (int i = 0; i < pieces; i++) {
            double hop = i == 0 ? 0 : 0.25 * Math.max(0, 1 - Math.abs(landed - i * 2.5) / 2);
            item(mc, pose, buffers, item.stack(), at.add(0.09 * ((i + 1) / 2) * (i % 2 == 0 ? -1 : 1), hop - 0.03 * i, 0.05 * i), size, turn + i * 25, LightTexture.FULL_BRIGHT);
        }
        if (item.count() > 1 && landed > 0) text(pose, buffers, Component.literal("×" + number), new Vec3(at.x, Math.max(0.16, at.y - size * 0.55 - 0.08), at.z), 0.016f, Ui.IVORY);
    }

    /** Where a drop came down: a flash, and a column of its colour that stays thin until the item is taken. What has no tier only flashes. */
    private static void landed(PoseStack pose, MultiBufferSource buffers, @Nullable Tier tier, Vec3 at, double since, double now) {
        float flash = (float) Mth.clamp(1 - since / 8, 0, 1);
        if (flash > 0) shine(pose, buffers, at, 0.6f + 1.6f * (1 - flash), (int) (230 * flash) << 24 | ChestViews.colour(tier));
        if (tier == null) return;
        float wide = 0.045f + 0.16f * flash, tall = 1.6f + 0.8f * tier.ordinal() + 2 * flash;
        pose.pushPose();
        pose.translate(at.x, 0, at.z);
        ChestLight.column(pose, buffers, tier.color, 0.45f + 0.45f * flash, (float) (now % 40 / 20), 0.02f, tall, wide, wide, wide);
        pose.popPose();
    }

    private static void item(Minecraft mc, PoseStack pose, MultiBufferSource buffers, ItemStack stack, Vec3 at, float size, float turn, int light) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.scale(size, size, size);
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        pose.popPose();
    }

    /** A pixel star behind it, towards us. */
    private static void shine(PoseStack pose, MultiBufferSource buffers, Vec3 at, float size, int colour) {
        Vec3 away = at.add(new Vec3(towardsUs.transform(new Vector3f(0, 0, -0.3f))));
        sprite(pose, buffers, GLOW, away, size, colour);
    }

    private static void sprite(PoseStack pose, MultiBufferSource buffers, ResourceLocation picture, Vec3 at, float size, int colour) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(towardsUs);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(picture));
        float h = size / 2;
        float[][] corners = {{-h, -h, 0, 1}, {h, -h, 1, 1}, {h, h, 1, 0}, {-h, h, 0, 0}};
        for (float[] c : corners) out.addVertex(pose.last(), c[0], c[1], 0).setColor(colour).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        pose.popPose();
    }

    private static void text(PoseStack pose, MultiBufferSource buffers, Component text, Vec3 at, float pixel, int colour) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(towardsUs);
        pose.scale(pixel, -pixel, pixel);
        mc.font.drawInBatch(text, -mc.font.width(text) / 2f, 0, colour, true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** A Legendary, ours or a friend's, is seen from anywhere. */
    private static void beam(ChestBlockEntity chest, ChestView view, PoseStack pose, MultiBufferSource buffers, float partial, double now) {
        boolean ours = view.open;
        if ((ours ? view.tier : view.friendTier) != Tier.LEGENDARY.ordinal()) return;
        // With ours it stands where the one it is for has landed and comes with that, or it would give it away.
        double age = now - (ours ? view.openedAt + view.bestLands() : view.friendAt + view.kind.reveal);
        if (age < 0 || age > BEAM) return;
        float wide = (float) (0.14 * Math.min(1, Math.min(age / 6, (BEAM - age) / 20)));
        pose.pushPose();
        if (ours) {
            Vec3 spot = view.bestSpot();
            pose.translate(spot.x, 0, spot.z);
        }
        // It puts itself in the middle of the block.
        pose.translate(-0.5, 0, -0.5);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, 1, chest.getLevel().getGameTime(), ours ? 3 : 1, 200, FastColor.ARGB32.opaque(Tier.LEGENDARY.color), wide,
                wide * 1.6f);
        pose.popPose();
    }

    // ---- Seen from where -------------------------------------------------------------------------

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRenderOffScreen(ChestBlockEntity chest) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(ChestBlockEntity chest) {
        ChestView view = ChestViews.at(chest.getBlockPos());
        double now = ChestViews.now();
        boolean beam = view != null && (now - view.openedAt < 200 || now - view.friendAt < 200);
        AABB box = new AABB(chest.getBlockPos()).inflate(2.5);
        return beam ? box.setMaxY(box.maxY + 200) : box;
    }
}
