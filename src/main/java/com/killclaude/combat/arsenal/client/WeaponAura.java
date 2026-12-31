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
 * The magic you can see on a weapon while it is held: a glow along the blade, tongues of light that run up it, and motes that leave it. For Rare and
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
     * @param width how far the glow reaches from the middle of the blade, in the model's pixels
     * @param motes how they move, {@code count} of them at once
     * @param blade the middle of the blade from its foot to its tip, in the model's pixels
     */
    public record Look(int edge, int body, int core, float width, Motes motes, int count, Vector3f... blade) {}

    private static final Map<Item, Look> LOOKS = new HashMap<>();
    /** Whose blade burns brighter, until which of their ticks. */
    private static final Map<Integer, Integer> FLARED = new HashMap<>();
    private static final RenderType ALPHA = type("alpha", RenderStateShard.TRANSLUCENT_TRANSPARENCY), ADD = type("add", RenderStateShard.LIGHTNING_TRANSPARENCY);

    private static RenderType type(String name, RenderStateShard.TransparencyStateShard blend) {
        return RenderType.create("killclaude_aura_" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(blend)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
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

    /** One blade, one frame. Everything turns to face the eye, which is where this space has its zero before the pose. */
    private static final class Drawing {
        final Look look;
        final Matrix4f pose;
        final Vector3f eye;
        final float now, width, strength;
        VertexConsumer into;

        Drawing(Look look, Matrix4f pose, float now, float width, float strength) {
            this.look = look;
            this.pose = pose;
            this.eye = new Matrix4f(pose).invert().transformPosition(new Vector3f());
            this.now = now;
            this.width = width;
            this.strength = strength;
        }

        void all(MultiBufferSource buffers, boolean bright) {
            into = buffers.getBuffer(ALPHA);
            glow(look.edge, width, 0.55f * strength, false);
            motes(look.body, 0.62f, 0.9f * strength);
            into = buffers.getBuffer(ADD);
            glow(look.body, width * 0.8f, 0.5f * strength, true);
            glow(look.core, width * 0.35f, (bright ? 0.75f : 0.4f) * strength, false);
            motes(look.core, 0.36f, strength);
        }

        /** @param tongues whether its outline runs up the blade in waves */
        void glow(int rgb, float wide, float alpha, boolean tongues) {
            int n = 18;
            for (int i = 0; i < n; i++) {
                float t0 = i / (float) n, t1 = (i + 1) / (float) n;
                Vector3f a = at(t0), b = at(t1), side = side(a, b);
                float w0 = wide * taper(t0) * (tongues ? tongue(t0) : 1), w1 = wide * taper(t1) * (tongues ? tongue(t1) : 1);
                for (int s = -1; s <= 1; s += 2) {
                    vertex(a, rgb, alpha);
                    vertex(b, rgb, alpha);
                    vertex(new Vector3f(side).mul(s * w1).add(b), rgb, 0);
                    vertex(new Vector3f(side).mul(s * w0).add(a), rgb, 0);
                }
            }
        }

        private float tongue(float t) {
            return 1 + 0.45f * Mth.sin(t * 17 - now * 0.42f) * Mth.sin(t * 7 - now * 0.19f + 1);
        }

        /** Thin where the guard is, full, and gone a little beyond the tip. */
        private static float taper(float t) {
            return Math.min(1, 0.35f + t * 5) * Math.min(1, 0.25f + (1 - t) * 4);
        }

        void motes(int rgb, float half, float alpha) {
            for (int i = 0; i < look.count; i++) {
                float life = 26 + i * 7 % 13, clock = now / life + i * 0.37f, t = clock - Mth.floor(clock);
                int round = Mth.floor(clock);
                float up = hash(i * 31 + round * 17), sway = hash(i * 13 + round * 7) * 2 - 1;
                Vector3f from = at(up), out = switch (look.motes) {
                    case RISE -> new Vector3f(sway * 2.5f, 5 * t + 2, 3.5f + sway);
                    case DRIP -> new Vector3f(sway * 1.5f, -2, -6);
                    case GATHER -> new Vector3f(sway * 7, 3 * sway, (hash(i + round * 3) * 2 - 1) * 7);
                };
                Vector3f p = from.add(out.mul(look.motes == Motes.GATHER ? 1 - t : t));
                Vector3f away = new Vector3f(p).sub(eye);
                if (away.lengthSquared() < 1) continue;
                Vector3f x = away.cross(new Vector3f(0, 1, 0), new Vector3f()).normalize(), y = x.cross(away, new Vector3f()).normalize();
                float size = half * (1 - t * 0.5f), shown = alpha * Math.min(1, Math.min(t, 1 - t) * 5);
                x.mul(size);
                y.mul(size);
                vertex(new Vector3f(p).sub(x), rgb, shown);
                vertex(new Vector3f(p).sub(y), rgb, shown);
                vertex(new Vector3f(p).add(x), rgb, shown);
                vertex(new Vector3f(p).add(y), rgb, shown);
            }
        }

        private Vector3f at(float t) {
            float along = Mth.clamp(t, 0, 1) * (look.blade.length - 1);
            int i = Math.min((int) along, look.blade.length - 2);
            return new Vector3f(look.blade[i]).lerp(look.blade[i + 1], along - i);
        }

        private Vector3f side(Vector3f a, Vector3f b) {
            Vector3f side = new Vector3f(b).sub(a).cross(new Vector3f(a).sub(eye));
            return side.lengthSquared() < 1e-6 ? side.set(0, 0, 1) : side.normalize();
        }

        private static float hash(int n) {
            float s = Mth.sin(n * 12.9898f) * 43758.547f;
            return s - Mth.floor(s);
        }

        private void vertex(Vector3f p, int rgb, float alpha) {
            into.addVertex(pose, p.x, p.y, p.z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, Math.round(Mth.clamp(alpha, 0, 1) * 255));
        }
    }
}
