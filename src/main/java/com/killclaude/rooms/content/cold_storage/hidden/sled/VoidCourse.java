package com.killclaude.rooms.content.cold_storage.hidden.sled;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Tokens;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.slide.Chute;
import com.killclaude.physics.slide.Chute.Kind;
import com.killclaude.physics.slide.FreeSled;
import com.killclaude.physics.slide.IceBlock;
import com.killclaude.physics.slide.SledRun;
import com.killclaude.physics.slide.Snowballs;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.sound.Conductor;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What the sled courses in the void share: islands, rails, coins on the ice, and who is where on which stretch. */
public final class VoidCourse {
    private VoidCourse() {}

    static final BlockState LIGHT = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
    private static final int SLEDS = 4;
    /** What a coin on the ice pays, on layer 1. */
    static final int COIN = 1;

    /** What something is made of, by how far along or how high it is. */
    interface Paint {
        Block at(double where);
    }

    /**
     * One ride from an island to the next.
     *
     * @param after the fight that has to be won first, or null
     * @param loose as in {@link SledRun#open}
     * @param coins {along, to the right}
     * @param balls where snowballs drop, see {@link Snowballs}
     * @param pins  where the first of ten pins stands and the way on from there, or null
     */
    record Leg(String id, Chute chute, @Nullable String after, List<Vec3> loose, List<double[]> coins, List<Double> balls, @Nullable Pins pins) {}

    /** @param first where the first one stands; the others behind it, {@code on} */
    record Pins(BlockPos first, Direction on) {}

    // ---- Building -------------------------------------------------------------------------------

    /** A flat round piece of ground with rock hanging under it. {@code feet} is where people stand; {@code top} goes by how far from the middle. */
    static void island(Sculpt s, double cx, int feet, double cz, double r, double deep, Paint top, Paint under) {
        Sdf rock = Sdf.lathe(cx, cz, r, feet - 1 - deep, feet - 1, y -> r * Math.pow(Mth.clamp((y - (feet - 2 - deep)) / deep, 0, 1), 0.55)).rough(s.seed, 5, 1.6).and(Sdf.box(cx - r - 3, feet - 4 - deep, cz - r - 3, cx + r + 3, feet - 2, cz + r + 3));
        s.fill(rock, (x, y, z, seed, depth) -> under.at(y).defaultBlockState());
        s.fill(Sdf.cylinder(cx, cz, r + 0.3, feet - 1, feet - 1), (x, y, z, seed, depth) -> top.at(Math.hypot(x + 0.5 - cx, z + 0.5 - cz)).defaultBlockState());
    }

    /** Under everything: whoever gets this far down comes back. */
    static void bottom(Site site) {
        int[] b = site.volume.bounds();
        site.pits.add(Site.box(b[0] - 20, b[1], b[2] - 20, b[3] + 20, b[1], b[5] + 20));
    }

    /** The ice, with a rail where it has an edge, and a lamp on that now and then. */
    static void lay(Sculpt s, Chute chute, Paint rail, Paint under) {
        for (double at = 1; at < chute.length() - 12; at += 0.25) for (int side = -1; side <= 1; side += 2) {
            Kind kind = chute.kind(at);
            if (kind == Kind.GAP || kind == Kind.OPEN || kind == (side < 0 ? Kind.OPEN_LEFT : Kind.OPEN_RIGHT)) continue;
            Vec3 p = chute.at(at).add(chute.right(at).scale(side * (chute.half(at) + 0.8)));
            int x = Mth.floor(p.x), z = Mth.floor(p.z), y = Mth.floor(chute.height(at, side * chute.half(at)));
            for (int h = -2; h <= 0; h++) s.set(x, y + h, z, rail.at(at));
            if (at % 26 < 1) s.set(x, y + 1, z, LIGHT);
        }
        chute.build(2, 9, (pos, state) -> s.set(pos.getX(), pos.getY(), pos.getZ(), state.getBlock() instanceof IceBlock || state.isAir() ? state : under.at(pos.getY()).defaultBlockState()));
    }

    /** A row of coins across no more than a sled reaches: so many, from here on, three blocks apart. */
    static List<double[]> coins(double from, double right, int count) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < count; i++) out.add(new double[] {from + 4 * i, right});
        return out;
    }

    /** The lift in and out. {@code faces} is the way you come out. */
    static void lift(Site site, Sculpt s, String id, int x, int feet, int z, Direction faces) {
        Halls.car(s, x, z, feet - 1, faces);
        site.portals.add(new Site.Portal(id, Site.box(x - 2, feet, z - 2, x + 2, feet + 2, z + 2), true, "back"));
    }

    /** A pipe to walk into, and out of it at the top. */
    static void pipe(Site site, Sculpt s, int x, int feet, int z, Direction faces) {
        Direction side = faces.getClockWise();
        for (int d = 0; d <= 3; d++) for (int w = -3; w <= 3; w++) for (int h = -1; h <= 4; h++) {
            double r = Math.hypot(w, h - 1.5);
            int px = x - faces.getStepX() * d + side.getStepX() * w, pz = z - faces.getStepZ() * d + side.getStepZ() * w;
            if (r > (d == 0 ? 3.6 : 3.1)) continue;
            boolean hole = r < 2.2 && d < 3;
            s.set(px, feet + h, pz, hole ? h < 0 ? Blocks.BLACK_CONCRETE : Blocks.AIR : r < 2.2 ? Blocks.BLACK_CONCRETE : d == 0 ? Blocks.LIME_CONCRETE : Blocks.GREEN_CONCRETE);
        }
        BlockPos in = new BlockPos(x, feet, z).relative(faces.getOpposite());
        AABB mouth = Site.box(in.getX() - 1, feet, in.getZ() - 1, in.getX() + 1, feet + 2, in.getZ() + 1);
        site.sensors.add(new Site.Sensor("pipe", mouth, true, 0, live -> {
            Site.Arrival top = live.site.arrivals.get("in");
            for (ServerPlayer player : live.playersHere()) {
                if (!live.site.world(mouth.inflate(0.5)).contains(player.position())) continue;
                live.level.playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.PLAYERS, 1, 0.6f);
                live.run.teleport(player, live.site.world(top.pos()), top.yaw());
            }
        }, null));
    }

    // ---- Playing --------------------------------------------------------------------------------

    private static final Map<LiveSite, Ride> ALL = new WeakHashMap<>();

    public static @Nullable Ride of(LiveSite live) {
        return ALL.get(live);
    }

    /** Everything that happens on a course while a run has it open. */
    public abstract static class Ride extends Show {
        private static final int FOOT = 50, FELL = 14;
        /** How close a coin has to pass by. */
        private static final double TAKES = 2.6;

        private final List<Leg> legs;
        private final Map<Leg, SledRun> open = new HashMap<>();
        private final Map<Leg, Snowballs> balls = new HashMap<>();
        private final Map<String, Vec3> coins = new HashMap<>();
        private final Map<UUID, Integer> onFoot = new HashMap<>();
        private final List<UUID> pins = new ArrayList<>();
        private final List<Vec3> stood = new ArrayList<>();
        private int rolled = -1;

        Ride(LiveSite live, List<Leg> legs) {
            super(live);
            this.legs = legs;
            ALL.put(live, this);
        }

        /** A stretch is done. @param ticks how long it took from the top */
        abstract void down(Leg leg, List<ServerPlayer> crew, int ticks);

        /** The pins have come to rest. */
        void bowled(int count) {}

        /** The sleds of a stretch, or null while they aren't there. */
        public @Nullable SledRun sleds(int leg) {
            return open.get(legs.get(leg));
        }

        public int legs() {
            return legs.size();
        }

        public int coinsLeft() {
            return coins.size();
        }

        private String owner(Leg leg) {
            return site.site.id + "/" + leg.id;
        }

        @Override
        protected boolean play() {
            if (t % 5 == 0) for (Leg leg : legs) if (!open.containsKey(leg)) open(leg);
            balls.values().forEach(Snowballs::tick);
            open.values().forEach(run -> Conductor.riding(site.run, site.site.id, run.underWay()));
            List<ServerPlayer> here = site.playersHere();
            for (ServerPlayer player : here) {
                take(player);
                if (!lost(player)) onFoot.remove(player.getUUID());
                else if (onFoot.merge(player.getUUID(), 1, Integer::sum) >= FOOT || player.fallDistance > FELL) fetch(player);
            }
            for (Leg leg : legs) if (leg.pins != null && open.containsKey(leg)) pins(leg, open.get(leg));
            return false;
        }

        private void open(Leg leg) {
            if (leg.after != null && !site.isCleared(leg.after)) return;
            Vec3 top = site.site.world(leg.chute.at(6));
            if (site.playersHere().stream().noneMatch(p -> p.position().distanceTo(top) < 80) || !site.level.isPositionEntityTicking(BlockPos.containing(top))) return;
            Chute chute = leg.chute.moved(Vec3.atLowerCornerOf(site.site.origin));
            SledRun run = SledRun.open(site.level, chute, SLEDS, owner(leg), leg.loose);
            run.onFinish((crew, ticks) -> {
                // Who goes on over the edge from here comes back here, and not to the top where they last stood.
                crew.forEach(player -> site.safeAt(player, chute.at(chute.length() - 2).add(0, 0.6, 0)));
                down(leg, crew, ticks);
            });
            open.put(leg, run);
            if (!leg.balls.isEmpty()) {
                balls.put(leg, new Snowballs(site.level, run, owner(leg), leg.balls,
                        player -> Combat.api().damage(DamageEvent.of(null, player, KcIds.id("snowball"), DamageEvent.Kind.STATUS, 2).noCrit().hitStop(0))));
            }
            for (int i = 0; i < leg.coins.size(); i++) {
                String id = leg.id + "_" + i;
                double[] c = leg.coins.get(i);
                if (site.facts().has("coin", id)) continue;
                Vec3 at = leg.chute.at(c[0]).add(leg.chute.right(c[0]).scale(c[1])).add(0, 1.6, 0);
                coins.put(id, at);
                site.show(id, new ItemStack(ItemModule.TOKEN_COIN.get()), at, 1.6f);
            }
        }

        private void take(ServerPlayer player) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(site.site.origin)).add(0, 0.8, 0);
            for (String id : List.copyOf(coins.keySet())) {
                if (coins.get(id).distanceToSqr(at) > TAKES * TAKES) continue;
                coins.remove(id);
                site.facts().mark("coin", id);
                site.hide(id);
                for (ServerPlayer member : site.playersHere()) Tokens.add(member, com.killclaude.director.Economy.pay(COIN, site.run == null ? 1 : site.run.layer()), "coins");
                site.level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.6f);
            }
        }

        /** Off the sled, and either in the air a long way down or on the ice with none in reach. */
        private boolean lost(ServerPlayer player) {
            if (player.isPassenger() || player.isSpectator() || player.getAbilities().flying) return false;
            if (!player.onGround()) return player.fallDistance > FELL;
            if (!(player.getBlockStateOn().getBlock() instanceof IceBlock)) return false;
            for (SledRun run : open.values()) {
                double along = run.chute.nearest(player.position(), -1);
                if (run.chute.at(along).distanceTo(player.position()) < 12) return along > 40 && along < run.chute.length() - 30;
            }
            return false;
        }

        /** A sled comes to them where they left the ice. */
        private void fetch(ServerPlayer player) {
            onFoot.remove(player.getUUID());
            SledRun best = null;
            double least = 1e9, along = 0;
            for (SledRun run : open.values()) for (double s = 0; s < run.chute.length(); s += 3) {
                Vec3 p = run.chute.at(s);
                // What they fell from is over them.
                double d = Math.hypot(p.x - player.getX(), p.z - player.getZ()) + (p.y < player.getY() - 3 ? 1000 : (p.y - player.getY()) * 0.3);
                if (d >= least) continue;
                least = d;
                best = run;
                along = s;
            }
            Vec3 seat = best == null || least > 60 ? null : best.fetch(along);
            // With every sled taken, or fallen off an island, it is back to where they last stood.
            if (seat == null) seat = site.lastGround(player);
            if (seat != null) site.run.teleport(player, seat, player.getYRot());
            player.resetFallDistance();
        }

        // ---- Ten pins ---------------------------------------------------------------------------

        private void pins(Leg leg, SledRun run) {
            double first = 0;
            for (FreeSled sled : run.sleds()) if (!sled.riders().isEmpty()) first = Math.max(first, run.along(sled));
            if (pins.isEmpty() && first > run.chute.length() - 170) stand(leg);
            if (pins.isEmpty()) return;
            if (rolled < 0 && first > run.chute.length() - 16) rolled = t;
            if (rolled >= 0 && t == rolled + 60) bowled(knocked());
            if (first == 0 && t % 20 == 0 && (rolled < 0 || t > rolled + 300)) {
                PhysicsRegistry.remove(site.level, site.site.id + "/pins");
                pins.clear();
                rolled = -1;
            }
        }

        private void stand(Leg leg) {
            stood.clear();
            Direction on = leg.pins.on, side = on.getClockWise();
            for (int row = 0; row < 4; row++) for (int i = 0; i <= row; i++) {
                // Two blocks apart, each row half a place over.
                BlockPos foot = site.site.world(leg.pins.first.relative(on, row * 2).relative(side, i * 2 - row));
                for (int h = 0; h < 3; h++) site.level.setBlock(foot.above(h), (h == 1 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                UUID id = SableBridge.assemble(site.level, foot, foot.above(2), foot, FreeSled.name("pins"));
                if (id == null) continue;
                SableBridge.setMass(site.level, id, 0.5);
                SableBridge.harmless(id, true);
                PhysicsRegistry.track(site.level, site.site.id + "/pins", id);
                pins.add(id);
                stood.add(SableBridge.position(site.level, id));
            }
        }

        public int knocked() {
            int down = 0;
            for (int i = 0; i < pins.size(); i++) {
                Vec3 at = SableBridge.position(site.level, pins.get(i));
                if (at == null || at.distanceTo(stood.get(i)) > 1) down++;
            }
            return down;
        }

        static Component time(int ticks) {
            return Component.literal(String.format(java.util.Locale.ROOT, "%d:%02d.%d", ticks / 1200, ticks / 20 % 60, ticks % 20 / 2));
        }

        @Override
        public void end() {
            super.end();
            for (Leg leg : legs) SledRun.close(site.level, owner(leg));
            balls.values().forEach(Snowballs::clear);
            PhysicsRegistry.remove(site.level, site.site.id + "/pins");
        }
    }
}
