package com.killclaude.ranch.play.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.Rail;
import com.killclaude.ranch.play.RailCarEntity;
import com.killclaude.ranch.play.RailLine;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The cars of the little railway, in boxes until the models of docs/ENEMIES.md R1 to R3 are made, and what the line sounds and smokes like. All of
 * it is worked out here from the cars this client has, so nothing is sent for it.
 */
final class RailView {
    private RailView() {}

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(Rail.CAR.get(), Cars::new));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, RailView::onClick);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    /** Our weapons take the right click for themselves, and one in the hand is no reason to walk. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isUseItem() || event.isCanceled() || game.player == null || game.player.isShiftKeyDown()) return;
        if (!(game.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof RailCarEntity car)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        game.player.swing(InteractionHand.MAIN_HAND);
        game.gameMode.interact(game.player, car, InteractionHand.MAIN_HAND);
    }

    // ---- Sound and smoke ------------------------------------------------------------------------------

    private static float travelled, puffed;
    private static boolean stood = true;
    private static int second, warned, mouth, since;

    private static void tick() {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        if (level == null || game.player == null || game.isPaused() || HubLayout.of(level) != HubLayout.LAND) return;
        RailCarEntity engine = null;
        for (var one : level.entitiesForRendering()) if (one instanceof RailCarEntity car && car.number() == 0) engine = car;
        if (engine == null) return;
        RailLine line = engine.line();
        if (line == null) return;
        double time = level.getGameTime() + 2;
        RailLine.Car now = line.car(0, time);
        boolean stands = line.stands(time);
        since = stands ? 0 : since + 1;
        float speed = (float) now.speed();
        clicks(level, engine, speed);
        if (second > 0 && --second == 0) sound(level, engine.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.35f, 0.8f);
        if (warned > 0) warned--;
        if (mouth > 0) mouth--;
        if (stood && !stands) whistle(level, engine.position());
        if (!stood && stands) sound(level, engine.position(), SoundEvents.BELL_BLOCK, 0.2f, 1.2f);
        stood = stands;
        if (engine.railway() >= 3 && mouth == 0 && nearsMouth(line, time)) {
            whistle(level, engine.position());
            mouth = 100;
        }
        if (warned == 0 && !stands && somebodyAhead(level, line, time, speed)) {
            whistle(level, engine.position());
            warned = 120;
        }
        if (engine.railway() > 1) smoke(level, engine, speed, stands);
    }

    private static void clicks(ClientLevel level, RailCarEntity engine, float speed) {
        travelled += speed;
        if (travelled < 1.1f) return;
        travelled -= 1.1f;
        sound(level, engine.position(), SoundEvents.CHAIN_STEP, 0.12f, 1.3f + level.random.nextFloat() * 0.2f);
    }

    /** Two notes, quiet: it runs all day. */
    private static void whistle(ClientLevel level, Vec3 at) {
        sound(level, at, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.35f, 1);
        second = 7;
    }

    /** Whether it will soon be at the way into a tunnel, or at the barn's door. */
    private static boolean nearsMouth(RailLine line, double time) {
        Vec3 soon = HubLayout.LAND.world(line.car(0, time + 24).feet());
        List<PlaySpots.Spot> ends = PlaySpots.of(Building.RAILWAY, 3, PlaySpots.Place.TUNNEL);
        for (int i = 0; i < ends.size(); i += 2) if (soon.distanceToSqr(HubLayout.LAND.world(ends.get(i).feet())) < 0.16) return true;
        Vec3 barn = HubLayout.LAND.world(HubRanch.MIDDLE.add(16, 0, 0));
        return soon.distanceToSqr(barn.add(0, RailLine.RAIL, 0)) < 0.16;
    }

    private static boolean somebodyAhead(ClientLevel level, RailLine line, double time, float speed) {
        if (speed < 0.02) return false;
        for (int ticks = 4; ticks * speed < 6; ticks += 4) {
            Vec3 there = HubLayout.LAND.world(line.car(0, time + ticks).feet());
            for (Player one : level.players()) {
                if (!one.isPassenger() && !one.isSpectator() && Math.abs(one.getY() - there.y) < 1.5 && Mth.square(one.getX() - there.x) + Mth.square(one.getZ() - there.z) < 0.7) return true;
            }
        }
        return false;
    }

    /** A chuff with each bit of the way, thicker as it sets off, and steam at the platform. */
    private static void smoke(ClientLevel level, RailCarEntity engine, float speed, boolean stands) {
        double yaw = Math.toRadians(engine.getYRot());
        Vec3 ahead = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 funnel = engine.position().add(ahead.scale(0.52)).add(0, 1.55, 0);
        puffed += speed;
        boolean chuff = puffed > 0.8f || stands && level.getGameTime() % 16 == 0;
        if (chuff) {
            puffed = 0;
            int puffs = !stands && since < 60 ? 5 : 2;
            for (int i = 0; i < puffs; i++) {
                level.addParticle(ParticleTypes.WHITE_SMOKE, funnel.x + level.random.nextGaussian() * 0.04, funnel.y + i * 0.06, funnel.z + level.random.nextGaussian() * 0.04, 0, 0.06, 0);
            }
        }
        if (stands && level.getGameTime() % 7 == 0) {
            double way = level.random.nextBoolean() ? 1 : -1;
            Vec3 at = engine.position().add(side.scale(way * 0.55)).add(0, 0.3, 0);
            level.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, side.x * way * 0.05, 0.02, side.z * way * 0.05);
        }
    }

    private static void sound(ClientLevel level, Vec3 at, SoundEvent what, float volume, float pitch) {
        level.playLocalSound(at.x, at.y, at.z, what, SoundSource.NEUTRAL, volume, pitch, false);
    }

    // ---- Drawing --------------------------------------------------------------------------------------

    private static final class Cars extends EntityRenderer<RailCarEntity> {
        private Cars(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.6f;
        }

        @Override
        public ResourceLocation getTextureLocation(RailCarEntity car) {
            return TextureAtlas.LOCATION_BLOCKS;
        }

        @Override
        public void render(RailCarEntity car, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            RailLine line = car.line();
            if (line == null) return;
            RailLine.Car now = line.car(car.number(), car.level().getGameTime() + partialTick);
            float rolled = car.rolled - (float) now.speed() * (1 - partialTick);
            VertexConsumer to = StandIn.solid(buffers);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-now.yaw()));
            if (car.railway() == 1) cart(pose, to, rolled, car.tickCount + partialTick, light);
            else if (car.number() == 0) engine(pose, to, rolled, car.level().getBrightness(LightLayer.SKY, BlockPos.containing(car.position().add(0, 1, 0))) < 12, light);
            else wagon(pose, to, rolled, car.number(), light);
            pose.popPose();
            super.render(car, entityYaw, partialTick, pose, buffers, light);
        }
    }

    private static void box(PoseStack pose, VertexConsumer to, Block block, double x0, double y0, double z0, double x1, double y1, double z1, int light) {
        StandIn.box(pose, to, block, x0, y0, z0, x1, y1, z1, light);
    }

    /** The same on both sides of the car, mirrored over its middle. */
    private static void pair(PoseStack pose, VertexConsumer to, Block block, double x0, double y0, double z0, double x1, double y1, double z1, int light) {
        box(pose, to, block, x0, y0, z0, x1, y1, z1, light);
        box(pose, to, block, -x1, y0, z0, -x0, y1, z1, light);
    }

    /** Two wheels on an axle: each two squares across one another, turning about x. */
    private static void axle(PoseStack pose, VertexConsumer to, double z, double radius, float rolled, Block tyre, int light) {
        double r = radius * 0.86;
        for (int side : new int[] {-1, 1}) {
            pose.pushPose();
            pose.translate(side * 0.43, radius, z);
            pose.mulPose(Axis.XP.rotation(rolled / (float) radius));
            for (int turn = 0; turn < 2; turn++) {
                pose.pushPose();
                pose.mulPose(Axis.XP.rotationDegrees(45 * turn));
                box(pose, to, tyre, -0.045, -r, -r, 0.045, r, r, light);
                pose.popPose();
            }
            box(pose, to, Blocks.GOLD_BLOCK, side < 0 ? -0.075 : 0.03, -0.07, -0.07, side < 0 ? -0.03 : 0.075, 0.07, 0.07, light);
            box(pose, to, Blocks.SMOOTH_SANDSTONE, side < 0 ? -0.06 : 0.04, -0.03, -r * 0.9, side < 0 ? -0.04 : 0.06, 0.03, r * 0.9, light);
            pose.popPose();
        }
        box(pose, to, Blocks.POLISHED_BLACKSTONE, -0.4, radius - 0.04, z - 0.04, 0.4, radius + 0.04, z + 0.04, light);
    }

    /** A green boiler with a face, a tall funnel, a brass dome and bell, and a copper cab that is open at the back. */
    private static void engine(PoseStack pose, VertexConsumer to, float rolled, boolean dark, int light) {
        axle(pose, to, 0.4, 0.25, rolled, Blocks.RED_CONCRETE, light);
        axle(pose, to, -0.36, 0.25, rolled, Blocks.RED_CONCRETE, light);
        // The rods, going round with the pins on the wheels.
        float turn = rolled / 0.25f;
        double up = 0.25 + 0.13 * Mth.cos(turn), along = 0.13 * Mth.sin(turn);
        pair(pose, to, Blocks.IRON_BLOCK, 0.49, up - 0.025, -0.38 + along, 0.52, up + 0.025, 0.42 + along, light);
        box(pose, to, Blocks.POLISHED_BLACKSTONE, -0.36, 0.28, -0.76, 0.36, 0.42, 0.72, light);
        box(pose, to, Blocks.RED_CONCRETE, -0.46, 0.24, 0.72, 0.46, 0.38, 0.8, light);
        pair(pose, to, Blocks.GOLD_BLOCK, 0.28, 0.27, 0.8, 0.38, 0.35, 0.84, light);
        // The boiler, rounded by two boxes across one another, with brass bands.
        box(pose, to, Blocks.GREEN_CONCRETE, -0.3, 0.42, -0.06, 0.3, 1.02, 0.66, light);
        box(pose, to, Blocks.GREEN_CONCRETE, -0.37, 0.51, -0.05, 0.37, 0.93, 0.65, light);
        for (double z : new double[] {0.14, 0.46}) {
            box(pose, to, Blocks.GOLD_BLOCK, -0.385, 0.5, z, 0.385, 0.94, z + 0.04, light);
            box(pose, to, Blocks.GOLD_BLOCK, -0.315, 0.41, z, 0.315, 1.035, z + 0.04, light);
        }
        // The smokebox and on it the face, two eyes and a line like theirs.
        box(pose, to, Blocks.POLISHED_BLACKSTONE, -0.33, 0.44, 0.66, 0.33, 1.0, 0.72, light);
        box(pose, to, Blocks.SMOOTH_SANDSTONE, -0.26, 0.5, 0.72, 0.26, 0.94, 0.74, light);
        pair(pose, to, Blocks.BLACK_CONCRETE, 0.08, 0.74, 0.74, 0.16, 0.85, 0.755, light);
        box(pose, to, Blocks.BLACK_CONCRETE, -0.13, 0.6, 0.74, 0.13, 0.64, 0.755, light);
        // Funnel with a brass lip, dome, bell and lamp.
        box(pose, to, Blocks.POLISHED_BLACKSTONE, -0.09, 1.02, 0.43, 0.09, 1.38, 0.61, light);
        box(pose, to, Blocks.GOLD_BLOCK, -0.14, 1.38, 0.38, 0.14, 1.48, 0.66, light);
        box(pose, to, Blocks.BLACK_CONCRETE, -0.09, 1.48, 0.43, 0.09, 1.485, 0.61, light);
        box(pose, to, Blocks.GOLD_BLOCK, -0.15, 1.02, 0.1, 0.15, 1.16, 0.36, light);
        box(pose, to, Blocks.GOLD_BLOCK, -0.1, 1.16, 0.15, 0.1, 1.23, 0.31, light);
        pair(pose, to, Blocks.POLISHED_BLACKSTONE, 0.08, 1.02, -0.02, 0.11, 1.2, 0.02, light);
        box(pose, to, Blocks.GOLD_BLOCK, -0.07, 1.04, -0.05, 0.07, 1.15, 0.05, light);
        box(pose, to, Blocks.POLISHED_BLACKSTONE, -0.09, 1.0, 0.66, 0.09, 1.17, 0.74, light);
        box(pose, to, dark ? Blocks.GLOWSTONE : Blocks.GLASS, -0.06, 1.03, 0.74, 0.06, 1.14, 0.76, dark ? LightTexture.FULL_BRIGHT : light);
        // The cab: floor, front with two windows, low sides with a step, posts and a roof.
        box(pose, to, Blocks.SPRUCE_PLANKS, -0.42, 0.36, -0.8, 0.42, 0.42, -0.06, light);
        box(pose, to, Blocks.WAXED_CUT_COPPER, -0.46, 0.42, -0.08, 0.46, 1.04, -0.02, light);
        pair(pose, to, Blocks.WAXED_CUT_COPPER, 0.38, 1.04, -0.08, 0.46, 1.78, -0.02, light);
        box(pose, to, Blocks.WAXED_CUT_COPPER, -0.46, 1.66, -0.08, 0.46, 1.78, -0.02, light);
        pair(pose, to, Blocks.WAXED_CUT_COPPER, 0.42, 0.42, -0.76, 0.48, 0.82, -0.08, light);
        pair(pose, to, Blocks.GOLD_BLOCK, 0.41, 0.82, -0.76, 0.49, 0.86, -0.08, light);
        pair(pose, to, Blocks.GOLD_BLOCK, 0.43, 0.86, -0.76, 0.47, 1.78, -0.72, light);
        pair(pose, to, Blocks.POLISHED_BLACKSTONE, 0.4, 0.16, -0.62, 0.5, 0.2, -0.36, light);
        box(pose, to, Blocks.WAXED_CUT_COPPER, -0.52, 1.78, -0.82, 0.52, 1.85, 0.04, light);
        box(pose, to, Blocks.WAXED_OXIDIZED_CUT_COPPER, -0.42, 1.85, -0.74, 0.42, 1.9, -0.04, light);
        coupling(pose, to, -0.95, -0.8, light);
    }

    private static void coupling(PoseStack pose, VertexConsumer to, double z0, double z1, int light) {
        box(pose, to, Blocks.IRON_BLOCK, -0.05, 0.3, z0, 0.05, 0.36, z1, light);
    }

    /** Two benches one behind the other, a brass rail round them, in red, cream or teal. */
    private static void wagon(PoseStack pose, VertexConsumer to, float rolled, int number, int light) {
        Block paint = switch ((number - 1) % 3) {
            case 0 -> Blocks.RED_CONCRETE;
            case 1 -> Blocks.SMOOTH_SANDSTONE;
            default -> Blocks.WAXED_OXIDIZED_CUT_COPPER;
        };
        Block trim = paint == Blocks.SMOOTH_SANDSTONE ? Blocks.RED_CONCRETE : Blocks.SMOOTH_SANDSTONE;
        axle(pose, to, 0.45, 0.18, rolled, Blocks.POLISHED_BLACKSTONE, light);
        axle(pose, to, -0.45, 0.18, rolled, Blocks.POLISHED_BLACKSTONE, light);
        box(pose, to, Blocks.POLISHED_BLACKSTONE, -0.38, 0.2, -0.68, 0.38, 0.3, 0.68, light);
        box(pose, to, Blocks.SPRUCE_PLANKS, -0.46, 0.3, -0.7, 0.46, 0.34, 0.7, light);
        pair(pose, to, paint, 0.42, 0.34, -0.7, 0.5, 0.64, 0.7, light);
        for (double z : new double[] {-0.7, 0.62}) box(pose, to, paint, -0.42, 0.34, z, 0.42, 0.64, z + 0.08, light);
        pair(pose, to, trim, 0.41, 0.64, -0.71, 0.51, 0.69, 0.71, light);
        pair(pose, to, trim, 0.49, 0.44, -0.5, 0.515, 0.54, 0.5, light);
        for (double z : new double[] {-0.68, -0.02, 0.64}) pair(pose, to, Blocks.GOLD_BLOCK, 0.44, 0.69, z, 0.48, 0.88, z + 0.04, light);
        pair(pose, to, Blocks.GOLD_BLOCK, 0.44, 0.88, -0.7, 0.48, 0.91, 0.7, light);
        for (double z : new double[] {-0.71, 0.67}) box(pose, to, Blocks.GOLD_BLOCK, -0.44, 0.69, z, 0.44, 0.73, z + 0.04, light);
        benches(pose, to, light);
        coupling(pose, to, 0.7, 0.95, light);
        coupling(pose, to, -0.95, -0.7, light);
    }

    /** At the seats of {@link PlaySpots#seat}, their tops 0.4 over the rails. */
    private static void benches(PoseStack pose, VertexConsumer to, int light) {
        for (double at : new double[] {0.32, -0.38}) {
            box(pose, to, Blocks.STRIPPED_SPRUCE_WOOD, -0.38, 0.34, at - 0.18, 0.38, 0.36, at + 0.18, light);
            box(pose, to, at > 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL, -0.36, 0.36, at - 0.16, 0.36, 0.4, at + 0.16, light);
            box(pose, to, Blocks.STRIPPED_SPRUCE_WOOD, -0.38, 0.4, at - 0.24, 0.38, 0.72, at - 0.18, light);
        }
    }

    /** A mine cart somebody put cushions in, with a pump lever in the middle and a flag on a stick. */
    private static void cart(PoseStack pose, VertexConsumer to, float rolled, float age, int light) {
        axle(pose, to, 0.42, 0.18, rolled, Blocks.POLISHED_BLACKSTONE, light);
        axle(pose, to, -0.42, 0.18, rolled, Blocks.POLISHED_BLACKSTONE, light);
        box(pose, to, Blocks.DEEPSLATE_TILES, -0.4, 0.22, -0.68, 0.4, 0.34, 0.68, light);
        pair(pose, to, Blocks.IRON_BLOCK, 0.42, 0.34, -0.7, 0.5, 0.64, 0.7, light);
        for (double z : new double[] {-0.7, 0.62}) box(pose, to, Blocks.IRON_BLOCK, -0.42, 0.34, z, 0.42, 0.64, z + 0.08, light);
        pair(pose, to, Blocks.POLISHED_BLACKSTONE, 0.41, 0.6, -0.71, 0.51, 0.67, 0.71, light);
        pair(pose, to, Blocks.GOLD_BLOCK, 0.495, 0.42, -0.5, 0.515, 0.47, -0.45, light);
        pair(pose, to, Blocks.GOLD_BLOCK, 0.495, 0.42, 0.45, 0.515, 0.47, 0.5, light);
        benches(pose, to, light);
        // The pump, which goes up and down with the way.
        box(pose, to, Blocks.STRIPPED_DARK_OAK_WOOD, -0.06, 0.34, -0.06, 0.06, 0.82, 0.0, light);
        pose.pushPose();
        pose.translate(0, 0.82, -0.03);
        pose.mulPose(Axis.XP.rotation(0.4f * Mth.sin(rolled * 2.2f)));
        box(pose, to, Blocks.IRON_BLOCK, -0.03, -0.02, -0.42, 0.03, 0.03, 0.42, light);
        for (double z : new double[] {-0.46, 0.4}) box(pose, to, Blocks.RED_CONCRETE, -0.16, -0.03, z, 0.16, 0.04, z + 0.06, light);
        pose.popPose();
        // The flag, fluttering.
        box(pose, to, Blocks.STRIPPED_SPRUCE_WOOD, 0.34, 0.64, -0.64, 0.38, 1.6, -0.6, light);
        for (int i = 0; i < 3; i++) {
            double wave = 0.03 * i * Mth.sin(age * 0.3f - i);
            box(pose, to, i == 1 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL, 0.35 + wave, 1.3 + i * 0.01, -0.64 - 0.14 * (i + 1), 0.37 + wave, 1.58 - i * 0.03, -0.64 - 0.14 * i, light);
        }
        box(pose, to, Blocks.GOLD_BLOCK, 0.33, 1.6, -0.65, 0.39, 1.66, -0.59, light);
    }
}
