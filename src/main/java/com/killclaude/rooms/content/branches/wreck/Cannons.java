package com.killclaude.rooms.content.branches.wreck;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The loose guns of the ship. Each has a lane across the hold, and after every roll it runs it from the old floor to the other end. Server thread only. */
final class Cannons {
    private static final double NEAR = 56;

    private static final class Gun {
        final double z;
        /** Where it lies, as the ship does now. */
        Vec3 rest;
        @Nullable DeckCannonEntity body;

        Gun(double z, Vec3 rest) {
            this.z = z;
            this.rest = rest;
        }
    }

    private final Ship ship;
    private final List<Gun> guns = new ArrayList<>();

    /** @param lanes the block each lane has its middle on, along the ship */
    Cannons(Ship ship, List<Integer> lanes) {
        this.ship = ship;
        for (int i = 0; i < lanes.size(); i++) {
            Vec3 axis = Side.KEEL.axis(lanes.get(i) + 0.5);
            guns.add(new Gun(lanes.get(i) + 0.5, new Vec3(axis.x + end(Side.KEEL) * (i % 2 == 0 ? -1 : 1), Side.KEEL.feet(), axis.z)));
        }
        ship.onRoll(this::rolled);
        ship.live.after(1, this::tick);
    }

    /** How far from the middle it comes to rest: its muzzle at the wall. */
    private static double end(Side side) {
        return side.half() - 0.6;
    }

    private void tick() {
        ship.live.after(5, this::tick);
        for (Gun gun : guns) {
            Vec3 at = ship.live.site.world(gun.rest);
            if (gun.body != null && !gun.body.isRemoved()) continue;
            if (ship.aboard().stream().noneMatch(p -> Math.abs(p.getZ() - at.z) < NEAR) || !ship.live.level.isPositionEntityTicking(BlockPos.containing(at))) continue;
            gun.body = new DeckCannonEntity(WreckModule.DECK_CANNON.get(), ship.live.level);
            gun.body.moveTo(at.x, at.y, at.z, 90, 0);
            gun.body.addTag(Ship.TAG);
            ship.live.level.addFreshEntity(gun.body);
        }
    }

    private void rolled(Side from, Side to) {
        double mid = to.axis(0).x, end = end(to), feet = to.feet();
        for (Gun gun : guns) {
            Vec3 now = from.to(to, gun.rest.add(0, 0.6, 0));
            // Off the old floor, which is a wall now, and across to the other one.
            double start = Math.max(mid - end, Math.min(mid + end, now.x)), over = start < mid ? mid + end : mid - end;
            Vec3 at = new Vec3(start, Math.max(feet, now.y - 0.6), gun.z);
            gun.rest = new Vec3(over, feet, gun.z);
            if (gun.body == null || gun.body.isRemoved()) continue;
            Vec3 world = ship.live.site.world(at);
            gun.body.send(world, ship.live.site.origin.getY() + feet, ship.live.site.origin.getX() + over);
        }
    }
}
