package com.killclaude.subagent.client;

import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Prop;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

/** Draws what the pets at home play and work with. */
final class RanchProps extends EntityRenderer<Prop> {
    /** How many bones {@code load_1} and so on a model has at most. */
    private static final int LOADS = 3;

    private final ItemRenderer items;
    private final Map<Prop, Drawn> models = new WeakHashMap<>();

    RanchProps(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(Prop prop) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    /** In its holder's hands as that one is drawn in this frame, or null. */
    private static @Nullable Vec3 held(Prop prop, float part) {
        HomePet pet = prop.holder();
        if (pet == null) return null;
        Vector3f hold = prop.hold();
        return pet.getPosition(part).add(Vec3.directionFromRotation(0, Mth.rotLerp(part, pet.yBodyRotO, pet.yBodyRot)).scale(hold.x)).add(0, hold.y, 0);
    }

    @Override
    public Vec3 getRenderOffset(Prop prop, float part) {
        Vec3 held = held(prop, part);
        return held == null ? super.getRenderOffset(prop, part) : held.subtract(prop.getPosition(part));
    }

    @Override
    public void render(Prop prop, float yaw, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        Vector3f turn = prop.turned(part), size = prop.sized(part);
        HomePet pet = prop.holder();
        if (pet != null) turn.y = Mth.rotLerp(part, pet.yBodyRotO, pet.yBodyRot) + prop.hold().z;
        if (!prop.model().isEmpty()) {
            model(prop, turn, size, part, pose, buffers, light);
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-turn.y));
        pose.mulPose(Axis.XP.rotationDegrees(turn.x));
        pose.mulPose(Axis.ZP.rotationDegrees(turn.z));
        pose.scale(size.x, size.y, size.z);
        if (!prop.block().isAir()) {
            pose.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(prop.block(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        } else if (!prop.item().isEmpty()) items.renderStatic(prop.item(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, prop.level(), prop.getId());
        pose.popPose();
    }

    /** One of ours, with its place in its animations and what it did last. */
    private static final class Drawn {
        private final String name;
        private final RanchModel model;
        private String played = "";
        private @Nullable GeoBone tip;

        private Drawn(String name) {
            this.name = name;
            // What a Subagent turns into or brings has a picture for each skin: subagent_saw/clay.
            int skin = name.indexOf('/');
            model = skin < 0 ? new RanchModel(name) : new RanchModel(name.substring(0, skin), "subagent/" + name.substring("subagent_".length()), 0);
        }
    }

    private void model(Prop prop, Vector3f turn, Vector3f size, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        Drawn drawn = models.compute(prop, (key, old) -> old == null || !old.name.equals(prop.model()) ? new Drawn(prop.model()) : old);
        drawn.model.loop(prop.loop());
        if (!drawn.played.equals(prop.play())) {
            drawn.played = prop.play();
            drawn.model.play(drawn.played.substring(drawn.played.indexOf(':') + 1));
        }
        String load = prop.load();
        drawn.model.bones(bones -> {
            if (!load.isEmpty()) for (int i = 1; i <= LOADS; i++) bones.show("load_" + i, load.equals("load_" + i));
            drawn.tip = bones.get("tip");
            if (drawn.tip != null) drawn.tip.setTrackingMatrices(true);
        });
        // The model's front is -Z, an entity's is +Z.
        Matrix4f stands = new Matrix4f().rotateY((float) Math.toRadians(-turn.y)).rotateX((float) Math.toRadians(turn.x)).rotateZ((float) Math.toRadians(turn.z)).rotateY((float) Math.PI).scale(size.x, size.y, size.z);
        pose.pushPose();
        pose.mulPose(stands);
        drawn.model.draw(pose, buffers, light, part);
        pose.popPose();
        Vector3f line = prop.line();
        if (line == null || drawn.tip == null) return;
        // It ends at a place in the world, wherever the hands are drawn.
        Vec3 held = held(prop, part);
        if (held != null) line = new Vector3f(line).add(prop.position().subtract(held).toVector3f());
        // Where the bone hangs on: its matrix alone gives where the model's foot would be if it belonged to that bone.
        GeoBone bone = drawn.tip;
        Vector3f tip = bone.getModelSpaceMatrix().transformPosition(new Vector3f(bone.getPivotX(), bone.getPivotY(), bone.getPivotZ()).div(16));
        line(stands.transformPosition(tip), line, pose, buffers);
    }

    /** Hangs through a little. */
    private static void line(Vector3f from, Vector3f to, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        PoseStack.Pose at = pose.last();
        Vector3f last = from;
        for (int i = 1; i <= 8; i++) {
            float share = i / 8f;
            Vector3f next = new Vector3f(from).lerp(to, share).sub(0, 0.3f * share * (1 - share), 0), way = new Vector3f(next).sub(last).normalize();
            lines.addVertex(at, last.x, last.y, last.z).setColor(0xFFEDE6D6).setNormal(at, way.x, way.y, way.z);
            lines.addVertex(at, next.x, next.y, next.z).setColor(0xFFEDE6D6).setNormal(at, way.x, way.y, way.z);
            last = next;
        }
    }
}
