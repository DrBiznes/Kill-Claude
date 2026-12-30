package com.killclaude.items.fx.client;

import com.killclaude.items.Passive;
import com.killclaude.items.worn.Worn;
import com.killclaude.items.worn.WornSpec;
import com.killclaude.items.worn.client.WornClient;
import java.util.ArrayList;
import java.util.HashMap;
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
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where in the world the model of a worn item is on somebody. While the worn layer draws them it says where each piece went
 * ({@link WornClient#watch}), so every pose the model has is followed exactly: swinging limbs, crouching, swimming, gliding,
 * riding. For somebody who wasn't drawn just now (off the screen, or yourself in first person) it is worked out from the
 * placement files with the limbs at rest.
 */
final class WornSpot {
    private WornSpot() {}

    /** @param out which way is away from the body there, level */
    record At(Vec3 pos, Vec3 out) {}

    /** Where a piece was drawn, from its wearer's feet, and when. */
    private record Shot(Vec3 offset, float time) {}

    /** How many ticks a drawn place stays good. */
    private static final float FRESH = 2;

    /** The middle of what each model draws, in its own block: a model need not be drawn round the middle of it. */
    private static final Map<BakedModel, Vector3f> MIDDLES = new IdentityHashMap<>();
    /** By entity id, then by passive and piece. */
    private static final Map<Integer, Map<Integer, Shot>> DRAWN = new HashMap<>();
    /** Whether the world is being drawn: a player on a screen (the inventory) is in the screen's own space. */
    private static boolean inWorld;

    static void init() {
        WornClient.watch(WornSpot::saw);
        // From the start of a frame until the world's entities are drawn; what comes after is screens.
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> inWorld = true);
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) inWorld = false;
        });
    }

    static void clear() {
        MIDDLES.clear();
        DRAWN.clear();
    }

    private static void saw(AbstractClientPlayer player, int passive, int piece, Matrix4f pose, float partial) {
        Minecraft mc = Minecraft.getInstance();
        List<WornClient.Piece> pieces = WornClient.pieces(Passive.values()[passive]);
        if (!inWorld || mc.level == null || piece >= pieces.size()) return;
        // The world is drawn from the camera, with its axes: the pose is all there is between the model and the world.
        Vector3f local = pose.transformPosition(new Vector3f(middleOf(pieces.get(piece))));
        Vec3 offset = mc.gameRenderer.getMainCamera().getPosition().add(local.x, local.y, local.z).subtract(player.getPosition(partial));
        // Somebody far from their own entity is a picture of them somewhere else.
        if (offset.lengthSqr() > 9) return;
        DRAWN.computeIfAbsent(player.getId(), id -> new HashMap<>()).put(passive << 3 | piece, new Shot(offset, mc.level.getGameTime() + partial));
    }

    /** @return null if they don't carry it, or it has no model. The first place of an item that is worn in several. */
    static @Nullable At of(Player player, Passive passive, float partial) {
        List<At> all = all(player, passive, partial);
        return all.isEmpty() ? null : all.getFirst();
    }

    /** Every place the item is worn at on them; for yourself in first person, one. */
    static List<At> all(Player player, Passive passive, float partial) {
        List<Integer> counts = Worn.of(player);
        if (!(player instanceof AbstractClientPlayer client) || counts.size() <= passive.ordinal() || counts.get(passive.ordinal()) == 0) return List.of();
        List<WornClient.Piece> pieces = WornClient.pieces(passive);
        Minecraft mc = Minecraft.getInstance();
        Vec3 feet = player.getPosition(partial);
        float yaw = Mth.rotLerp(partial, client.yBodyRotO, client.yBodyRot);
        boolean own = player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        float now = mc.level == null ? 0 : mc.level.getGameTime() + partial;
        Map<Integer, Shot> drawn = DRAWN.getOrDefault(player.getId(), Map.of());
        List<At> out = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            WornSpec.Place place = pieces.get(i).place();
            if (counts.get(passive.ordinal()) < place.copies()) continue;
            Shot shot = drawn.get(passive.ordinal() << 3 | i);
            Vec3 offset = !own && shot != null && Math.abs(now - shot.time()) <= FRESH ? shot.offset() : atRest(client, pieces.get(i), yaw, partial);
            Vec3 pos = feet.add(offset);
            Vec3 away = new Vec3(offset.x, 0, offset.z);
            away = away.lengthSqr() < 1.0e-4 ? Vec3.directionFromRotation(0, yaw) : away.normalize();
            // Their own eyes can't see their own body: just off the edge of the screen, on the side the item is on.
            if (own) {
                Vec3 right = Vec3.directionFromRotation(0, yaw + 90);
                double side = offset.x * right.x + offset.z * right.z < -0.02 ? -1 : 1;
                Vec3 look = player.getViewVector(partial), across = Vec3.directionFromRotation(0, player.getViewYRot(partial) + 90);
                out.add(new At(player.getEyePosition(partial).add(look.scale(0.8)).add(across.scale(side * 1.1)).add(0, -0.45, 0), across.scale(side)));
                break;
            }
            out.add(new At(pos, away));
        }
        return out;
    }

    /** From their feet to the piece, as the renderer and then the worn layer would build it up with the limbs at rest. */
    private static Vec3 atRest(AbstractClientPlayer client, WornClient.Piece piece, float yaw, float partial) {
        WornSpec.Place place = piece.place();
        boolean crouch = client.isCrouching();
        // The joint the part turns on, in model pixels (y down, -z forward), and how far it is turned.
        float px = 0, py = 0, pz = 0, rx = 0, ry = 0;
        switch (place.bone()) {
            case HEAD -> {
                py = crouch ? 4.2f : 0;
                ry = Mth.wrapDegrees(Mth.rotLerp(partial, client.yHeadRotO, client.yHeadRot) - yaw) * Mth.DEG_TO_RAD;
                rx = client.getViewXRot(partial) * Mth.DEG_TO_RAD;
            }
            case BODY -> {
                py = crouch ? 3.2f : 0;
                rx = crouch ? 0.5f : 0;
            }
            case RIGHT_ARM, LEFT_ARM -> {
                px = place.bone() == WornSpec.Bone.RIGHT_ARM ? -5 : 5;
                py = crouch ? 5.2f : 2;
                rx = crouch ? 0.4f : 0;
            }
            case RIGHT_LEG, LEFT_LEG -> {
                px = place.bone() == WornSpec.Bone.RIGHT_LEG ? -1.9f : 1.9f;
                py = crouch ? 12.2f : 12;
                pz = crouch ? 4 : 0;
            }
        }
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
        Vector3f local = m.transformPosition(new Vector3f(middleOf(piece)));
        return new Vec3(local.x, local.y, local.z);
    }

    private static Vector3f middleOf(WornClient.Piece piece) {
        return MIDDLES.computeIfAbsent(Minecraft.getInstance().getModelManager().getModel(piece.model()), WornSpot::middle);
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
