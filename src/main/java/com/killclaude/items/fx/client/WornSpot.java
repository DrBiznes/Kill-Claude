package com.killclaude.items.fx.client;

import com.killclaude.items.Passive;
import com.killclaude.items.worn.Worn;
import com.killclaude.items.worn.WornSpec;
import com.killclaude.items.worn.client.WornClient;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where in the world the model of a worn item is on somebody, from the same placement files the worn layer draws by
 * ({@link WornSpec}), read at run time. The first place of the item counts. Of the pose it knows the body's yaw, the head's
 * turn and crouching; arms and legs are taken at rest.
 */
final class WornSpot {
    private WornSpot() {}

    /** @param out which way is away from the body there, level */
    record At(Vec3 pos, Vec3 out) {}

    /** The middle of what each model draws, in its own block: a model need not be drawn round the middle of it. */
    private static final Map<BakedModel, Vector3f> MIDDLES = new IdentityHashMap<>();

    static void clear() {
        MIDDLES.clear();
    }

    /** @return null if they don't carry it, or it has no model */
    static @Nullable At of(Player player, Passive passive, float partial) {
        List<Integer> counts = Worn.of(player);
        if (!(player instanceof AbstractClientPlayer client) || counts.size() <= passive.ordinal() || counts.get(passive.ordinal()) == 0) return null;
        List<WornClient.Piece> pieces = WornClient.pieces(passive);
        if (pieces.isEmpty()) return null;
        WornClient.Piece piece = pieces.getFirst();
        WornSpec.Place place = piece.place();
        Minecraft mc = Minecraft.getInstance();
        boolean crouch = player.isCrouching();
        float yaw = Mth.rotLerp(partial, client.yBodyRotO, client.yBodyRot);
        Vec3 feet = player.getPosition(partial);

        // The joint the part turns on, in model pixels (y down, -z forward), and how far it is turned.
        float px = 0, py = 0, pz = 0, rx = 0, ry = 0;
        switch (place.bone()) {
            case HEAD -> {
                py = crouch ? 4.2f : 0;
                ry = Mth.wrapDegrees(Mth.rotLerp(partial, client.yHeadRotO, client.yHeadRot) - yaw) * Mth.DEG_TO_RAD;
                rx = player.getViewXRot(partial) * Mth.DEG_TO_RAD;
            }
            case BODY -> {
                py = crouch ? 3.2f : 0;
                rx = crouch ? 0.5f : 0;
            }
            case RIGHT_ARM -> {
                px = -5;
                py = crouch ? 5.2f : 2;
                rx = crouch ? 0.4f : 0;
            }
            case LEFT_ARM -> {
                px = 5;
                py = crouch ? 5.2f : 2;
                rx = crouch ? 0.4f : 0;
            }
            case RIGHT_LEG -> {
                px = -1.9f;
                py = crouch ? 12.2f : 12;
                pz = crouch ? 4 : 0;
            }
            case LEFT_LEG -> {
                px = 1.9f;
                py = crouch ? 12.2f : 12;
                pz = crouch ? 4 : 0;
            }
        }
        // As the renderer and then the worn layer build it up.
        Matrix4f m = new Matrix4f().rotateY((180 - yaw) * Mth.DEG_TO_RAD).scale(-1, -1, 1).scale(0.9375f).translate(0, -1.501f - (crouch ? -0.125f : 0), 0)
                .translate(px / 16, py / 16, pz / 16).rotateZYX(0, ry, rx).scale(-1, -1, 1);
        boolean arm = place.bone() == WornSpec.Bone.RIGHT_ARM || place.bone() == WornSpec.Bone.LEFT_ARM;
        if (arm && client.getSkin().model() == PlayerSkin.Model.SLIM) {
            float inside = place.bone() == WornSpec.Bone.RIGHT_ARM ? -1 / 16f : 1 / 16f;
            m.translate(inside, 0, 0).scale(0.75f, 1, 1).translate(-inside, 0, 0);
        }
        Vector3f at = place.at(), turn = place.turn(), fit = place.scale();
        m.translate(at.x / 16, at.y / 16, at.z / 16)
                .rotate(new Quaternionf().rotationZYX(turn.z * Mth.DEG_TO_RAD, turn.y * Mth.DEG_TO_RAD, turn.x * Mth.DEG_TO_RAD))
                .scale(fit.x, fit.y, fit.z).translate(-0.5f, -0.5f, -0.5f);
        Vector3f local = m.transformPosition(new Vector3f(MIDDLES.computeIfAbsent(mc.getModelManager().getModel(piece.model()), WornSpot::middle)));
        Vec3 pos = feet.add(local.x, local.y, local.z);
        Vec3 out = new Vec3(local.x, 0, local.z);
        out = out.lengthSqr() < 1.0e-4 ? Vec3.directionFromRotation(0, yaw) : out.normalize();

        // Their own eyes can't see their own body: just off the edge of the screen, on the side the item is on.
        if (player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
            Vec3 right = Vec3.directionFromRotation(0, yaw + 90);
            double side = local.x * right.x + local.z * right.z < -0.02 ? -1 : 1;
            Vec3 look = player.getViewVector(partial), across = Vec3.directionFromRotation(0, player.getViewYRot(partial) + 90);
            pos = player.getEyePosition(partial).add(look.scale(0.8)).add(across.scale(side * 1.1)).add(0, -0.45, 0);
            out = across.scale(side);
        }
        return new At(pos, out);
    }

    private static Vector3f middle(BakedModel model) {
        Vector3f low = new Vector3f(Float.MAX_VALUE), high = new Vector3f(-Float.MAX_VALUE);
        RandomSource random = RandomSource.create(0);
        for (int side = -1; side < Direction.values().length; side++) {
            for (BakedQuad quad : model.getQuads(null, side < 0 ? null : Direction.values()[side], random)) {
                int[] v = quad.getVertices();
                for (int i = 0; i + 2 < v.length; i += v.length / 4) {
                    Vector3f p = new Vector3f(Float.intBitsToFloat(v[i]), Float.intBitsToFloat(v[i + 1]), Float.intBitsToFloat(v[i + 2]));
                    low.min(p);
                    high.max(p);
                }
            }
        }
        return low.x > high.x ? new Vector3f(0.5f) : low.add(high).mul(0.5f);
    }
}
