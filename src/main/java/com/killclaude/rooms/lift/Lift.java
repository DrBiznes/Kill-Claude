package com.killclaude.rooms.lift;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

/**
 * Where a chairlift runs. Everything else follows from this, in {@link LiftPath}.
 *
 * @param low      the middle of the lower wheel, at the height of the rope: {@link #ROPE} above the floor of its station
 * @param high     the same for the upper wheel
 * @param supports where a tower holds the rope up on the way, from low to high: the point midway between the two ropes
 */
public record Lift(String id, Vec3 low, Vec3 high, List<Vec3> supports) {
    /** From a station's floor (where feet are) up to the rope. */
    public static final double ROPE = 4;
    /** From the rope down to the seat. */
    public static final double HANG = 3.2;
    /** Radius of the wheels: half the distance between the rope up and the rope down. */
    public static final double GAUGE = 2;
    /** How far the rope runs level out of a station before it climbs. Give the station a floor for this long. */
    public static final double STATION = 4.5;

    public Lift {
        supports = List.copyOf(supports);
    }

    /** @param low feet height at the middle of the lower wheel, {@code high} the same above */
    public static Lift between(String id, Vec3 low, Vec3 high, Vec3... supports) {
        return new Lift(id, low.add(0, ROPE, 0), high.add(0, ROPE, 0), List.of(supports));
    }

    public Lift moved(Vec3 by) {
        return new Lift(id, low.add(by), high.add(by), supports.stream().map(p -> p.add(by)).toList());
    }

    /** Level direction from the lower wheel to the upper one. */
    public Vec3 along() {
        return new Vec3(high.x - low.x, 0, high.z - low.z).normalize();
    }

    /** To the right of someone looking uphill. Chairs go up on this side. */
    public Vec3 right() {
        Vec3 d = along();
        return new Vec3(-d.z, 0, d.x);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        ListTag points = new ListTag();
        List<Vec3> all = new ArrayList<>(List.of(low, high));
        all.addAll(supports);
        for (Vec3 p : all) for (double v : new double[] {p.x, p.y, p.z}) points.add(DoubleTag.valueOf(v));
        tag.put("points", points);
        return tag;
    }

    public static Lift load(CompoundTag tag) {
        ListTag points = tag.getList("points", Tag.TAG_DOUBLE);
        List<Vec3> all = new ArrayList<>();
        for (int i = 0; i + 2 < points.size(); i += 3) all.add(new Vec3(points.getDouble(i), points.getDouble(i + 1), points.getDouble(i + 2)));
        return new Lift(tag.getString("id"), all.get(0), all.get(1), all.subList(2, all.size()));
    }
}
