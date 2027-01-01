package com.killclaude.ranch.food.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.client.Holo;
import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarrotBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * What is ripe in the player's own garden, in their own game only: up to four people walk the same beds, and each has other crops. Each ripe one
 * is drawn on a patch over the young plants of the level ({@link RanchGarden#patches}), with a sparkle now and then, and a hologram over the bed
 * one looks at. The casting is {@link GardenCast}.
 */
final class GardenArt {
    private GardenArt() {}

    /** As far as any of it is drawn, from the nearest bed. */
    private static final double SEEN = 48;
    /** A panel shows this near, and an empty bed's this near. */
    private static final double PANEL = 9, EMPTY = 6;
    /** How far apart two panels are on the screen at least, and how straight one has to look for one, in radians. */
    private static final double APART = 0.4, LOOKED = 0.6;
    private static final int GOLD = 0xE8C15A;

    private static final BlockState[] FLOWERS = {Blocks.POPPY.defaultBlockState(), Blocks.DANDELION.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
            Blocks.ALLIUM.defaultBlockState(), Blocks.ORANGE_TULIP.defaultBlockState(), Blocks.PINK_TULIP.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState()};
    private static final ItemStack APPLE = new ItemStack(Items.APPLE), CARROT = new ItemStack(Items.CARROT);

    /** One for each patch that leaps, and two that swim by the end of the dock. */
    private static final RanchModel[] LEAPS = fish(RanchGarden.patches(Ingredient.FISH).size(), "flap"), SWIMS = fish(2, "swim");

    private static RanchModel[] fish(int n, String doing) {
        RanchModel[] out = new RanchModel[n];
        for (int i = 0; i < n; i++) out[i] = new RanchModel("ranch_fish", "ranch_fish", i * 7).loop(doing);
        return out;
    }

    static void init(IEventBus bus) {
        bus.addListener(GardenArt::onRender);
        bus.addListener((ClientTickEvent.Post event) -> onTick());
        GardenCast.init(bus);
    }

    /** Whether a line is out. */
    static boolean casting() {
        return GardenCast.out();
    }

    /** The line goes out to there, something bites, and it is the player's. */
    static void cast(Vec3 to) {
        GardenCast.start(to);
    }

    /** Level coordinates to the world's. */
    static Vec3 world(Vec3 at) {
        return HubLayout.LAND.world(at);
    }

    private static int ripe(Ingredient what) {
        return MyProfile.get(Pantry.PART).ripe(what);
    }

    private static boolean near(LocalPlayer player) {
        if (player == null || HubLayout.of(player.level()) != HubLayout.LAND) return false;
        for (Ingredient one : Ingredient.grown()) {
            if (RanchGarden.bed(one).move(world(Vec3.ZERO)).distanceToSqr(player.position()) < SEEN * SEEN) return true;
        }
        return false;
    }

    /** The ripe places of a bed, in the world: as many patches as are ripe. */
    private static List<BlockPos> grown(Ingredient what) {
        List<List<BlockPos>> patches = RanchGarden.patches(what);
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < Math.min(ripe(what), patches.size()); i++) patches.get(i).forEach(p -> out.add(HubLayout.LAND.world(p)));
        return out;
    }

    private static void onTick() {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        if (level == null || game.isPaused() || !near(game.player) || level.getGameTime() % 4 != 0) return;
        Ingredient what = Ingredient.grown().get(level.random.nextInt(Ingredient.grown().size()));
        List<BlockPos> at = grown(what);
        if (at.isEmpty()) return;
        BlockPos p = at.get(level.random.nextInt(at.size()));
        double up = switch (what) {
            case APPLE -> 0.4;
            case FISH -> 0.95;
            default -> 0.9;
        };
        level.addParticle(what == Ingredient.FISH ? ParticleTypes.BUBBLE_POP : ParticleTypes.WAX_ON,
                p.getX() + level.random.nextDouble(), p.getY() + up + level.random.nextDouble() * 0.3, p.getZ() + level.random.nextDouble(), 0, 0, 0);
    }

    private static void onRender(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !near(game.player)) return;
        ClientLevel level = game.level;
        float time = (Util.getMillis() % 3_600_000) / 1000f;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        for (BlockPos p : grown(Ingredient.WHEAT)) crop(pose, buffers, level, p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE), time, 1.15f);
        for (BlockPos p : grown(Ingredient.CARROT)) {
            crop(pose, buffers, level, p, Blocks.CARROTS.defaultBlockState().setValue(CarrotBlock.AGE, CarrotBlock.MAX_AGE), time, 1.05f);
            pulled(pose, buffers, level, p);
        }
        for (BlockPos p : grown(Ingredient.APPLE)) apple(pose, buffers, level, p, time);
        for (BlockPos p : grown(Ingredient.DYE_FLOWER)) flowers(pose, buffers, level, p, time);
        float part = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        List<BlockPos> shoals = grown(Ingredient.FISH);
        for (int i = 0; i < shoals.size(); i++) leap(pose, buffers, level, LEAPS[i], shoals.get(i), time, part);
        if (!shoals.isEmpty()) swim(pose, buffers, level, time, part);
        buffers.endBatch();
        for (BlockPos p : grown(Ingredient.FISH)) shoal(pose, buffers, p, time);
        buffers.endBatch(RenderType.debugQuads());
        pose.popPose();
        GardenCast.draw(event);
        Ingredient aimed = FoodClient.aimed();
        if (aimed != null && aimed != Ingredient.APPLE) {
            AABB bed = RanchGarden.bed(aimed).move(world(Vec3.ZERO));
            double floor = bed.minY + 1;
            Holo.outline(event, List.of(new AABB(bed.minX, floor - 0.04, bed.minZ, bed.maxX, floor + 0.04, bed.maxZ)), GOLD);
        }
        panels(event, game.player);
    }

    // ---- What grows ------------------------------------------------------------------------------

    private static void block(PoseStack pose, MultiBufferSource buffers, ClientLevel level, BlockPos p, BlockState state) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, LevelRenderer.getLightColor(level, p), OverlayTexture.NO_OVERLAY);
    }

    /** A number from 0 to 1 that is always the same for a place. */
    private static float chance(BlockPos p, int salt) {
        return (Mth.getSeed(p.getX(), p.getY() + salt * 31, p.getZ()) >>> 16 & 1023) / 1023f;
    }

    /** A grown crop, a little larger than the young one it covers, swaying from its root. */
    private static void crop(PoseStack pose, MultiBufferSource buffers, ClientLevel level, BlockPos p, BlockState state, float time, float tall) {
        pose.pushPose();
        pose.translate(p.getX() + 0.5, p.getY() - 0.06, p.getZ() + 0.5);
        sway(pose, p, time, 3);
        pose.scale(1.06f, tall, 1.06f);
        pose.translate(-0.5, 0, -0.5);
        block(pose, buffers, level, p, state);
        pose.popPose();
    }

    private static void sway(PoseStack pose, BlockPos p, float time, float degrees) {
        float phase = p.getX() * 0.7f + p.getZ() * 0.4f;
        pose.mulPose(Axis.ZP.rotationDegrees(degrees * Mth.sin(time * 1.6f + phase)));
        pose.mulPose(Axis.XP.rotationDegrees(degrees * 0.6f * Mth.sin(time * 1.1f + phase * 1.7f)));
    }

    private static void item(PoseStack pose, MultiBufferSource buffers, ClientLevel level, ItemStack stack, int light) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
    }

    /** Three carrots heaved half out of the earth, which is what tells a ripe bed from far off. */
    private static void pulled(PoseStack pose, MultiBufferSource buffers, ClientLevel level, BlockPos p) {
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            // High enough that the orange stands clear of the leaves.
            pose.translate(p.getX() + 0.15 + 0.25 * i + 0.2 * chance(p, 1 + i), p.getY() + 0.48, p.getZ() + 0.2 + 0.6 * chance(p, 3 + i));
            pose.mulPose(Axis.YP.rotationDegrees(360 * chance(p, 5 + i)));
            // The picture lies corner to corner: this stands it with the leaves up.
            pose.mulPose(Axis.ZP.rotationDegrees(45));
            pose.scale(0.85f, 0.85f, 0.85f);
            item(pose, buffers, level, CARROT, LevelRenderer.getLightColor(level, p));
            pose.popPose();
        }
    }

    /** Stand-in until there is a model: the item twice, crosswise, swinging from the leaf above. */
    private static void apple(PoseStack pose, MultiBufferSource buffers, ClientLevel level, BlockPos p, float time) {
        int light = LevelRenderer.getLightColor(level, p);
        pose.pushPose();
        pose.translate(p.getX() + 0.3 + 0.4 * chance(p, 1), p.getY() + 1.02 - 0.25 * chance(p, 2), p.getZ() + 0.3 + 0.4 * chance(p, 3));
        sway(pose, p, time, 7);
        pose.mulPose(Axis.YP.rotationDegrees(360 * chance(p, 4)));
        pose.translate(0, -0.32, 0);
        pose.scale(0.75f, 0.75f, 0.75f);
        item(pose, buffers, level, APPLE, light);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        item(pose, buffers, level, APPLE, light);
        pose.popPose();
    }

    /** Three big flowers of mixed kinds on one place. */
    private static void flowers(PoseStack pose, MultiBufferSource buffers, ClientLevel level, BlockPos p, float time) {
        for (int i = 0; i < 3; i++) {
            float turn = Mth.TWO_PI * (i / 3f + chance(p, 5)), size = 1.05f + 0.45f * chance(p, 6 + i);
            pose.pushPose();
            pose.translate(p.getX() + 0.5 + 0.28 * Mth.cos(turn), p.getY(), p.getZ() + 0.5 + 0.28 * Mth.sin(turn));
            sway(pose, p.above(i), time, 4);
            pose.scale(size, size, size);
            pose.translate(-0.5, 0, -0.5);
            block(pose, buffers, level, p, FLOWERS[(int) (chance(p, 9) * 40 + i * 2) % FLOWERS.length]);
            pose.popPose();
        }
    }

    // ---- The fish --------------------------------------------------------------------------------

    /** Where the surface of the pond is, over the block of water a shoal is in. */
    private static double surface(BlockPos p) {
        return p.getY() + 0.89;
    }

    /** Two dark shapes circling at the surface, and rings on it. Under the water they would hardly be seen. */
    private static void shoal(PoseStack pose, MultiBufferSource buffers, BlockPos p, float time) {
        VertexConsumer quads = buffers.getBuffer(RenderType.debugQuads());
        double cx = p.getX() + 0.5, cz = p.getZ() + 0.5, y = surface(p) + 0.008;
        for (int i = 0; i < 2; i++) {
            float way = i == 0 ? 1 : -1, a = way * time * (0.9f + 0.4f * chance(p, i)) + Mth.TWO_PI * chance(p, 2 + i);
            float round = 0.45f + 0.35f * i, size = 1.05f - 0.25f * i, wag = 0.45f * Mth.sin(time * 9 + i * 2);
            float hx = -Mth.sin(a) * way, hz = Mth.cos(a) * way;
            double x = cx + round * Mth.cos(a), z = cz + round * Mth.sin(a);
            // A body pointed at both ends, then the tail that beats.
            flat(quads, pose, x, y, z, hx, hz, 0xB40A1624, size, new float[][] {{0.5f, 0}, {0.15f, 0.17f}, {-0.3f, 0}, {0.15f, -0.17f}});
            flat(quads, pose, x, y, z, hx, hz, 0xB40A1624, size, new float[][] {{-0.25f, 0}, {-0.55f, 0.16f + wag * 0.2f}, {-0.46f, wag * 0.2f}, {-0.55f, -0.16f + wag * 0.2f}});
        }
        float ring = (time * 0.45f + chance(p, 4)) % 1.6f;
        if (ring < 1) ring(quads, pose, cx, surface(p) + 0.015, cz, 0.15 + ring * 0.8, (int) (150 * (1 - ring)) << 24 | 0xE8F4FF);
    }

    /** A shape lying level, its points given along and across the way it heads. */
    private static void flat(VertexConsumer quads, PoseStack pose, double x, double y, double z, float hx, float hz, int colour, float size, float[][] points) {
        for (float[] point : points) {
            float along = point[0] * size, across = point[1] * size;
            quads.addVertex(pose.last(), (float) (x + hx * along - hz * across), (float) y, (float) (z + hz * along + hx * across)).setColor(colour);
        }
    }

    static void ring(VertexConsumer quads, PoseStack pose, double x, double y, double z, double radius, int colour) {
        int parts = 16;
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts, b = Math.PI * 2 * (i + 1) / parts, in = radius - 0.05;
            for (double[] v : new double[][] {{a, in}, {a, radius}, {b, radius}, {b, in}}) {
                quads.addVertex(pose.last(), (float) (x + v[1] * Math.cos(v[0])), (float) y, (float) (z + v[1] * Math.sin(v[0]))).setColor(colour);
            }
        }
    }

    /** Now and then one jumps clear of the water, which is seen from the meadow. */
    private static void leap(PoseStack pose, MultiBufferSource buffers, ClientLevel level, RanchModel fish, BlockPos p, float time, float part) {
        float every = 4 + 3 * chance(p, 5), t = (time + every * chance(p, 6)) % every;
        if (t > 0.8f) return;
        float share = t / 0.8f;
        pose.pushPose();
        pose.translate(p.getX() + 0.5 + share - 0.5, surface(p) - 0.15 + 1.1 * Mth.sin(share * Mth.PI), p.getZ() + 0.5);
        // Heading east, its nose up on the way out and down on the way in.
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.XP.rotationDegrees(50 - 100 * share));
        pose.translate(0, -0.2, 0);
        pose.scale(0.85f, 0.85f, 0.85f);
        fish.draw(pose, buffers, LevelRenderer.getLightColor(level, p.above()), part);
        pose.popPose();
    }

    /** Two of them nosing round the end of the dock, under the water. */
    private static void swim(PoseStack pose, MultiBufferSource buffers, ClientLevel level, float time, float part) {
        Vec3 middle = world(RanchGarden.ROD.add(1, -1.55, 1.4));
        for (int i = 0; i < SWIMS.length; i++) {
            float way = i == 0 ? 1 : -1, a = way * time * (0.5f + 0.15f * i) + Mth.PI * i, round = 0.7f + 0.5f * i;
            Vec3 at = middle.add(round * Mth.cos(a), -0.25 * i, 0.6 * round * Mth.sin(a));
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(way * Mth.sin(a), -way * 0.6f * Mth.cos(a))));
            pose.scale(0.75f, 0.75f, 0.75f);
            SWIMS[i].draw(pose, buffers, LevelRenderer.getLightColor(level, BlockPos.containing(at)), part);
            pose.popPose();
        }
    }

    // ---- The holograms ---------------------------------------------------------------------------

    private record Shown(Ingredient what, Vec3 at, Vec3 way, double off) {}

    /** Over each ripe bed that is near and looked at, the straightest first, and none over another. */
    private static void panels(RenderLevelStageEvent event, LocalPlayer player) {
        Vec3 eye = event.getCamera().getPosition(), view = new Vec3(event.getCamera().getLookVector());
        Ingredient aimed = FoodClient.aimed();
        List<Shown> near = new ArrayList<>();
        for (Ingredient one : Ingredient.grown()) {
            Vec3 at = world(RanchGarden.panel(one));
            double reach = ripe(one) > 0 ? PANEL : EMPTY;
            if (player.getEyePosition().distanceTo(at) > reach) continue;
            Vec3 way = at.add(0, 0.3, 0).subtract(eye).normalize();
            double off = one == aimed ? 0 : Math.acos(Mth.clamp(way.dot(view), -1, 1));
            if (off < LOOKED) near.add(new Shown(one, at, way, off));
        }
        near.sort(Comparator.comparingDouble(Shown::off));
        List<Shown> shown = new ArrayList<>();
        for (Shown one : near) {
            if (shown.stream().anyMatch(other -> Math.acos(Mth.clamp(other.way.dot(one.way), -1, 1)) < APART)) continue;
            shown.add(one);
            Holo.panel(event, one.at, panel(one.what));
        }
    }

    private static Holo.Panel panel(Ingredient what) {
        Holo.Panel panel = Holo.Panel.of(what.title());
        int n = ripe(what);
        if (n == 0) {
            // One long line in two, or the panel would cover half the screen.
            String text = Component.translatable("killclaude.ranch.garden.empty").getString();
            int cut = text.indexOf(' ', text.length() / 2 - 3);
            return cut < 0 ? panel.row(Component.literal(text)) : panel.row(Component.literal(text.substring(0, cut))).row(Component.literal(text.substring(cut + 1)));
        }
        Component how = Component.translatable(what == Ingredient.FISH ? "killclaude.ranch.garden.cast" : "killclaude.ranch.garden.pick");
        return panel.coloured(GOLD).row(Component.translatable("killclaude.ranch.garden.ripe", n))
                .row(Component.empty().append(KeyCaps.of(Minecraft.getInstance().options.keyUse)).append(" ").append(how)).icon(new ItemStack(what.icon()), "");
    }
}
