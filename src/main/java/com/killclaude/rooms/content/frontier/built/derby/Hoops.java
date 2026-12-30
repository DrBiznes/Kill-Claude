package com.killclaude.rooms.content.frontier.built.derby;

import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.FrontierWalk;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The hoops of a heat (james, 2026-12-29: "hoops like in gta that show you where to go"): a ring of gold over the line every
 * {@link #APART} blocks, standing across it, which glows so that the next is seen through a rock. Each rider's own next hoop
 * sparkles green for them alone and chimes as they ride through. Nothing depends on them: the line is what counts.
 *
 * <p>Where a line crosses itself (the last heat, at the ranch's gate) a hoop stands in the crossing each time through, and the
 * hoops round it stand only while somebody is coming up to them: a ring that belongs to the way home would otherwise point a
 * rider who is on the way out round the oval again, and the other way about (james, 2026-12-30).
 */
public final class Hoops {
    private Hoops() {}

    public static final double APART = 42;
    static final double RADIUS = 3.1, UP = 3.3;
    /** Round a crossing: how near it a hoop is one of its own, and from how far before it to how far past it, along the line, a rider makes it stand. */
    public static final double REACH = 50, AHEAD = APART * 2, BEHIND = 6;
    private static final int PARTS = 14;
    private static final DustParticleOptions NEXT = new DustParticleOptions(new Vector3f(0.25f, 1f, 0.35f), 2.2f);

    /**
     * Where along the line, its middle (on the ground and in the land's own places, until it is raised), and the way the line goes there.
     *
     * @param ring  which ring it is: two hoops in one place share one
     * @param comes whether it stands only while somebody is coming up to it
     */
    public record Hoop(double along, Vec3 middle, double hx, double hz, int ring, boolean comes) {
        /** Whether somebody this far along makes it stand. */
        public boolean standsFor(double rider) {
            return !comes || rider >= along - AHEAD && rider <= along + BEHIND;
        }
    }

    private static final List<Hoop> HOOPS = new ArrayList<>();
    /** The parts of each ring that stands now, by its number: none for one that is down. */
    private static final List<List<Display.BlockDisplay>> RINGS = new ArrayList<>();

    static List<Hoop> hoops() {
        return HOOPS;
    }

    /** The hoops of a line: pure, so that they can be checked without a game. */
    public static List<Hoop> plan(Course course) {
        List<Double> alongs = new ArrayList<>();
        for (double s = APART * 0.6; s < course.length() - 12; s += APART) alongs.add(s);
        double[] crossing = course.crossing();
        // One in the crossing itself each time through, in place of whichever would have stood nearest.
        if (crossing != null) for (int pass = 2; pass <= 3; pass++) {
            int nearest = 0;
            for (int i = 1; i < alongs.size(); i++) if (Math.abs(alongs.get(i) - crossing[pass]) < Math.abs(alongs.get(nearest) - crossing[pass])) nearest = i;
            alongs.set(nearest, crossing[pass]);
        }
        List<Hoop> hoops = new ArrayList<>();
        int rings = 0;
        for (double s : alongs) {
            double[] at = course.at(s);
            Vec3 middle = new Vec3(at[0], 0, at[1]);
            // A line that goes round twice has one hoop for both times.
            int ring = hoops.stream().filter(hoop -> hoop.middle.distanceTo(middle) < 5).mapToInt(Hoop::ring).findFirst().orElse(-1);
            boolean comes = crossing != null && Math.hypot(at[0] - crossing[0], at[1] - crossing[1]) < REACH;
            hoops.add(new Hoop(s, middle, at[2], at[3], ring < 0 ? rings++ : ring, comes));
        }
        return hoops;
    }

    static void raise(ServerLevel level, Course course) {
        clear();
        for (Hoop hoop : plan(course)) {
            Vec3 world = FrontierWalk.world(hoop.middle.x, 0, hoop.middle.z);
            HOOPS.add(new Hoop(hoop.along, new Vec3(world.x, ground(level, world.x, world.z) + UP, world.z), hoop.hx, hoop.hz, hoop.ring, hoop.comes));
            if (hoop.ring == RINGS.size()) RINGS.add(new ArrayList<>());
        }
        stand(level, new double[] {0});
    }

    /** Puts up and takes down the rings round a crossing, for riders this far along. Every other ring stands from the start. */
    static void stand(ServerLevel level, double[] riders) {
        if (riders.length == 0) return;
        boolean[] wanted = new boolean[RINGS.size()], seen = new boolean[RINGS.size()];
        for (Hoop hoop : HOOPS) for (double rider : riders) wanted[hoop.ring] |= hoop.standsFor(rider);
        for (Hoop hoop : HOOPS) {
            if (seen[hoop.ring]) continue;
            seen[hoop.ring] = true;
            List<Display.BlockDisplay> parts = RINGS.get(hoop.ring);
            if (wanted[hoop.ring] && parts.isEmpty()) build(level, parts, hoop.middle, hoop.hx, hoop.hz);
            else if (!wanted[hoop.ring] && !parts.isEmpty()) {
                parts.forEach(Display.BlockDisplay::discard);
                parts.clear();
            }
        }
    }

    private static double ground(ServerLevel level, double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), y = Frontier.ORIGIN.getY() + Frontier.FLOOR + 5;
        while (y > Frontier.ORIGIN.getY() + Frontier.FLOOR - 4 && level.getBlockState(new BlockPos(bx, y - 1, bz)).getCollisionShape(level, new BlockPos(bx, y - 1, bz)).isEmpty()) y--;
        return y;
    }

    private static void build(ServerLevel level, List<Display.BlockDisplay> parts, Vec3 middle, double hx, double hz) {
        float size = 0.5f;
        for (int i = 0; i < PARTS; i++) {
            double angle = Math.PI * 2 * i / PARTS, across = Math.cos(angle) * RADIUS, up = Math.sin(angle) * RADIUS;
            Display.BlockDisplay part = EntityType.BLOCK_DISPLAY.create(level);
            if (part == null) return;
            part.moveTo(middle.x - hz * across, middle.y + up, middle.z + hx * across, 0, 0);
            CompoundTag tag = part.saveWithoutId(new CompoundTag());
            tag.put("block_state", NbtUtils.writeBlockState(Blocks.GOLD_BLOCK.defaultBlockState()));
            tag.putFloat("view_range", 4f);
            tag.putInt("glow_color_override", 0xFFC830);
            CompoundTag light = new CompoundTag();
            light.putInt("sky", 15);
            light.putInt("block", 15);
            tag.put("brightness", light);
            CompoundTag shape = new CompoundTag();
            shape.put("translation", floats(-size / 2, -size / 2, -size / 2));
            shape.put("left_rotation", floats(0, 0, 0, 1));
            shape.put("scale", floats(size, size, size));
            shape.put("right_rotation", floats(0, 0, 0, 1));
            tag.put("transformation", shape);
            part.load(tag);
            part.setGlowingTag(true);
            level.addFreshEntity(part);
            parts.add(part);
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }

    /**
     * A rider's own view of them: the next hoop sparkles, and the one just ridden through chimes.
     *
     * @param was   how far along they were a tick ago
     * @param along how far they are now
     */
    static void show(ServerLevel level, ServerPlayer player, double was, double along, int clock) {
        for (Hoop hoop : HOOPS) {
            if (hoop.along <= was) continue;
            if (hoop.along <= along) {
                player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, 1.4f);
                continue;
            }
            if (clock % 4 == 0) for (int i = 0; i < PARTS * 2; i++) {
                double angle = Math.PI * i / PARTS + clock * 0.05, across = Math.cos(angle) * (RADIUS - 0.5), up = Math.sin(angle) * (RADIUS - 0.5);
                level.sendParticles(player, NEXT, true, hoop.middle.x - hoop.hz * across, hoop.middle.y + up, hoop.middle.z + hoop.hx * across, 1, 0, 0, 0, 0);
            }
            return;
        }
    }

    /** For tests: how far along each hoop is whose ring stands now. */
    public static List<Long> standing() {
        return HOOPS.stream().filter(hoop -> !RINGS.get(hoop.ring).isEmpty()).map(hoop -> Math.round(hoop.along)).toList();
    }

    static void clear() {
        RINGS.forEach(parts -> parts.forEach(Display.BlockDisplay::discard));
        RINGS.clear();
        HOOPS.clear();
    }
}
