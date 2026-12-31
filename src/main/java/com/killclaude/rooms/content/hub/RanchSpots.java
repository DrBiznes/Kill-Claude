package com.killclaude.rooms.content.hub;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/**
 * Where pets have something to do off the meadow (docs/RANCH.md §9), in level coordinates: where their feet go. A test walks to each, at every level
 * of what is built. Heights may be a block or two off where the land is not flat: {@code ranch/life/Meadow#floor} finds the ground.
 */
public final class RanchSpots {
    private RanchSpots() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, F = RanchLand.G + 1;
    private static final int X0 = RanchHouse.X0, Z0 = RanchHouse.Z0, H = RanchHouse.H + 1, UP = RanchHouse.UP + 1;

    /** The end of the dock, and beside it over the water. */
    public static final Vec3 DOCK = at(CX + 10, F, CZ + 35), POND = at(CX + 10, F - 1, CZ + 39);
    /** The gap in the field's fence, and between the rows. */
    public static final Vec3 FIELD_GATE = at(CX + 19, F, CZ + 17), FIELD = at(CX + 24, F, CZ + 18), FIELD_FAR = at(CX + 24, F, CZ + 23);
    /** Under the first apple tree. */
    public static final Vec3 ORCHARD = at(CX - 7, F, CZ + 26);
    /** Beside the flower bed, and before the cart of what was picked. */
    public static final Vec3 FLOWERS = at(CX + 8, F, CZ + 24), CART = at(CX - 5, F, CZ + 25);
    /** Before the cauldron in the kitchen, on the rug, and before the tailor's bench. */
    public static final Vec3 KITCHEN = at(X0 + 2, H, Z0 + 2), RUG = at(X0 + 13, H, Z0 + 6), SEWING = at(X0 + 3, UP, RanchHouse.RIDGE + 3), PORCH = at(X0 + 5, H, RanchHouse.Z1 + 2);
    /** In the barn: its aisle, the foot of the ladder, up in the hayloft at its rail, and its open door over the meadow. The loft has no stair. */
    public static final Vec3 AISLE = at(RanchBarn.X0 + 4, F, CZ), LADDER = at(RanchBarn.X0 + 6, F, CZ - 7), LOFT = at(RanchBarn.X0 + 9, F + 6, CZ), HAY_DOOR = at(RanchBarn.X0, F + 7, CZ);
    /** Before the barn, where whoever comes out of the hay door lands. */
    public static final Vec3 YARD = at(RanchBarn.X0 - 4, F, CZ);
    /** Behind the barn. */
    public static final Vec3 PADDOCK = at(CX + 43, F, CZ + 2);
    /** Before the windmill's door, the middle of its sails, and how long they are. */
    public static final Vec3 MILL = at(CX + 31, RanchLand.MILL + 1, CZ + 30), SAILS = at(CX + 32, RanchLand.MILL + 13.5, CZ + 31);
    public static final double SAIL = 9;
    /** The campfire's middle. Whoever sits round it is 2.6 from there. */
    public static final Vec3 FIRE = at(HubRanch.FIRE.getX(), F, HubRanch.FIRE.getZ());
    public static final double FIRE_SEAT = 2.6;

    private static Vec3 at(double x, double y, double z) {
        return new Vec3(x + 0.5, y, z + 0.5);
    }

    /** All of those that one can walk to, by a name. */
    public static Map<String, Vec3> walkable() {
        Map<String, Vec3> out = new LinkedHashMap<>();
        out.put("dock", DOCK);
        out.put("field_gate", FIELD_GATE);
        out.put("field", FIELD);
        out.put("field_far", FIELD_FAR);
        out.put("orchard", ORCHARD);
        out.put("flowers", FLOWERS);
        out.put("cart", CART);
        out.put("kitchen", KITCHEN);
        out.put("rug", RUG);
        out.put("sewing", SEWING);
        out.put("porch", PORCH);
        out.put("aisle", AISLE);
        out.put("ladder", LADDER);
        out.put("yard", YARD);
        out.put("paddock", PADDOCK);
        out.put("mill", MILL);
        for (int i = 0; i < 8; i++) out.put("fire_" + i, FIRE.add(Math.cos(i * Math.PI / 4) * FIRE_SEAT, 0, Math.sin(i * Math.PI / 4) * FIRE_SEAT));
        return out;
    }
}
