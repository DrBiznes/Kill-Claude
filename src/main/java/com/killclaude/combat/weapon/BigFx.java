package com.killclaude.combat.weapon;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.world.hub.HubShows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The big effects of the Legendary weapons, for melee and for magic alike (docs/m1b/arsenal.md §4e): rings that run out, pillars,
 * a weapon as big as a house that falls from the sky, lightning that only shows. All of it is light and noise: whoever calls
 * decides what it hurts. Nothing here is saved, and everything ends by itself.
 */
public final class BigFx {
    private BigFx() {}

    /** The dark of a weapon that swallows light. Players stay teal and black: the other colours are the enemies' (COMBAT §1). */
    public static final DustParticleOptions DARK = new DustParticleOptions(new Vector3f(0.03f, 0.04f, 0.07f), 2.2f);
    public static final DustParticleOptions DARK_SMALL = new DustParticleOptions(new Vector3f(0.03f, 0.04f, 0.07f), 1.1f);
    public static final DustParticleOptions TEAL_HUGE = new DustParticleOptions(new Vector3f(0.20f, 1.00f, 0.90f), 3.2f);

    /** A flat ring, one mote about every half block. */
    public static void ring(ServerLevel level, Vec3 middle, double radius, ParticleOptions particle) {
        ring(level, middle, radius, particle, 0);
    }

    /** @param turned in radians, so that a ring drawn again and again seems to turn */
    public static void ring(ServerLevel level, Vec3 middle, double radius, ParticleOptions particle, double turned) {
        int points = (int) Math.clamp(radius * 12, 12, 160);
        for (int i = 0; i < points; i++) {
            double a = turned + i * Math.PI * 2 / points;
            send(level, particle, middle.add(Math.cos(a) * radius, 0, Math.sin(a) * radius));
        }
    }

    /** A ring that runs out from {@code from} to {@code to} blocks over so many ticks, along the floor. */
    public static void shockwave(ServerLevel level, Vec3 middle, double from, double to, int ticks, ParticleOptions particle) {
        ring(level, middle, from, particle);
        DelayedHits.repeat(1, ticks, t -> {
            double r = from + (to - from) * (t + 1) / ticks;
            ring(level, middle, r, particle);
            for (int i = 0; i < 8; i++) crumbs(level, middle.add(Math.cos(i * 0.785 + t) * r, 0, Math.sin(i * 0.785 + t) * r), 5);
            return true;
        });
    }

    /** Spiral arms that wind in on the middle: each call draws them a little closer, {@code part} from 0 (far out) to 1 (there). */
    public static void whirl(ServerLevel level, Vec3 middle, double radius, double part, ParticleOptions particle) {
        for (int arm = 0; arm < 4; arm++) {
            for (int i = 0; i < 14; i++) {
                double f = i / 14.0, r = radius * (1 - part * 0.85) * (1 - f * 0.7), a = arm * Math.PI / 2 + part * 7 + f * 2.4;
                send(level, particle, middle.add(Math.cos(a) * r, f * 0.6, Math.sin(a) * r));
            }
        }
    }

    /** A ball of motes. */
    public static void ball(ServerLevel level, Vec3 middle, double radius, ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            // Evenly over the ball: the golden angle.
            double y = 1 - 2 * (i + 0.5) / count, r = Math.sqrt(1 - y * y), a = i * 2.39996;
            send(level, particle, middle.add(Math.cos(a) * r * radius, y * radius, Math.sin(a) * r * radius));
        }
    }

    /** Straight up from the floor. */
    public static void pillar(ServerLevel level, Vec3 foot, double height, double radius, ParticleOptions particle) {
        for (double y = 0; y <= height; y += 0.5) {
            for (int i = 0; i < 5; i++) send(level, particle, foot.add(Math.cos(i * 1.2566 + y) * radius, y, Math.sin(i * 1.2566 + y) * radius));
        }
    }

    public static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, double every) {
        Vec3 way = to.subtract(from);
        int points = (int) Math.max(1, way.length() / every);
        for (int i = 0; i <= points; i++) send(level, particle, from.add(way.scale(i / (double) points)));
    }

    /** A crescent of light, as wide as {@code wide}, standing across {@code way}. */
    public static void crescent(ServerLevel level, Vec3 middle, Vec3 way, double wide, ParticleOptions particle) {
        Vec3 flat = way.multiply(1, 0, 1).normalize(), side = new Vec3(-flat.z, 0, flat.x);
        for (int i = -8; i <= 8; i++) {
            double f = i / 8.0;
            send(level, particle, middle.add(side.scale(f * wide / 2)).subtract(flat.scale(f * f * wide * 0.3)).add(0, f * 0.25, 0));
        }
    }

    /** The floor jumps: crumbs of whatever it is there. */
    public static void crumbs(ServerLevel level, Vec3 at, int count) {
        BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (!floor.isAir()) KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, floor), at.add(0, 0.2, 0), count, 0.3, 0.15);
    }

    /** Lightning that is only seen and heard: no fire, and it hurts nobody. */
    public static void bolt(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(at);
        bolt.setVisualOnly(true);
        bolt.setSilent(true);
        level.addFreshEntity(bolt);
    }

    /** The floor under a point, at most so far down, or the point itself if there is none. */
    public static Vec3 floor(ServerLevel level, Vec3 at, double down, Entity whose) {
        var hit = level.clip(new ClipContext(at, at.add(0, -down, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, whose));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    // --- a weapon as big as a house -------------------------------------------------------------

    /**
     * The item in the air, {@code size} times as big as on a wall, lit from within. Never saved, and gone after {@code lasts} ticks whatever happens.
     *
     * @param tipDown stands on its head: for a sword that falls point first
     * @param fall    how many ticks a later {@link #move} takes, 1 to 59
     */
    public static Display.ItemDisplay giant(ServerLevel level, ItemStack stack, Vec3 at, float yaw, boolean tipDown, float size, int fall, int lasts) {
        Display.ItemDisplay shown = new Display.ItemDisplay(HubShows.RACKED.get(), level);
        CompoundTag tag = new CompoundTag(), shape = new CompoundTag(), bright = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        // Half a turn about the axis that points at whoever looks.
        shape.put("left_rotation", tipDown ? floats(0, 0, 1, 0) : floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(size, size, size));
        tag.put("transformation", shape);
        bright.putInt("block", 15);
        bright.putInt("sky", 15);
        tag.put("brightness", bright);
        tag.put("item", stack.save(level.registryAccess()));
        tag.putString("item_display", "fixed");
        tag.putInt("teleport_duration", Math.clamp(fall, 1, 59));
        tag.putFloat("view_range", 4);
        shown.load(tag);
        shown.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(shown);
        DelayedHits.later(lasts, shown::discard);
        return shown;
    }

    /** It glides there, in as many ticks as it was made with. Not in the tick it was made in: nobody has seen it yet. */
    public static void move(Display.ItemDisplay shown, Vec3 to) {
        if (shown.isRemoved()) return;
        shown.setPos(to);
        shown.hasImpulse = true;
    }

    private static void send(ServerLevel level, ParticleOptions particle, Vec3 at) {
        // Forced, so that it is seen from farther than 32 blocks: these are meant to be seen across an arena.
        for (var viewer : level.players()) level.sendParticles(viewer, particle, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }
}
