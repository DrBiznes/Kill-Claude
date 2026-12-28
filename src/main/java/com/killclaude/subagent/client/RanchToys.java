package com.killclaude.subagent.client;

import com.killclaude.physics.toys.ToysModule;
import com.killclaude.rooms.content.hub.HubRanch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

/** The ball, the seesaw and the barrel of the ranch. They are in the player's own game only, like those who play with them. */
final class RanchToys {
    private static final double RUN = 0.22;
    /** The seesaw's axle over the ground, and how far its plank tips, in radians. */
    private static final double AXLE = 0.56, TIPS = 0.2;
    private static final double BALL_SIZE = 0.36, BARREL_SIZE = 0.5, BARREL_SPEED = 0.05;

    private Vec3 ball = Vec3.ZERO, ballWas = Vec3.ZERO, ballGoes = Vec3.ZERO;
    private Quaternionf ballTurn = new Quaternionf(), ballTurned = new Quaternionf();
    private final List<RanchPet> chasing = new ArrayList<>();
    private int kickAt;

    /** On its left (low x) and right end. */
    private final RanchPet[] ends = new RanchPet[2];
    private double tip, tipWas, tipGoes;
    /** How high each is over its end of the plank, and how fast. */
    private final double[] air = new double[2], airGoes = new double[2];
    private int seesawFor;

    private RanchPet roller;
    private double along, alongWas;
    private int rollerWay = 1, rollerFor;
    private int age;

    void reset() {
        chasing.clear();
        ends[0] = ends[1] = roller = null;
        ball = ballWas = RanchLife.world(HubRanch.BALL).add(0, BALL_SIZE, 0);
        ballGoes = Vec3.ZERO;
        tip = tipWas = TIPS;
        tipGoes = 0;
        along = alongWas = 0;
    }

    /** Whoever hears of a free toy may go there. {@code free} have nothing else to do. */
    void invite(List<RanchPet> free, int all) {
        if (ends[0] == null && ends[1] == null && free.size() >= 2) {
            for (int i = 0; i < 2; i++) {
                ends[i] = free.removeFirst();
                ends[i].doing = RanchPet.Doing.SEESAW;
            }
            seesawFor = 700;
        } else if (roller == null && !free.isEmpty()) {
            roller = free.removeFirst();
            roller.doing = RanchPet.Doing.BARREL;
            rollerFor = 600;
        } else if (chasing.size() < Math.min(3, all / 3) && !free.isEmpty()) {
            RanchPet pet = free.removeFirst();
            pet.doing = RanchPet.Doing.BALL;
            pet.rest = 400;
            chasing.add(pet);
        }
    }

    void leave(RanchPet pet) {
        chasing.remove(pet);
        for (int i = 0; i < 2; i++) {
            if (ends[i] != pet) continue;
            // Alone it is no fun.
            RanchPet other = ends[1 - i];
            ends[0] = ends[1] = null;
            if (other != null) off(other, RanchLife.world(HubRanch.SEESAW).add(i == 0 ? HubRanch.SEESAW_HALF : -HubRanch.SEESAW_HALF, 0, 1));
        }
        if (roller == pet) roller = null;
        off(pet, null);
    }

    private static void off(RanchPet pet, Vec3 to) {
        if (pet.seated && to != null) pet.setPos(to);
        pet.seated = false;
        pet.stop();
        pet.doing = RanchPet.Doing.ROAM;
        pet.rest = 20;
    }

    void tick(ClientLevel level, LocalPlayer player, Collection<RanchPet> home) {
        age++;
        roll(level, player);
        seesaw(level, player);
        barrel();
    }

    // ---- The ball ------------------------------------------------------------------------------------

    private void roll(ClientLevel level, LocalPlayer player) {
        RandomSource random = level.random;
        ballWas = ball;
        ballTurned = new Quaternionf(ballTurn);
        double floor = RanchLife.world(HubRanch.MIDDLE).y + BALL_SIZE;
        // You kick it by walking into it, harder when you run.
        Vec3 away = ball.subtract(player.position().add(0, BALL_SIZE, 0));
        Vec3 step = player.position().subtract(player.xo, player.yo, player.zo);
        if (away.horizontalDistance() < 0.75 && Math.abs(away.y) < 1.4 && age > kickAt) {
            kick(level, away.multiply(1, 0, 1).normalize().scale(0.3).add(step.multiply(1.6, 0, 1.6)), 0.2 + step.horizontalDistance() * 0.6);
        }
        for (RanchPet pet : List.copyOf(chasing)) {
            if (--pet.rest <= 0) {
                leave(pet);
                continue;
            }
            if (pet.from(ball) > 0.8) {
                pet.go(ball, RUN);
            } else if (age > kickAt && pet.onGround()) {
                double a = Math.toRadians(random.nextInt(70) - 35);
                Vec3 on = ball.subtract(pet.position()).multiply(1, 0, 1).normalize().yRot((float) a);
                pet.hop(0.25);
                kick(level, on.scale(0.2 + random.nextDouble() * 0.16), 0.2 + random.nextDouble() * 0.16);
            }
        }
        boolean lies = ball.y <= floor + 0.001 && Math.abs(ballGoes.y) < 0.06;
        ballGoes = lies ? new Vec3(ballGoes.x * 0.94, 0, ballGoes.z * 0.94) : new Vec3(ballGoes.x * 0.985, ballGoes.y - 0.04, ballGoes.z * 0.985);
        ball = ball.add(ballGoes);
        if (ball.y < floor) {
            if (ballGoes.y < -0.12) thud(level, ball, 1.5f);
            ball = new Vec3(ball.x, floor, ball.z);
            ballGoes = new Vec3(ballGoes.x, -ballGoes.y * 0.55, ballGoes.z);
        }
        inside();
        Vec3 went = ball.subtract(ballWas).multiply(1, 0, 1);
        double far = went.length();
        if (far > 0.001) ballTurn = new Quaternionf().rotateAxis((float) (far / BALL_SIZE), (float) (went.z / far), 0, (float) (-went.x / far)).mul(ballTurn);
    }

    /** Off the fence and off whatever stands in the meadow. */
    private void inside() {
        Vec3 middle = RanchLife.world(HubRanch.MIDDLE), out = ball.subtract(middle).multiply(1, 0, 1);
        double far = out.length(), most = HubRanch.RUN + 1;
        if (far > most) {
            Vec3 way = out.scale(1 / far);
            ball = new Vec3(middle.x + way.x * most, ball.y, middle.z + way.z * most);
            bounce(way);
        }
        Vec3 origin = RanchLife.world(Vec3.ZERO);
        for (AABB taken : RanchFinds.taken()) {
            AABB box = taken.move(origin);
            if (ball.x <= box.minX || ball.x >= box.maxX || ball.z <= box.minZ || ball.z >= box.maxZ) continue;
            // Out by the nearest side.
            double west = ball.x - box.minX, east = box.maxX - ball.x, north = ball.z - box.minZ, south = box.maxZ - ball.z, least = Math.min(Math.min(west, east), Math.min(north, south));
            if (least == west || least == east) {
                ball = new Vec3(least == west ? box.minX : box.maxX, ball.y, ball.z);
                bounce(new Vec3(least == west ? 1 : -1, 0, 0));
            } else {
                ball = new Vec3(ball.x, ball.y, least == north ? box.minZ : box.maxZ);
                bounce(new Vec3(0, 0, least == north ? 1 : -1));
            }
        }
    }

    /** @param wall the way into it */
    private void bounce(Vec3 wall) {
        double in = ballGoes.dot(wall);
        if (in > 0) ballGoes = ballGoes.subtract(wall.scale(in * 1.6));
    }

    private void kick(ClientLevel level, Vec3 way, double up) {
        double most = Math.min(1, 0.7 / Math.max(way.length(), 0.01));
        ballGoes = new Vec3(way.x * most, Math.min(up, 0.55), way.z * most);
        kickAt = age + 8;
        thud(level, ball, 1.2f);
    }

    private static void thud(ClientLevel level, Vec3 at, float pitch) {
        level.playLocalSound(at.x, at.y, at.z, SoundEvents.WOOL_HIT, SoundSource.NEUTRAL, 0.7f, pitch, false);
    }

    // ---- The seesaw ----------------------------------------------------------------------------------

    /** Where one stands on that end of the plank. */
    private Vec3 end(int i, double at) {
        double side = i == 0 ? -1 : 1;
        // Positive is with the right end down.
        return RanchLife.world(HubRanch.SEESAW).add(side * Math.cos(at) * (HubRanch.SEESAW_HALF - 0.35), AXLE + 0.06 - side * Math.sin(at) * HubRanch.SEESAW_HALF, 0);
    }

    private void seesaw(ClientLevel level, LocalPlayer player) {
        tipWas = tip;
        boolean both = ends[0] != null && ends[1] != null && ends[0].seated && ends[1].seated;
        for (int i = 0; i < 2; i++) {
            RanchPet pet = ends[i];
            if (pet == null || pet.seated) continue;
            Vec3 to = end(i, 0);
            if (pet.from(to) > 0.7) pet.go(to, RUN);
            else {
                pet.stop();
                pet.seated = true;
                air[i] = airGoes[i] = 0;
            }
        }
        // Whoever really stands on it is heavier than any of them.
        int stands = -1;
        for (int i = 0; i < 2; i++) {
            Vec3 at = end(i, tip);
            if (Math.abs(player.getX() - at.x) < 0.9 && Math.abs(player.getZ() - at.z) < 0.8 && player.getY() - at.y < 0.6 && player.getY() > at.y - 1) stands = i;
        }
        double to = stands >= 0 ? (stands == 0 ? -TIPS : TIPS) : both ? Math.sin(age * 0.09) * TIPS : ends[0] != null && ends[0].seated ? -TIPS : ends[1] != null && ends[1].seated ? TIPS : tip < 0 ? -TIPS : TIPS;
        double before = tip;
        tip += Mth.clamp(to - tip, -0.1, 0.1) * (stands >= 0 ? 1 : 0.6);
        double turned = tip - before;
        if (stands >= 0 && Math.abs(turned) > 0.05) level.playLocalSound(end(stands, tip).x, player.getY(), player.getZ(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.8f, 0.8f, false);
        for (int i = 0; i < 2; i++) {
            RanchPet pet = ends[i];
            if (pet == null || !pet.seated) continue;
            // Up it goes when somebody big gets on at the other end.
            if (stands == 1 - i && Math.abs(turned) > 0.05 && air[i] == 0) {
                airGoes[i] = 0.62;
                pet.puff();
            }
            air[i] = Math.max(0, air[i] + airGoes[i]);
            airGoes[i] = air[i] > 0 ? airGoes[i] - 0.05 : 0;
            pet.setPos(end(i, tip).add(0, air[i], 0));
            pet.setYRot(i == 0 ? -90 : 90);
        }
        if (both && --seesawFor <= 0) leave(ends[0]);
    }

    // ---- The barrel ----------------------------------------------------------------------------------

    private Vec3 barrelAt(double at) {
        return RanchLife.world(HubRanch.BARREL).add(0, BARREL_SIZE, at);
    }

    private void barrel() {
        alongWas = along;
        if (roller == null) return;
        Vec3 beside = barrelAt(along).add(0, -BARREL_SIZE, 0);
        if (!roller.seated) {
            if (roller.from(beside) > 0.9) {
                roller.go(beside, RUN);
                return;
            }
            roller.stop();
            roller.seated = true;
        }
        along += rollerWay * BARREL_SPEED;
        if (Math.abs(along) >= HubRanch.BARREL_HALF) rollerWay = along > 0 ? -1 : 1;
        // Running on top it looks where it came from.
        roller.setPos(barrelAt(along).add(0, BARREL_SIZE, 0));
        roller.setYRot(rollerWay > 0 ? 180 : 0);
        if (--rollerFor > 0) return;
        RanchPet done = roller;
        roller = null;
        off(done, beside.add(1.1, 0, 0));
    }

    // ---- Drawing -------------------------------------------------------------------------------------

    void render(RenderLevelStageEvent event, ClientLevel level) {
        Vec3 camera = event.getCamera().getPosition();
        float part = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();

        pose.pushPose();
        Vec3 at = ballWas.lerp(ball, part).subtract(camera);
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(ball));
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Quaternionf(ballTurned).slerp(ballTurn, part));
        // As round as blocks get.
        double l = BALL_SIZE * 2, m = l * 0.72, s = l * 0.44;
        box(pose, buffers, Blocks.ORANGE_WOOL, l, s, s, light);
        box(pose, buffers, Blocks.WHITE_WOOL, s, l, s, light);
        box(pose, buffers, Blocks.ORANGE_WOOL, s, s, l, light);
        box(pose, buffers, Blocks.WHITE_WOOL, l * 0.9, m * 0.9, m * 0.9, light);
        box(pose, buffers, Blocks.ORANGE_WOOL, m * 0.9, l * 0.9, m * 0.9, light);
        box(pose, buffers, Blocks.WHITE_WOOL, m * 0.9, m * 0.9, l * 0.9, light);
        pose.popPose();

        pose.pushPose();
        Vec3 axle = RanchLife.world(HubRanch.SEESAW).add(0, AXLE, 0);
        at = axle.subtract(camera);
        light = LevelRenderer.getLightColor(level, BlockPos.containing(axle).above());
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.ZP.rotation((float) -Mth.lerp(part, tipWas, tip)));
        box(pose, buffers, Blocks.OAK_PLANKS, HubRanch.SEESAW_HALF * 2, 0.12, 0.8, light);
        for (int side : new int[] {-1, 1}) {
            pose.pushPose();
            pose.translate(side * (HubRanch.SEESAW_HALF - 0.8), 0.16, 0);
            box(pose, buffers, side < 0 ? Blocks.RED_TERRACOTTA : Blocks.YELLOW_TERRACOTTA, 0.1, 0.24, 0.8, light);
            pose.popPose();
        }
        pose.popPose();

        pose.pushPose();
        double z = Mth.lerp(part, alongWas, along);
        at = barrelAt(z).subtract(camera);
        light = LevelRenderer.getLightColor(level, BlockPos.containing(barrelAt(along)));
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.XP.rotation((float) (z / BARREL_SIZE)));
        pose.translate(-0.5, -0.5, -0.5);
        block(pose, buffers, ToysModule.BARREL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), light);
        pose.popPose();
        buffers.endBatch(Sheets.solidBlockSheet());
        buffers.endBatch(Sheets.cutoutBlockSheet());
    }

    /** A block squeezed to this size, round the middle. */
    static void box(PoseStack pose, MultiBufferSource buffers, net.minecraft.world.level.block.Block block, double x, double y, double z, int light) {
        pose.pushPose();
        pose.scale((float) x, (float) y, (float) z);
        pose.translate(-0.5, -0.5, -0.5);
        block(pose, buffers, block.defaultBlockState(), light);
        pose.popPose();
    }

    private static void block(PoseStack pose, MultiBufferSource buffers, BlockState state, int light) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
    }
}
