package com.killclaude.rooms.style;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Plates that are down only while a crate rests on them, and the doors they hold open (docs/ROOM_KIT.md §5a, "Held plates").
 * Authors use {@link Halls#heldPlate} and {@link Halls#heldDoor}.
 *
 * <p>Which plates are down is not saved, because where the crates are isn't either: they are built again where they were authored.
 * What is saved is that somebody went through the door. From then on the door is open and its plates are lit for the rest of the
 * run: the fact {@code plate/<plate id>}, for each of the door's plates.
 */
public final class HeldPlates {
    private HeldPlates() {}

    /** Ticks a plate stays down after its crate has left, so that a crate that is knocked about doesn't make a door flicker. */
    public static final int RELEASE = 10;
    /** The kind of fact that says a plate is down for good. */
    public static final String FACT = "plate";
    /** How far behind its door somebody still counts as going through it. */
    private static final int PAST = 4;
    /** Ticks between two looks of a door at its plates and at who is in it. */
    private static final int EVERY = 2;

    /** Whether the plate is down now: something holds it, or it is down for good. */
    public static boolean down(LiveSite live, String plate) {
        return live.facts().has(FACT, plate) || live.memory().containsKey(held(plate));
    }

    private static String held(String plate) {
        return "held_plate/" + plate;
    }

    private static String leaving(String plate) {
        return "held_plate_leaving/" + plate;
    }

    static void plate(Site site, Sculpt s, String id, int cx, int feet, int cz) {
        s.box(cx - 2, feet - 1, cz - 2, cx + 2, feet - 1, cz + 2, s.look.dark);
        s.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, Blocks.CHISELED_COPPER);
        BlockState lit = s.look.light;
        site.stage(id + "_lit", o -> o.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, lit));
        BlockPos middle = new BlockPos(cx, feet, cz);
        // Half a block in from the copper's edge: a crate is on the plate when its middle is over it, not when a corner touches.
        AABB on = Site.box(cx - 1, feet, cz - 1, cx + 1, feet, cz + 1).deflate(0.5, 0, 0.5);
        site.catchPlate(cx, feet, cz);
        site.sensors.add(new Site.Sensor(id, on, false, Halls.CRATE_MASS * 0.8, live -> {
            live.memory().remove(leaving(id));
            if (down(live, id)) return;
            live.memory().put(held(id), Boolean.TRUE);
            live.stage(id + "_lit");
            live.sound(middle, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.2f, 0.6f);
        }, live -> {
            Object mine = new Object();
            live.memory().put(leaving(id), mine);
            live.after(RELEASE, () -> {
                // Something came back onto it in the meantime, or left it once more.
                if (live.memory().get(leaving(id)) != mine) return;
                live.memory().remove(leaving(id));
                if (live.memory().remove(held(id)) == null || live.facts().has(FACT, id)) return;
                live.unstage(id + "_lit");
                live.sound(middle, SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF, 1.2f, 0.5f);
            });
        }));
        site.onSetup.add(live -> {
            if (live.facts().has(FACT, id)) live.stage(id + "_lit");
        });
    }

    static void door(Site site, String door, Direction onward, List<String> plates) {
        site.onSetup.add(live -> {
            if (locked(live, plates)) live.openDoor(door);
            else if (live.memory().putIfAbsent("held_door_watched/" + door, Boolean.TRUE) == null) watch(live, door, onward, plates);
        });
    }

    /**
     * A door that follows its plates and nothing else: it shuts again whoever has been through, so what is behind it is had only while
     * its plates are held. Never for the way on. It waits while a player is in it or {@code depth} blocks behind it, so it shuts
     * nobody in, and while a crate is in the doorway.
     */
    static void gate(Site site, String door, Direction inward, int depth, List<String> plates) {
        site.onSetup.add(live -> {
            if (live.memory().putIfAbsent("held_door_watched/" + door, Boolean.TRUE) == null) follow(live, door, inward, depth, plates);
        });
    }

    private static void follow(LiveSite live, String door, Direction inward, int depth, List<String> plates) {
        String key = "held_door/" + door;
        boolean open = live.memory().containsKey(key), want = plates.stream().allMatch(plate -> down(live, plate));
        AABB cells = cells(live, door);
        if (want && !open) {
            live.openDoor(door);
            live.memory().put(key, Boolean.TRUE);
        } else if (open && !want && !crateIn(live, cells) && !passing(live, cells.expandTowards(inward.getStepX() * depth, 0, inward.getStepZ() * depth))) {
            live.shutDoor(door);
            live.memory().remove(key);
        }
        live.after(EVERY, () -> follow(live, door, inward, depth, plates));
    }

    private static boolean locked(LiveSite live, List<String> plates) {
        return plates.stream().allMatch(plate -> live.facts().has(FACT, plate));
    }

    /** Again and again until somebody has gone through: the door follows its plates. */
    private static void watch(LiveSite live, String door, Direction onward, List<String> plates) {
        if (locked(live, plates)) return;
        String key = "held_door/" + door;
        boolean open = live.memory().containsKey(key);
        boolean want = plates.stream().allMatch(plate -> down(live, plate));
        if (want && !open) {
            live.openDoor(door);
            live.memory().put(key, Boolean.TRUE);
            open = true;
        }
        AABB cells = cells(live, door);
        if (open && passing(live, cells.expandTowards(onward.getStepX() * PAST, 0, onward.getStepZ() * PAST))) {
            for (String plate : plates) {
                live.facts().mark(FACT, plate);
                live.stage(plate + "_lit");
            }
            live.sound(live.site.doors.get(door).cells().getFirst(), SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.2f, 1.2f);
            return;
        }
        // It doesn't come down on a crate: that one would be stuck in it, or thrown.
        if (open && !want && !crateIn(live, cells)) {
            live.shutDoor(door);
            live.memory().remove(key);
        }
        live.after(EVERY, () -> watch(live, door, onward, plates));
    }

    /** The doorway, in the world. */
    private static AABB cells(LiveSite live, String door) {
        Site.Door d = live.site.doors.get(door);
        if (d == null) throw new IllegalArgumentException(live.site.id + " has no door " + door);
        AABB box = new AABB(d.cells().getFirst());
        for (BlockPos cell : d.cells()) box = box.minmax(new AABB(cell));
        return live.site.world(box);
    }

    private static boolean passing(LiveSite live, AABB box) {
        for (ServerPlayer player : live.playersHere()) if (!player.isSpectator() && player.getBoundingBox().intersects(box)) return true;
        return false;
    }

    private static boolean crateIn(LiveSite live, AABB cells) {
        for (SableBridge.Body body : SableBridge.bodies(live.level)) {
            if (!body.pinned() && body.box().intersects(cells) && !KinematicMover.isPlatform(live.level, body.id())) return true;
        }
        return false;
    }
}
