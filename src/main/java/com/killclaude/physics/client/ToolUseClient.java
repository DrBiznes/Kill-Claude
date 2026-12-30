package com.killclaude.physics.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.client.KcRenderTypes;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.ToolHoldPayload;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.ToolFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * Tool Use as it is seen (COMBAT §2.7a): a beam from the tool to what it holds, and a mark at each corner of that, the same four corners its
 * crosshair has. Everybody sees everybody's. The tool's model shuts its jaws while it holds (art/items/tool_use_model.py).
 *
 * <p>It also tells the camera which body the player carries, so that seen from behind the crosshair looks through it at what is thrown at.
 */
public final class ToolUseClient {
    private ToolUseClient() {}

    /** Who holds what, by the holder's entity id. */
    private static final Map<Integer, ToolHoldPayload> HOLDS = new HashMap<>();
    private static @Nullable ClientLevel in;

    private static final int R = ToolFx.TEAL >> 16 & 0xFF, G = ToolFx.TEAL >> 8 & 0xFF, B = ToolFx.TEAL & 0xFF;
    private static final int PIECES = 12;
    private static final double MAX_DISTANCE = 64;
    /** Half widths: the beam's core and its glow, a corner mark's line. */
    private static final double CORE = 0.018, GLOW = 0.06, MARK = 0.022;
    /** How much of an edge a corner mark covers, and how far outside the body it stands. */
    private static final double LEG = 0.3, OUT = 0.06;

    public static void init(IEventBus modBus) {
        KcNetwork.onToolHold = payload -> Minecraft.getInstance().execute(() -> {
            if (payload.held()) HOLDS.put(payload.holder(), payload);
            else HOLDS.remove(payload.holder());
        });
        NeoForge.EVENT_BUS.addListener(ToolUseClient::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> HOLDS.clear());
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(PhysicsModule.TOOL_USE.get(), KcIds.id("holding"),
                (stack, level, holder, seed) -> holder != null && HOLDS.containsKey(holder.getId()) && holder.getMainHandItem() == stack ? 1 : 0)));
        // Held out in both hands while it holds something, so that the beam is seen to come from it.
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) -> event.registerItem(
                new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                    @Override
                    public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(LivingEntity holder, net.minecraft.world.InteractionHand hand, net.minecraft.world.item.ItemStack stack) {
                        return hand == net.minecraft.world.InteractionHand.MAIN_HAND && holding(holder) ? net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD : null;
                    }
                }, PhysicsModule.TOOL_USE.get()));
        com.killclaude.camera.client.CameraClient.through(body -> {
            Player me = Minecraft.getInstance().player;
            ToolHoldPayload mine = me == null ? null : HOLDS.get(me.getId());
            return mine != null && mine.body().equals(body);
        });
    }

    /** Whether this one holds something with the tool, as far as this client was told. */
    public static boolean holding(Entity holder) {
        return HOLDS.containsKey(holder.getId());
    }

    private static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null) return;
        if (mc.level != in) {
            in = mc.level;
            HOLDS.clear();
        }
        if (HOLDS.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(KcRenderTypes.GLOW);
        PoseStack.Pose pose = event.getPoseStack().last();
        float time = (mc.level.getGameTime() % 24000 + partial) / 20f;
        for (ToolHoldPayload hold : HOLDS.values()) {
            Vec3 middle = SableBridge.onBody(mc.level, hold.body(), hold.middle(), partial);
            if (middle == null || middle.distanceToSqr(camera) > MAX_DISTANCE * MAX_DISTANCE) continue;
            marks(buffer, pose, mc.level, hold, camera, partial, time);
            if (mc.level.getEntity(hold.holder()) instanceof Player holder) beam(buffer, pose, muzzle(holder, event.getCamera(), partial).subtract(camera), middle.subtract(camera), time);
        }
        buffers.endBatch(KcRenderTypes.GLOW);
    }

    /** From the tool to the body, a little alive, with lights that run home to the tool: it calls. */
    private static void beam(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, float time) {
        Vec3 along = to.subtract(from);
        double length = along.length();
        if (length < 0.2) return;
        Vec3 side = along.cross(Math.abs(along.y) > 0.95 * length ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(along).normalize();
        Vec3 last = from;
        for (int i = 1; i <= PIECES; i++) {
            double t = i / (double) PIECES, bow = Math.sin(Math.PI * t) * Math.min(0.09, length * 0.03);
            Vec3 next = from.add(along.scale(t)).add(side.scale(bow * Math.sin(t * 9 + time * 7))).add(up.scale(bow * Math.cos(t * 7 - time * 5)));
            Vec3 across = next.subtract(last).cross(next);
            if (across.lengthSqr() > 1e-9) {
                across = across.normalize();
                double pulse = Mth.frac(t + time * 1.6);
                boolean lit = pulse > 0.8;
                piece(buffer, pose, last, next, across.scale(lit ? GLOW * 1.5 : GLOW), R, G, B, lit ? 120 : 70);
                piece(buffer, pose, last, next, across.scale(CORE), 220, 255, 250, 235);
            }
            last = next;
        }
    }

    /** Three short lines at each of the body's eight corners, turned as it is. */
    private static void marks(VertexConsumer buffer, PoseStack.Pose pose, ClientLevel level, ToolHoldPayload hold, Vec3 camera, float partial, float time) {
        Vec3 m = hold.middle(), h = hold.half().add(OUT, OUT, OUT);
        int alpha = (int) (170 + 60 * Math.sin(time * 5));
        for (int corner = 0; corner < 8; corner++) {
            double sx = (corner & 1) == 0 ? -1 : 1, sy = (corner & 2) == 0 ? -1 : 1, sz = (corner & 4) == 0 ? -1 : 1;
            Vec3 own = m.add(h.x * sx, h.y * sy, h.z * sz);
            Vec3 at = SableBridge.onBody(level, hold.body(), own, partial);
            if (at == null) return;
            Vec3[] ends = {own.add(-sx * h.x * 2 * LEG, 0, 0), own.add(0, -sy * h.y * 2 * LEG, 0), own.add(0, 0, -sz * h.z * 2 * LEG)};
            for (Vec3 end : ends) {
                Vec3 to = SableBridge.onBody(level, hold.body(), end, partial);
                if (to == null) continue;
                Vec3 a = at.subtract(camera), b = to.subtract(camera), across = b.subtract(a).cross(a);
                if (across.lengthSqr() < 1e-9) continue;
                piece(buffer, pose, a, b, across.normalize().scale(MARK), R, G, B, alpha);
            }
        }
    }

    private static void piece(VertexConsumer buffer, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 side, int red, int green, int blue, int alpha) {
        KcRenderTypes.quad(buffer, pose,
                (float) (a.x - side.x), (float) (a.y - side.y), (float) (a.z - side.z), (float) (a.x + side.x), (float) (a.y + side.y), (float) (a.z + side.z),
                (float) (b.x + side.x), (float) (b.y + side.y), (float) (b.z + side.z), (float) (b.x - side.x), (float) (b.y - side.y), (float) (b.z - side.z),
                red, green, blue, alpha);
    }

    /** Where the tool's jaws are: in front of the hand that holds it. As the Hookshot's chain finds its muzzle (items/client/HookRenderer). */
    private static Vec3 muzzle(Player owner, Camera camera, float partial) {
        double right = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Minecraft mc = Minecraft.getInstance();
        if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 look = new Vec3(camera.getLookVector()), up = new Vec3(camera.getUpVector()), left = new Vec3(camera.getLeftVector());
            return camera.getPosition().add(look.scale(0.7)).add(left.scale(-0.36 * right)).add(up.scale(-0.24));
        }
        // Held out before the chest, the way the head is turned.
        Vec3 forward = owner.getViewVector(partial);
        Vec3 flat = new Vec3(forward.x, 0, forward.z);
        flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x).scale(0.12 * right);
        return owner.getPosition(partial).add(forward.scale(0.8)).add(side).add(0, owner.isCrouching() ? 1.0 : 1.3, 0);
    }
}
