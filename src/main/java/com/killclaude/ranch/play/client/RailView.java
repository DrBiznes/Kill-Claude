package com.killclaude.ranch.play.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.client.RanchModel;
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
import java.util.Map;
import java.util.WeakHashMap;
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
 * The cars of the little railway, drawn with the models of docs/ENEMIES.md §8, and what the line sounds and smokes like. All of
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
        // Before any whistle, which the change of loop would cut off.
        for (var one : level.entitiesForRendering()) if (one instanceof RailCarEntity car) model(car).loop(stands ? "idle" : "move");
        clicks(level, engine, speed);
        if (second > 0 && --second == 0) sound(level, engine.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.35f, 0.8f);
        if (warned > 0) warned--;
        if (mouth > 0) mouth--;
        if (stood && !stands) whistle(level, engine);
        if (!stood && stands) sound(level, engine.position(), SoundEvents.BELL_BLOCK, 0.2f, 1.2f);
        stood = stands;
        if (engine.railway() >= 3 && mouth == 0 && nearsMouth(line, time)) {
            whistle(level, engine);
            mouth = 100;
        }
        if (warned == 0 && !stands && somebodyAhead(level, line, time, speed)) {
            whistle(level, engine);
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
    private static void whistle(ClientLevel level, RailCarEntity engine) {
        if (engine.railway() > 1) model(engine).play("whistle");
        Vec3 at = engine.position();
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
        Vec3 funnel = engine.position().add(ahead.scale(7.5 / 16)).add(0, 25.7 / 16, 0);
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

    /** Each car's own place in its animations. */
    private static final Map<RailCarEntity, RanchModel> MODELS = new WeakHashMap<>();

    private static RanchModel model(RailCarEntity car) {
        return MODELS.computeIfAbsent(car, one -> {
            if (one.railway() == 1) return new RanchModel("ranch_cart", "ranch_cart", 0);
            if (one.number() == 0) return new RanchModel("ranch_engine");
            String paint = switch ((one.number() - 1) % 3) {
                case 0 -> "ranch_car";
                case 1 -> "ranch_car_cream";
                default -> "ranch_car_teal";
            };
            // Not all rattling in step.
            return new RanchModel("ranch_car", paint, one.number() * 7);
        });
    }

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
            // All wheels are half a block across.
            float turned = (car.rolled - (float) now.speed() * (1 - partialTick)) / 0.25f;
            pose.pushPose();
            // The models face -Z.
            pose.mulPose(Axis.YP.rotationDegrees(180 - now.yaw()));
            model(car).bones(bones -> {
                // The nose is at -Z, so a wheel going forwards turns by minus, and the rods go round with its pins.
                bones.turn("wheel_1", -turned, 0, 0);
                bones.turn("wheel_2", -turned, 0, 0);
                bones.move("rods", 0, 2 - 2 * Mth.cos(turned), 2 * Mth.sin(turned));
            }).draw(pose, buffers, light, partialTick);
            // In a tunnel the engine lights a lamp over its face.
            if (car.railway() > 1 && car.number() == 0 && car.level().getBrightness(LightLayer.SKY, BlockPos.containing(car.position().add(0, 1, 0))) < 12) {
                VertexConsumer to = StandIn.solid(buffers);
                StandIn.box(pose, to, Blocks.POLISHED_BLACKSTONE, -0.09, 1.08, -0.78, 0.09, 1.26, -0.68, light);
                StandIn.box(pose, to, Blocks.GLOWSTONE, -0.06, 1.11, -0.8, 0.06, 1.23, -0.78, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
            super.render(car, entityYaw, partialTick, pose, buffers, light);
        }
    }
}
