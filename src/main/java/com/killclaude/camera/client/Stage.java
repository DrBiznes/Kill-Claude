package com.killclaude.camera.client;

import com.killclaude.camera.Filmed;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** What a boss's film is shot around: where it comes in, how big it is, and where the player stood when it began. */
final class Stage {
    final Entity boss;
    /** Where it comes in, and the player's eyes when the film began. Neither moves with them, so the pictures stand still. */
    final Vec3 spot, stood;
    /** The floor the player stands on. */
    private final double ground;
    /** As low as the camera goes over a floor: lower, and the check for walls finds the floor. */
    private static final double LOW = ShoulderView.ROOM + 0.12;
    /** As it is drawn, which is often much more than the box it is hit in: how far above its feet it begins, how tall and how wide. */
    final double base, high, wide;
    /** The distance from which all of it is in the picture. */
    final double size;
    /** The way from it to the player, flat, in radians. */
    final double line;
    /** How far off the player stood, or as good as anywhere for a boss that is filmed from one side only. */
    private final double far;
    /** 1 or -1: every shot is mirrored when a wall is in the way on its own side. */
    double hand = 1;

    Stage(Entity boss, Entity player) {
        this.boss = boss;
        this.spot = boss.position();
        this.stood = player.getEyePosition();
        this.ground = player.getY();
        double[] drawn = drawn(boss);
        this.base = drawn[0];
        this.high = drawn[1];
        this.wide = drawn[2];
        this.size = Math.max(4.5, high * 1.45 + wide * 0.6);
        Vec3 only = boss instanceof Filmed filmed ? filmed.filmedFrom() : null, to = only != null ? only.scale(40) : player.position().subtract(spot);
        this.far = Math.sqrt(to.horizontalDistanceSqr());
        this.line = to.horizontalDistanceSqr() < 0.01 ? 0 : Math.atan2(to.z, to.x);
    }

    /** Where a shot's distances are measured from, and what must be free up to the camera. */
    Vec3 origin(Key key) {
        return key.party() ? stood : spot.add(0, base + high * 0.55, 0);
    }

    /** Where the key puts the camera when nothing is in the way. */
    Vec3 place(Key key) {
        if (key.party()) {
            double x = Math.cos(line), z = Math.sin(line);
            return stood.add(x * key.away() - z * key.side() * hand, Math.max(key.up(), ground - stood.y + LOW), z * key.away() + x * key.side() * hand);
        }
        // Never inside it, unless the camera is above it.
        double a = line + Math.toRadians(key.side() * hand), away = key.up() > 1.2 ? size * key.away() : Math.max(size * key.away(), wide * 0.5 + 2.2);
        // Between it and the player, the camera stays in front of the player.
        if (Math.abs(key.side()) < 50) away = Math.min(away, Math.max(wide * 0.5 + 2.2, far - 1.5));
        return spot.add(Math.cos(a) * away, Math.max(LOW, base + high * key.up()), Math.sin(a) * away);
    }

    /** A point of it, by its height: 0 its feet, 1 the top of its head. It is followed if it moves. */
    Vec3 target(double look, float partialTick) {
        return boss.getPosition(partialTick).add(0, base + high * look, 0);
    }

    /** From its model at rest, in blocks: the lowest point, the height and the width. Its box, if it has no such model. */
    private static double[] drawn(Entity boss) {
        double[] box = {0, boss.getBbHeight(), boss.getBbWidth()};
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(boss) instanceof GeoEntityRenderer<?> renderer)) return box;
        try {
            @SuppressWarnings("unchecked")
            GeoModel<GeoAnimatable> model = (GeoModel<GeoAnimatable>) renderer.getGeoModel();
            // Low, high, and the farthest from its axis.
            double[] ends = {Double.MAX_VALUE, -Double.MAX_VALUE, 0};
            for (GeoBone bone : model.getBakedModel(model.getModelResource((GeoAnimatable) boss)).topLevelBones()) measure(bone, ends);
            double high = ends[1] - Math.max(0, ends[0]);
            if (high < 0.3 || high > 48 || ends[2] > 24) return box;
            // A model may carry things that reach far out, such as a tower or wings: those don't make it a bigger boss.
            return new double[] {Math.max(0, ends[0]), Mth.clamp(high, box[1] - Math.max(0, ends[0]), box[1] * 1.4), Mth.clamp(ends[2] * 2, box[2], box[2] * 1.7)};
        } catch (RuntimeException e) {
            return box;
        }
    }

    private static void measure(GeoBone bone, double[] ends) {
        for (GeoCube cube : bone.getCubes()) {
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) continue;
                for (GeoVertex vertex : quad.vertices()) {
                    ends[0] = Math.min(ends[0], vertex.position().y());
                    ends[1] = Math.max(ends[1], vertex.position().y());
                    ends[2] = Math.max(ends[2], Math.max(Math.abs(vertex.position().x()), Math.abs(vertex.position().z())));
                }
            }
        }
        for (GeoBone child : bone.getChildBones()) measure(child, ends);
    }
}
