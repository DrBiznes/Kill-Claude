package com.killclaude.rooms.content.sandbox.built.toy_boat;

import com.killclaude.physics.SableBridge;
import com.killclaude.physics.deck.TippingDeck;
import com.killclaude.physics.rope.RopeEnd;
import com.killclaude.physics.rope.RopeLook;
import com.killclaude.physics.rope.Ropes;
import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sand.SandWheel;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.Vec3;

/**
 * A room of The Toy Boat with trunks in lanes on a tipping deck (docs/layers/sandbox/BRANCHES.md §2). All of them have to lie on
 * their yellow marks at once, but the deck sends them all the same way. A wheel over each lane ties its trunk to the deck, and there are
 * fewer ropes than trunks: one more wheel lets go of the trunk that was tied first.
 */
public final class BoatTrunks {
    /**
     * @param body the trunk's id in the level
     * @param x    its lane's middle column
     * @param home how far south of the deck's middle line the trunk's own middle belongs
     */
    record Lane(String body, int x, int home) {
        /** The middle of its wheel: over the trunks and everybody's heads, in reach of a sword. */
        Vec3 wheel() {
            return new Vec3(x + 0.5, ToyBoat.BELOW + 4.1, MIDDLE + 0.5);
        }

        BlockPos lamp() {
            return new BlockPos(x, ToyBoat.BELOW + 6, MIDDLE);
        }

        /** Where it stops by itself it has to be exact, in the middle of the deck somebody has to catch it. */
        double slack() {
            return home == 0 ? 1.1 : 0.6;
        }
    }

    /**
     * @param door opens once all are home
     * @param swell degrees the floor rocks by itself
     */
    record Room(String deck, String door, int ropes, double swell, List<Lane> lanes) {}

    private static final int MIDDLE = Sandbox.plot("wide_spot").z();
    /** A trunk that reaches the side lies this far out. */
    static final int SIDE = 5;
    /** Ticks all have to lie still on their marks. */
    private static final int RESTS = 10;
    /** Blocks a second a rope pulls at most, and how much of a trunk's drift is taken away in a tick. */
    private static final double PULL = 4, STEADY = 0.7, CALM = 0.3;
    /** Blocks of rope between a wheel and a trunk it doesn't hold: enough to reach either side. */
    private static final double SLACK = 7.5;

    private final LiveSite live;
    private final Room room;
    private final Deque<Integer> tied = new ArrayDeque<>();
    /** Where on the deck a tied trunk is held, south of the middle line. */
    private final double[] held;
    private final SandWheel[] wheels;
    /** What is seen of each wheel's rope: slack down to its trunk while it holds nothing, tight once it does. */
    private final UUID[] ropes;
    /** Wheels hit in this tick: a wide swing and a bullet that goes through find more than one, and only the one looked at counts. */
    private final Map<ServerPlayer, Integer> aimed = new HashMap<>();
    private final Set<Integer> home = new HashSet<>();
    private int now, rested;
    private boolean solved;

    private BoatTrunks(LiveSite live, Room room) {
        this.live = live;
        this.room = room;
        held = new double[room.lanes.size()];
        wheels = new SandWheel[room.lanes.size()];
        ropes = new UUID[room.lanes.size()];
    }

    /** After the deck it plays on. */
    static void add(Site site, Room room) {
        site.onSetup.add(live -> {
            BoatTrunks trunks = new BoatTrunks(live, room);
            live.memory().put("trunks_" + room.deck, trunks);
            if (live.facts().has("progress", room.door)) trunks.open();
            else if (room.swell > 0) trunks.deck().swell(() -> room.swell * Math.sin(trunks.now / 24.0));
        });
    }

    public static BoatTrunks of(LiveSite live, String deck) {
        return (BoatTrunks) live.memory().get("trunks_" + deck);
    }

    private TippingDeck deck() {
        return TippingDeck.of(live, room.deck);
    }

    // ---- The wheels -----------------------------------------------------------------------------------------

    /** A wheel isn't saved with its chunk, so it is hung up again when it is missing. */
    private void hang() {
        for (int i = 0; i < wheels.length; i++) {
            Vec3 at = live.site.world(room.lanes.get(i).wheel());
            if (wheels[i] != null && !wheels[i].isRemoved() || !live.level.isLoaded(BlockPos.containing(at))) continue;
            int lane = i;
            wheels[i] = SandWheel.hang(live.level, at, Direction.WEST, player -> aimed.merge(player, lane, (a, b) -> off(player, a) < off(player, b) ? a : b));
            wheels[i].addTag(Site.RUN_TAG);
        }
        for (int i = 0; i < ropes.length; i++) if (ropes[i] == null || !Ropes.exists(ropes[i])) rope(i);
    }

    /**
     * From the wheel down to the trunk, so that it is plain which wheel holds which trunk and whether it does (james, playtest of
     * 2026-12-28). Only to look at: what holds a tied trunk is {@link #steady}.
     */
    private void rope(int lane) {
        if (ropes[lane] != null) Ropes.cut(live.level, ropes[lane]);
        ropes[lane] = null;
        Lane one = room.lanes.get(lane);
        UUID id = live.bodyId(one.body);
        Vec3 at = id == null ? null : SableBridge.position(live.level, id);
        if (at == null) return;
        Vec3 wheel = live.site.world(one.wheel()), knot = at.add(0, 1, 0);
        boolean tight = solved || tied.contains(lane);
        ropes[lane] = Ropes.show(live.level, "site/" + live.site.id + "/trunk_ropes_" + room.deck, RopeEnd.at(wheel), RopeEnd.on(id, knot), tight ? wheel.distanceTo(knot) : SLACK, RopeLook.ROPE);
    }

    /** How far beside a wheel somebody looks. */
    private double off(ServerPlayer player, int lane) {
        return -player.getLookAngle().dot(live.site.world(room.lanes.get(lane).wheel()).subtract(player.getEyePosition()).normalize());
    }

    /** Ties this lane's trunk where it is, or lets it go if it is tied. */
    public void turn(int lane) {
        if (solved) return;
        if (tied.remove(lane)) {
            loose(lane);
            return;
        }
        double at = where(lane);
        if (Double.isNaN(at)) return;
        Lane one = room.lanes.get(lane);
        held[lane] = Math.abs(at - one.home) < one.slack() ? one.home : at;
        tied.add(lane);
        lamp(lane, true);
        rope(lane);
        live.sound(one.lamp(), SoundEvents.CHAIN_PLACE, 1.4f, 0.7f);
        if (tied.size() > room.ropes) loose(tied.poll());
    }

    private void loose(int lane) {
        lamp(lane, false);
        rope(lane);
        live.sound(room.lanes.get(lane).lamp(), SoundEvents.CHAIN_BREAK, 1.2f, 0.8f);
    }

    private void lamp(int lane, boolean lit) {
        live.set(room.lanes.get(lane).lamp(), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, lit));
    }

    // ---- Once a tick, while somebody is on the boat ----------------------------------------------------------

    void tick() {
        if (now++ % 10 == 0) hang();
        aimed.values().forEach(this::turn);
        aimed.clear();
        TippingDeck deck = deck();
        if (!deck.there()) return;
        boolean all = true;
        for (int i = 0; i < room.lanes.size(); i++) {
            double at = where(i);
            if (Double.isNaN(at)) return;
            steady(i, at);
            Lane lane = room.lanes.get(i);
            // In the middle it only counts once it is caught.
            boolean there = Math.abs(at - lane.home) < lane.slack() && (lane.home != 0 || tied.contains(i));
            all &= there;
            if (there && home.add(i)) arrived(lane);
            else if (!there) home.remove(i);
        }
        rested = all ? rested + 1 : 0;
        if (solved || rested < RESTS) return;
        live.facts().mark("progress", room.door);
        live.sound(room.lanes.get(1).lamp(), SoundEvents.ANVIL_LAND, 1.2f, 0.7f);
        open();
        for (int i = 0; i < room.lanes.size(); i++) {
            held[i] = room.lanes.get(i).home;
            if (!tied.contains(i)) tied.add(i);
            rope(i);
        }
    }

    private void open() {
        solved = true;
        live.openDoor(room.door);
        for (int i = 0; i < room.lanes.size(); i++) lamp(i, true);
        deck().swell(null);
        deck().still(true);
    }

    private void arrived(Lane lane) {
        Vec3 at = deck().onDeck(new Vec3(lane.x + 0.5, ToyBoat.BELOW + 2.2, MIDDLE + 0.5 + lane.home));
        live.level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 14, 0.4, 0.2, 1, 0.1);
        live.sound(BlockPos.containing(lane.x, ToyBoat.BELOW, MIDDLE + lane.home), SoundEvents.WOOD_PLACE, 1.4f, 0.6f);
    }

    /** In its lane and straight, and at the end of its rope if it is tied. */
    private void steady(int lane, double at) {
        UUID id = live.bodyId(room.lanes.get(lane).body);
        Vec3 place = deck().place(SableBridge.position(live.level, id)), speed = SableBridge.velocity(live.level, id);
        if (speed == null) return;
        double across = Mth.clamp((room.lanes.get(lane).x + 0.5 - place.x) * 5, -2, 2);
        boolean holds = tied.contains(lane);
        double along = holds ? Mth.clamp((held[lane] - at) * 8, -PULL, PULL) : speed.z;
        SableBridge.steer(live.level, id, new Vec3(across, 0, along), holds ? 1 : STEADY, false, CALM);
    }

    /** How far south of the deck's middle line a trunk's middle is, or not a number while its body isn't there. */
    private double where(int lane) {
        UUID id = live.bodyId(room.lanes.get(lane).body);
        Vec3 at = id == null ? null : SableBridge.position(live.level, id);
        return at == null ? Double.NaN : deck().place(at).z - MIDDLE - 0.5;
    }

    // ---- For the robot and the tests -------------------------------------------------------------------------

    public boolean solved() {
        return solved;
    }

    /** Each trunk's place, south of the middle line. */
    public Map<String, Double> places() {
        Map<String, Double> out = new LinkedHashMap<>();
        for (int i = 0; i < room.lanes.size(); i++) out.put(room.lanes.get(i).body, where(i));
        return out;
    }
}
