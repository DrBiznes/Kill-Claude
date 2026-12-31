package com.killclaude.combat.gun.own.beamsearch.client;

import com.killclaude.combat.gun.own.beamsearch.BeamSearch;
import com.killclaude.combat.gun.own.beamsearch.BeamSearchTuning;
import com.killclaude.combat.gun.own.beamsearch.BeamShot;
import com.killclaude.combat.gun.own.client.GunDraw;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Beam Search's light: a white core in a rose shell, from the prism to the first thing in its shooter's line of sight, with a glint at both ends. It is worked out
 * here, each frame, from where the shooter looks now, so it never lags behind the hand. The longer it searches, the fatter it gets, and two strands wind round it.
 * What it hurts is the server's business.
 */
final class BeamRenderer extends EntityRenderer<BeamShot> {
    /** Ticks until it is as wide as it gets. */
    private static final float BUILD = 40;

    private static final ResourceLocation CORE = GunDraw.texture(BeamSearch.GUN, "core"), BEAM = GunDraw.texture(BeamSearch.GUN, "beam"),
            FLARE = GunDraw.texture(BeamSearch.GUN, "flare");

    BeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(BeamShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BeamShot shot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(shot.shooterId()) instanceof LivingEntity shooter)) return;
        Vec3 eye = shooter.getEyePosition(partial), look = shooter.getViewVector(partial), far = eye.add(look.scale(BeamSearchTuning.BEAM_RANGE));
        HitResult wall = mc.level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? far : wall.getLocation();
        double nearest = end.distanceToSqr(eye);
        for (Entity e : mc.level.getEntities(shooter, new AABB(eye, end).inflate(1), e -> e instanceof LivingEntity && !(e instanceof Player) && e.isAlive())) {
            Vec3 met = e.getBoundingBox().inflate(BeamSearchTuning.BEAM_WIDE).clip(eye, end).orElse(null);
            if (met != null && met.distanceToSqr(eye) < nearest) {
                nearest = met.distanceToSqr(eye);
                end = met;
            }
        }
        // Out of the gun, not out of the eye: lower right in one's own view, at the hand for everybody else.
        boolean own = shooter == mc.player && mc.options.getCameraType().isFirstPerson();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(look);
        Vec3 muzzle = eye.add(look.scale(own ? 0.9 : 1)).add(side.scale(own ? 0.26 : 0.35)).add(up.scale(own ? -0.2 : -0.35));
        Vec3 origin = shot.getPosition(partial);
        Vec3 from = muzzle.subtract(origin), to = end.subtract(origin);
        Camera camera = entityRenderDispatcher.camera;
        Vec3 viewer = camera.getPosition().subtract(origin);
        float age = shot.tickCount + partial, built = Math.min(1, age / BUILD);
        float length = (float) to.subtract(from).length(), flow = -age * 0.3f;
        float width = (own ? 0.11f : 0.09f) * (1 + 0.7f * built) * (1 + 0.12f * Mth.sin(age * 1.7f));

        // Rose that keeps its colour on a pale floor, light over it, and a white thread in the middle.
        GunDraw.ribbon(pose, GunDraw.solid(buffers, BEAM), from, to, viewer, width, length, flow, 0xD0FFFFFF);
        GunDraw.ribbon(pose, GunDraw.lit(buffers, BEAM), from, to, viewer, width * 1.9f, length * 0.6f, flow * 1.7f, 0x70FF9ADC);
        GunDraw.ribbon(pose, GunDraw.solid(buffers, CORE), from, to, viewer, width * 0.5f, length, flow * 2, 0xFFFFFFFF);
        if (built > 0.25f) strands(pose, buffers, from, to, viewer, look, age, width, built);
        flare(pose, buffers, camera, from, (own ? 0.16f : 0.22f) * (1 + 0.6f * built), age * 9, age);
        flare(pose, buffers, camera, to.subtract(look.scale(0.12)), 0.3f * (1 + 0.5f * built) + 0.05f * Mth.sin(age * 2.7f), -age * 14, age + 2);
    }

    /** Two thin strands that wind round the beam and search it. */
    private static void strands(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, Vec3 viewer, Vec3 look, float age, float width, float built) {
        Vec3 line = to.subtract(from);
        double length = line.length();
        Vec3 along = line.normalize();
        Vec3 a = along.cross(new Vec3(0, 1, 0)).normalize(), b = a.cross(along);
        int steps = Mth.clamp((int) (length * 3), 4, 60), alpha = (int) (230 * Math.min(1, (built - 0.25f) * 2.5f));
        for (int strand = 0; strand < 2; strand++) {
            Vec3 last = from;
            for (int i = 1; i <= steps; i++) {
                double f = i / (double) steps, turn = f * length * 2.2 - age * 0.55 + strand * Math.PI;
                double wide = width * 1.1 * Math.sin(Math.PI * Math.min(1, f * 4) / 2);
                Vec3 at = from.add(line.scale(f)).add(a.scale(Math.cos(turn) * wide)).add(b.scale(Math.sin(turn) * wide));
                GunDraw.ribbon(pose, GunDraw.solid(buffers, CORE), last, at, viewer, width * 0.3f, 0.3f, 0, alpha << 24 | 0xFF9ADC);
                last = at;
            }
        }
    }

    private static void flare(PoseStack pose, MultiBufferSource buffers, Camera camera, Vec3 at, float size, float roll, float age) {
        int frames = GunDraw.frames(FLARE);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        GunDraw.billboard(pose, GunDraw.solid(buffers, FLARE), camera, size, roll, 0xF0FFFFFF, (int) age % frames, frames);
        GunDraw.billboard(pose, GunDraw.lit(buffers, FLARE), camera, size * 1.3f, -roll, 0x60FFFFFF, (int) (age / 2) % frames, frames);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BeamShot shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
