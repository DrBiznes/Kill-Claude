package com.killclaude.combat.arsenal.client;

import com.killclaude.motion.client.MotionClient;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The magic you can see on a weapon while it is held: hard pixels that flicker along the blade in waves, and motes that leave it. For Rare and
 * Legendary weapons. A weapon gets one by a line in {@link #init}: its colours, where its blade is in its model, and how its motes move. It is drawn
 * in the model's own space, so it goes with every swing, for everybody who sees the player; in your own hand it is thinner and fainter.
 */
public final class WeaponAura {
    private WeaponAura() {}

    /** How the motes leave the blade: up off its back, down off its edge, or in on it. */
    public enum Motes { RISE, DRIP, GATHER }

    /**
     * @param edge  the dark colour of the rim, which shows on a bright wall
     * @param body  the colour one remembers
     * @param core  nearly white
     * @param width how far the pixels reach from the middle of the blade, in the model's pixels
     * @param motes how they move, {@code count} of them at once
     * @param hug   how far the model itself reaches from that middle, so that the pixels are not buried in a thick one
     * @param blade the middle of the blade from its foot to its tip, in the model's pixels
     */
    public record Look(int edge, int body, int core, float width, Motes motes, int count, float hug, Vector3f... blade) {
        /** A thin blade. */
        public Look(int edge, int body, int core, float width, Motes motes, int count, Vector3f... blade) {
            this(edge, body, core, width, motes, count, THIN, blade);
        }
    }

    private static final float THIN = 1.5f;

    private static final Map<Item, Look> LOOKS = new HashMap<>();
    /** Whose blade burns brighter, until which of their ticks. */
    private static final Map<Integer, Integer> FLARED = new HashMap<>();
    private static final RenderType SOLID = type("solid", RenderStateShard.NO_TRANSPARENCY);

    private static RenderType type(String name, RenderStateShard.TransparencyStateShard blend) {
        return RenderType.create("killclaude_aura_" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(blend)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                        .createCompositeState(false));
    }

    public static void add(Supplier<? extends Item> weapon, Look look) {
        LOOKS.put(weapon.get(), look);
    }

    /** This player's blade burns brighter for so long, 0 to stop. */
    public static void flare(int player, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(player) instanceof AbstractClientPlayer holder) || ticks <= 0) FLARED.remove(player);
        else FLARED.put(player, holder.tickCount + ticks);
    }

    static void reset() {
        FLARED.clear();
    }

    /** In your own hand, before the weapon itself. */
    static void onHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        ItemStack stack = event.getItemStack();
        Look look = LOOKS.get(stack.getItem());
        if (look == null || player == null || event.getHand() != InteractionHand.MAIN_HAND) return;
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        MeleeHandClient.mainHand(pose, player, stack, event.getPartialTick(), event.getEquipProgress());
        draw(look, stack, left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, left, pose, event.getMultiBufferSource(),
                player, event.getPartialTick(), 0.6f);
        pose.popPose();
    }

    /** On everybody one sees, and on oneself from behind. */
    static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float age, float yaw, float pitch) {
            ItemStack stack = player.getMainHandItem();
            Look look = LOOKS.get(stack.getItem());
            if (look == null || player.isInvisible()) return;
            HumanoidArm arm = player.getMainArm();
            boolean left = arm == HumanoidArm.LEFT;
            pose.pushPose();
            getParentModel().translateToHand(arm, pose);
            // As vanilla's ItemInHandLayer holds it.
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate((left ? -1 : 1) / 16f, 0.125f, -0.625f);
            MotionClient.tipItem(player, arm, pose);
            draw(look, stack, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffers, player, partialTick, 1);
            pose.popPose();
        }
    }

    private static void draw(Look look, ItemStack stack, ItemDisplayContext where, boolean left, PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                             float partial, float strength) {
        Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, 0).applyTransform(where, pose, left);
        pose.translate(-0.5f, -0.5f, -0.5f);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Integer flared = FLARED.get(player.getId());
        boolean bright = flared != null && player.tickCount < flared && player.tickCount > flared - 400;
        float width = look.width * (bright ? 1.7f : 1) * (0.55f + strength * 0.45f);
        new Drawing(look, pose.last().pose(), player.tickCount + partial, width, bright ? Math.min(1, strength * 1.4f) : strength).all(buffers, bright);
    }

    /**
     * One blade, one frame: whole pixels of the model's own size, hard and flat, hugging the blade on both sides and flickering in
     * steps, and single pixels that leave it (docs/MAGIC.md §4). Nothing see-through and no glow. In your own hand there are fewer.
     */
    private static final class Drawing {
        final Look look;
        final Matrix4f pose;
        final float now, width, strength;
        VertexConsumer into;

        Drawing(Look look, Matrix4f pose, float now, float width, float strength) {
            this.look = look;
            this.pose = pose;
            this.now = now;
            this.width = width;
            this.strength = strength;
        }

        void all(MultiBufferSource buffers, boolean bright) {
            into = buffers.getBuffer(SOLID);
            float length = 0;
            for (int i = 1; i < look.blade.length; i++) length += look.blade[i].distance(look.blade[i - 1]);
            int steps = Math.max(4, Math.round(length / 1.5f));
            int beat = Mth.floor(now / 2.5f);
            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps;
                Vector3f a = at(t), ahead = at(Math.min(1, t + 0.05f)).sub(at(Math.max(0, t - 0.05f)));
                Vector3f side = new Vector3f(0, -ahead.z, ahead.y);
                if (side.lengthSquared() < 1e-6f) side.set(0, 0, 1);
                side.normalize();
                for (int s = -1; s <= 1; s += 2) {
                    // Waves run up the blade: how far out this pixel of its outline stands just now.
                    float wave = Mth.sin(i * 0.9f - beat * 1.3f + s) * 0.5f + 0.5f, chance = hash(i * 7 + s * 3 + beat * 31);
                    if (chance > (bright ? 0.95f : 0.35f + 0.45f * strength)) continue;
                    float out = look.hug + Math.round(width * 0.6f * wave);
                    int rgb = out <= look.hug + 0.5f ? look.core : chance < 0.3f ? look.body : look.edge;
                    pixel(new Vector3f(side).mul(s * out).add(a), 0.5f, rgb);
                    if (bright && wave > 0.6f) pixel(new Vector3f(side).mul(s * (out + 1.5f)).add(a), 0.5f, look.edge);
                }
            }
            int count = Math.max(2, Math.round(look.count * strength * (bright ? 1.8f : 1)));
            for (int i = 0; i < count; i++) {
                float life = 26 + i * 7 % 13, clock = now / life + i * 0.37f, t = clock - Mth.floor(clock);
                int round = Mth.floor(clock);
                float up = hash(i * 31 + round * 17), sway = hash(i * 13 + round * 7) * 2 - 1;
                Vector3f from = at(up), out = switch (look.motes) {
                    case RISE -> new Vector3f(sway * 2.5f, 5 * t + 2, look.hug + 2 + sway);
                    case DRIP -> new Vector3f(sway * 1.5f, -2, -6);
                    case GATHER -> new Vector3f(sway * 7, 3 * sway, (hash(i + round * 3) * 2 - 1) * (look.hug + 5.5f));
                };
                Vector3f p = from.add(out.mul(look.motes == Motes.GATHER ? 1 - t : t));
                pixel(p, t < 0.5f ? 0.6f : 0.4f, t < 0.35f ? look.core : look.body);
            }
        }

        private Vector3f at(float t) {
            float along = Mth.clamp(t, 0, 1) * (look.blade.length - 1);
            int i = Math.min((int) along, look.blade.length - 2);
            return new Vector3f(look.blade[i]).lerp(look.blade[i + 1], along - i);
        }

        private static float hash(int n) {
            float s = Mth.sin(n * 12.9898f) * 43758.547f;
            return s - Mth.floor(s);
        }

        /** A cube on the model's pixel grid. */
        private void pixel(Vector3f p, float half, int rgb) {
            float x = Math.round(p.x * 2) / 2f, y = Math.round(p.y), z = Math.round(p.z);
            float x0 = x - half, x1 = x + half, y0 = y - half, y1 = y + half, z0 = z - half, z1 = z + half;
            face(rgb, 1, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
            face(rgb, 0.6f, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
            face(rgb, 0.85f, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
            face(rgb, 0.85f, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
            face(rgb, 0.72f, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
            face(rgb, 0.72f, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        }

        private void face(int rgb, float shade, float... v) {
            for (int i = 0; i < 12; i += 3) {
                into.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor((int) ((rgb >> 16 & 255) * shade), (int) ((rgb >> 8 & 255) * shade), (int) ((rgb & 255) * shade), 255);
            }
        }
    }
}
