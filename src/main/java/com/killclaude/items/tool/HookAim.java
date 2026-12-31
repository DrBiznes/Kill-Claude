package com.killclaude.items.tool;

import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the Hookshot would take hold of from where a player looks. What the crosshair is on wins;
 * otherwise the closest thing to it inside a small cone. The client draws its mark from this and the
 * server fires at it, so the mark never lies.
 */
public final class HookAim {
    private HookAim() {}

    /** Degrees off the crosshair an anchor is still caught. */
    private static final double ANCHOR_CONE = 9;
    static final double ENEMY_CONE = 5;
    /** Close up, a miss of this many blocks still catches, however wide the angle. */
    private static final double NEAR_MISS = 1.0;
    /** Rays round the crosshair, for loose bodies. */
    private static final double[] RINGS = {2.5, 5};
    private static final int RAYS = 8;
    /** An anchor this many degrees further from the crosshair than a crate still wins. */
    private static final double BODY_HANDICAP = 4;

    public enum Kind { ANCHOR, BODY, HEAVY_ENEMY, LIGHT_ENEMY }

    /**
     * @param grip where the hook bites, in raw block coordinates (on a physics body, its plot)
     * @param pos  the block it bites; meaningless for an enemy
     */
    public record Target(Kind kind, @Nullable LivingEntity entity, BlockPos pos, Direction face, Vec3 grip) {
        /** Where that is in the world now. */
        public Vec3 point(Level level) {
            return entity != null ? middle(entity) : SableBridge.toWorld(level, grip);
        }
    }

    public static boolean isLight(LivingEntity entity) {
        if (entity instanceof HookTarget target) return target.comesToYou();
        return entity instanceof KcEnemy enemy && enemy.isLaunchable();
    }

    private static Vec3 middle(LivingEntity entity) {
        return entity instanceof HookTarget target ? target.aimPoint() : entity.getBoundingBox().getCenter();
    }

    private static boolean hookable(Player player, Entity entity) {
        // A handle is there for the hook alone: weapons pass it by.
        if (entity instanceof HookTarget target && entity instanceof PlayerAlly) return target.canHook(player);
        return KitTargeting.isValidTarget(player, entity) && !(entity instanceof HookTarget target && !target.canHook(player));
    }

    /** @param anchors from {@link #anchorsNear}; the client keeps the list between ticks */
    public static @Nullable Target find(Player player, List<BlockPos> anchors) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Target direct = cast(player, eye, look, true);
        if (direct != null && direct.kind != Kind.BODY) return direct;

        Target best = direct;
        double bestScore = direct == null ? Double.MAX_VALUE : BODY_HANDICAP;
        for (BlockPos pos : anchors) {
            Vec3 centre = centre(level, pos);
            double angle = angle(eye, look, centre);
            if (angle >= bestScore || angle > cone(ANCHOR_CONE, eye, centre)) continue;
            Target seen = see(player, eye, pos, HookMotion.RANGE);
            if (seen == null) continue;
            best = seen;
            bestScore = angle;
        }
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(HookMotion.RANGE),
                e -> hookable(player, e))) {
            Vec3 centre = middle(enemy);
            double angle = angle(eye, look, centre);
            if (angle >= bestScore || angle > cone(coneOf(enemy), eye, centre) || centre.distanceTo(eye) > HookMotion.RANGE) continue;
            if (clip(player, eye, centre).getType() != HitResult.Type.MISS) continue;
            best = enemy(enemy);
            bestScore = angle;
        }
        Vec3 side = look.cross(Math.abs(look.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(look);
        for (double ring : RINGS) {
            if (ring >= bestScore) break;
            double spread = Math.tan(Math.toRadians(ring));
            for (int i = 0; i < RAYS; i++) {
                double turn = i * 2 * Math.PI / RAYS;
                Target seen = cast(player, eye, look.add(side.scale(Math.cos(turn) * spread)).add(up.scale(Math.sin(turn) * spread)).normalize(), false);
                if (seen == null) continue;
                double score = ring + (seen.kind == Kind.BODY ? BODY_HANDICAP : 0);
                if (score >= bestScore) continue;
                best = seen;
                bestScore = score;
            }
        }
        return best;
    }

    /**
     * Seen from behind (docs/CAMERA.md §3), the crosshair is the middle of the picture, and the player's look is turned onto what it is on. With the
     * crosshair beside an anchor and on nothing near, that look passes the anchor at another angle than the picture shows. This is where the look
     * should go instead: onto the anchor or enemy nearest the camera's line, by the cones of {@link #find}, if the player's eyes can see it. Then
     * {@link #find}, here and on the server, takes what is nearest the crosshair as the player sees it.
     *
     * @param camera   where the camera is, and {@code way} the way it looks
     * @param on       the block the camera's line ends on, if it does
     * @param somebody whether it ends on somebody: then the look stays there
     */
    public static @Nullable Vec3 lookFor(Player player, List<BlockPos> anchors, Vec3 camera, Vec3 way, @Nullable BlockPos on, boolean somebody) {
        if (somebody) return null;
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        double bestScore = Double.MAX_VALUE;
        if (on != null) {
            if (level.getBlockState(on).is(HookshotItem.ANCHORS)) return null;
            if (HookLoose.comes(level, SableBridge.bodyAt(level, on))) bestScore = BODY_HANDICAP;
        }
        Vec3 best = null;
        for (BlockPos pos : anchors) {
            Vec3 centre = centre(level, pos);
            double angle = angle(camera, way, centre);
            if (angle >= bestScore || angle > cone(ANCHOR_CONE, camera, centre)) continue;
            Target seen = see(player, eye, pos, HookMotion.RANGE);
            if (seen == null) continue;
            // Just inside the side the eyes see, so that their line ends on this block.
            best = SableBridge.toWorld(level, Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(seen.face().getNormal()).scale(0.45)));
            bestScore = angle;
        }
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(HookMotion.RANGE), e -> hookable(player, e))) {
            Vec3 centre = middle(enemy);
            double angle = angle(camera, way, centre);
            if (angle >= bestScore || angle > cone(coneOf(enemy), camera, centre) || centre.distanceTo(eye) > HookMotion.RANGE) continue;
            if (clip(player, eye, centre).getType() != HitResult.Type.MISS) continue;
            best = centre;
            bestScore = angle;
        }
        return best;
    }

    /** The middle of a block in the world now, also of one on a physics body. */
    public static Vec3 centre(Level level, BlockPos pos) {
        return SableBridge.toWorld(level, Vec3.atCenterOf(pos));
    }

    /** Every anchor block within {@code radius}, skipping chunk sections that hold none. Those on physics bodies come in plot coordinates. */
    public static List<BlockPos> anchorsNear(Level level, Vec3 centre, double radius) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos min = BlockPos.containing(centre.subtract(radius, radius, radius)), max = BlockPos.containing(centre.add(radius, radius, radius));
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int cy = Math.max(min.getY() >> 4, chunk.getMinSection()); cy <= Math.min(max.getY() >> 4, chunk.getMaxSection() - 1); cy++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(cy));
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(HookshotItem.ANCHORS))) continue;
                    for (int i = 0; i < 4096; i++) {
                        int x = i & 15, y = i >> 8, z = i >> 4 & 15;
                        if (!section.getBlockState(x, y, z).is(HookshotItem.ANCHORS)) continue;
                        BlockPos pos = new BlockPos((cx << 4) + x, (cy << 4) + y, (cz << 4) + z);
                        if (Vec3.atCenterOf(pos).distanceTo(centre) <= radius) found.add(pos);
                    }
                }
            }
        }
        for (BlockPos pos : SableBridge.blocksOfBodies(level, AABB.ofSize(centre, 2 * radius, 2 * radius, 2 * radius), state -> state.is(HookshotItem.ANCHORS))) {
            if (centre(level, pos).distanceTo(centre) <= radius) found.add(pos);
        }
        return found;
    }

    /** The anchor at {@code pos} if any side of it can be seen from {@code eye} within {@code range}. */
    public static @Nullable Target see(Player player, Vec3 eye, BlockPos pos, double range) {
        Level level = player.level();
        Vec3 centre = centre(level, pos);
        if (!level.getBlockState(pos).is(HookshotItem.ANCHORS) || centre.distanceTo(eye) > range + 1) return null;
        BlockHitResult hit = clip(player, eye, centre);
        if (hit.getType() == HitResult.Type.MISS || !hit.getBlockPos().equals(pos)) {
            hit = null;
            for (Direction side : Direction.values()) {
                Vec3 out = SableBridge.toWorldDirection(level, Vec3.atCenterOf(pos), Vec3.atLowerCornerOf(side.getNormal()));
                Vec3 middle = centre.add(out.scale(0.5));
                if (eye.subtract(middle).dot(out) <= 0) continue;
                BlockHitResult through = clip(player, eye, middle.subtract(out.scale(0.05)));
                if (through.getType() == HitResult.Type.MISS || !through.getBlockPos().equals(pos)) continue;
                hit = through;
                break;
            }
        }
        return hit == null || SableBridge.toWorld(level, hit.getLocation()).distanceTo(eye) > range ? null : anchor(pos, hit.getDirection());
    }

    public static double angle(Vec3 eye, Vec3 look, Vec3 at) {
        return Math.toDegrees(Math.acos(Math.clamp(at.subtract(eye).normalize().dot(look), -1, 1)));
    }

    /** One ray. Plain blocks stop it and count as nothing. */
    private static @Nullable Target cast(Player player, Vec3 eye, Vec3 direction, boolean enemies) {
        Level level = player.level();
        Vec3 end = eye.add(direction.scale(HookMotion.RANGE));
        BlockHitResult hit = clip(player, eye, end);
        boolean solid = hit.getType() != HitResult.Type.MISS;
        Vec3 at = solid ? SableBridge.toWorld(level, hit.getLocation()) : end;
        if (enemies) {
            EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, player, eye, at,
                    new AABB(eye, at).inflate(1), e -> hookable(player, e), 0.3f);
            if (entity != null && entity.getEntity() instanceof LivingEntity target) return enemy(target);
        }
        if (!solid) return null;
        if (level.getBlockState(hit.getBlockPos()).is(HookshotItem.ANCHORS)) return anchor(hit.getBlockPos(), hit.getDirection());
        // Only a small loose thing can be caught anywhere on it. A platform, a door or a swing needs an anchor.
        return !HookLoose.comes(level, SableBridge.bodyAt(level, hit.getBlockPos())) ? null : new Target(Kind.BODY, null, hit.getBlockPos(), hit.getDirection(), hit.getLocation());
    }

    /** An anchor's grip is the middle of the side that was hit. */
    private static Target anchor(BlockPos pos, Direction face) {
        return new Target(Kind.ANCHOR, null, pos, face, Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5)));
    }

    private static Target enemy(LivingEntity entity) {
        return new Target(isLight(entity) ? Kind.LIGHT_ENEMY : Kind.HEAVY_ENEMY, entity, entity.blockPosition(), Direction.UP, Vec3.ZERO);
    }

    private static double coneOf(LivingEntity enemy) {
        return enemy instanceof HookTarget target ? target.cone() : ENEMY_CONE;
    }

    private static double cone(double degrees, Vec3 eye, Vec3 at) {
        return Math.max(degrees, Math.toDegrees(Math.atan2(NEAR_MISS, at.distanceTo(eye))));
    }

    private static BlockHitResult clip(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }
}
