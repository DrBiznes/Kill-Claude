package com.killclaude.rooms.sun;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.StruckBlocks;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A room with the noon sun over it. Light falls straight down through holes in the roof and burns whoever stands in it, players and
 * enemies alike; anything over your head is shade. Shutters choose which hole is open, a mirror that light falls on sends it along the floor
 * as a beam, and a beam that stays on ice melts it. The floor always shows where it burns now and where it will in a second.
 *
 * <p>A level describes the room in a {@link Plan} and calls {@link Plan#build}. Server thread only.
 */
public final class SunRoom extends Show {
    public static final ResourceLocation BURN = KcIds.id("sunlight");
    /** Half as wide as a beam, and how high it reaches over the floor. */
    private static final double BEAM_HALF = 1.5, BEAM_HIGH = 3;
    /** Ticks of light before it hurts a player, between two hurts, and how much. */
    private static final int PLAYER_GRACE = 20, PLAYER_EVERY = 14, ENEMY_GRACE = 8, ENEMY_EVERY = 10;
    private static final double PLAYER_DAMAGE = 2, ENEMY_DAMAGE = 7, ENEMY_SHARE = 0.09;
    /** Ticks between a shutter's warning and the light, between two turns of a mirror, and for ice to melt. */
    private static final int WARNING = 22, TURN_REST = 7, MELT = 45;
    private static final double AWAKE = 48;

    /** An opening in the roof over these floor cells. {@code shaft} shows the light in the air; a whole open room has none. */
    public record Hole(List<BlockPos> cells, boolean shaft) {
        public static Hole rect(int x0, int z0, int x1, int z1, boolean shaft) {
            List<BlockPos> cells = new ArrayList<>();
            BlockPos.betweenClosed(x0, 0, z0, x1, 0, z1).forEach(p -> cells.add(p.immutable()));
            return new Hole(cells, shaft);
        }
    }

    /** @param pos the mirror itself, one above the floor on its stand */
    public record Mirror(BlockPos pos, int way) {}

    /** @param melted called once when it is gone, and again when a run is opened that was left */
    public record Ice(String id, BlockPos from, BlockPos to, Consumer<LiveSite> melted) {
        boolean near(Vec3 at) {
            return new AABB(from.getX(), from.getY(), from.getZ(), to.getX() + 1, to.getY() + 1, to.getZ() + 1).inflate(0.4).contains(at);
        }
    }

    /** Something that moves under the holes and gives shade. */
    @FunctionalInterface
    public interface Cover {
        /** Whether the middle of this cell is in its shade, {@code ahead} ticks from now. */
        boolean over(LiveSite live, double x, double z, int ahead);
    }

    /** One stretch of light along the floor, in level coordinates. */
    public record Beam(Vec3 from, Vec3 to, int mirror) {
        double off(double x, double z) {
            double dx = to.x - from.x, dz = to.z - from.z, l = dx * dx + dz * dz;
            double t = l < 1e-6 ? 0 : Math.clamp(((x - from.x) * dx + (z - from.z) * dz) / l, 0, 1);
            return Math.hypot(x - from.x - dx * t, z - from.z - dz * t);
        }
    }

    /** A room as it is authored. {@code roof} is the lowest layer of its ceiling. */
    public static final class Plan {
        final String id;
        final AABB box;
        final int feet, roof;
        final List<Hole> holes = new ArrayList<>();
        final List<Mirror> mirrors = new ArrayList<>();
        final List<Ice> ices = new ArrayList<>();
        final List<BlockPos> switches = new ArrayList<>();
        final Map<Long, BlockState> floor = new HashMap<>();
        /** Which holes are open to begin with. */
        final java.util.Set<Integer> open = new java.util.LinkedHashSet<>();
        /** The hole a switch opens after this one; null and switches do nothing. */
        @Nullable Consumer<SunRoom> onSwitch;
        @Nullable Cover cover;
        BlockState shutter = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), sky = Blocks.OCHRE_FROGLIGHT.defaultBlockState();

        public Plan(String id, int x0, int z0, int x1, int z1, int feet, int roof) {
            this.id = id;
            this.box = Site.box(x0, feet, z0, x1, roof - 1, z1);
            this.feet = feet;
            this.roof = roof;
        }

        public Plan hole(Hole hole, boolean isOpen) {
            if (isOpen) open.add(holes.size());
            holes.add(hole);
            return this;
        }

        public Plan mirror(int x, int z, int way) {
            mirrors.add(new Mirror(new BlockPos(x, feet + 1, z), way));
            return this;
        }

        public Plan ice(String id, int x0, int z0, int x1, int z1, Consumer<LiveSite> melted) {
            ices.add(new Ice(id, new BlockPos(x0, feet, z0), new BlockPos(x1, feet + 2, z1), melted));
            return this;
        }

        public Plan switchAt(int x, int z) {
            switches.add(new BlockPos(x, feet + 1, z));
            return this;
        }

        public Plan onSwitch(Consumer<SunRoom> action) {
            onSwitch = action;
            return this;
        }

        public Plan cover(Cover cover) {
            this.cover = cover;
            return this;
        }

        /** Cuts the roof, puts the mirrors and switches up, and starts the room with every run. Call it after the room is built. */
        public void build(Site site, Sculpt s) {
            for (int i = 0; i < holes.size(); i++) {
                for (BlockPos cell : holes.get(i).cells()) {
                    // Beams would draw bars of shade.
                    s.set(cell.getX(), roof - 1, cell.getZ(), Sculpt.AIR);
                    s.set(cell.getX(), roof, cell.getZ(), open.contains(i) ? Sculpt.AIR : shutter);
                    s.set(cell.getX(), roof + 1, cell.getZ(), sky);
                }
            }
            for (Mirror mirror : mirrors) {
                s.set(mirror.pos().getX(), feet, mirror.pos().getZ(), s.look.stand);
                s.set(mirror.pos().getX(), feet + 1, mirror.pos().getZ(), SunParts.MIRROR.get().defaultBlockState().setValue(MirrorBlock.WAY, mirror.way()));
            }
            for (Ice ice : ices) s.box(ice.from().getX(), ice.from().getY(), ice.from().getZ(), ice.to().getX(), ice.to().getY(), ice.to().getZ(), Blocks.PACKED_ICE);
            for (BlockPos at : switches) {
                s.set(at.getX(), feet, at.getZ(), s.look.stand);
                s.set(at.getX(), feet + 1, at.getZ(), SunParts.SWITCH.get());
            }
            for (int x = (int) box.minX; x < box.maxX; x++) {
                for (int z = (int) box.minZ; z < box.maxZ; z++) {
                    if (s.v.isFull(x, feet - 1, z) && s.v.isOpen(x, feet, z)) floor.put(BlockPos.asLong(x, feet - 1, z), s.v.at(x, feet - 1, z));
                }
            }
            // The level as it is built already shows the light, for the pictures without a game.
            for (int hole : open) {
                for (BlockPos cell : holes.get(hole).cells()) {
                    if (landing(site, cell.getX(), cell.getZ()) == feet && floor.containsKey(BlockPos.asLong(cell.getX(), feet - 1, cell.getZ()))) s.set(cell.getX(), feet - 1, cell.getZ(), SunParts.FLOOR_LIT.get());
                }
            }
            site.onSetup.add(live -> {
                SunRoom room = new SunRoom(live, this);
                live.memory().put("sun_" + id, room);
                live.play(room);
            });
        }

        /** How far down light falls in this column. */
        int landing(Site site, int x, int z) {
            int y = roof;
            while (y > feet && !blocks(site.volume.at(x, y - 1, z))) y--;
            return y;
        }
    }

    private static boolean blocks(BlockState state) {
        return state.canOcclude();
    }

    // ---- One run --------------------------------------------------------------------------------

    private final Plan plan;
    private final java.util.Set<Integer> open;
    private final int[] ways;
    private final int[] rest;
    private final boolean[] lit;
    /** Iced over: no light goes on from it until somebody knocks the ice off. */
    private final boolean[] frozen;
    private final List<Beam> beams = new ArrayList<>();
    private final Map<Long, Integer> landing = new HashMap<>(), holeOver = new HashMap<>();
    private final Map<Long, BlockState> shown = new HashMap<>();
    private final Map<UUID, Integer> heat = new HashMap<>();
    private final Map<String, Integer> melting = new HashMap<>();
    private final Map<Integer, Entity> shafts = new LinkedHashMap<>(), rays = new LinkedHashMap<>(), frosts = new LinkedHashMap<>();
    /** The beams as they are drawn now, by mirror. */
    private final Map<Integer, Beam> drawn = new HashMap<>();
    /** The hole that opens when the warning is over, or -1. */
    private int next = -1, nextIn;
    private @Nullable ServerPlayer mover;
    private boolean awake, dirty = true;

    private SunRoom(LiveSite live, Plan plan) {
        super(live);
        this.plan = plan;
        this.open = new java.util.LinkedHashSet<>(plan.open);
        this.ways = plan.mirrors.stream().mapToInt(Mirror::way).toArray();
        this.rest = new int[ways.length];
        this.lit = new boolean[ways.length];
        this.frozen = new boolean[ways.length];
        for (int i = 0; i < plan.holes.size(); i++) {
            for (BlockPos cell : plan.holes.get(i).cells()) {
                holeOver.put(cell.asLong(), i);
                landing.put(cell.asLong(), plan.landing(live.site, cell.getX(), cell.getZ()));
            }
        }
        for (long cell : plan.floor.keySet()) shown.put(cell, live.site.volume.at(BlockPos.getX(cell), BlockPos.getY(cell), BlockPos.getZ(cell)));
        for (int i = 0; i < ways.length; i++) {
            int mirror = i;
            BlockPos at = plan.mirrors.get(i).pos();
            reach(at, player -> turn(mirror, player));
            reach(at.below(), player -> turn(mirror, player));
        }
        for (BlockPos at : plan.switches) {
            reach(at, this::press);
            reach(at.below(), this::press);
        }
        for (Ice ice : plan.ices) {
            if (!live.facts().has("melted", ice.id())) continue;
            clear(ice);
            ice.melted().accept(live);
        }
    }

    public static SunRoom of(LiveSite live, String id) {
        return (SunRoom) live.memory().get("sun_" + id);
    }

    /** A click does it, and so does a weapon. */
    private void reach(BlockPos local, Consumer<ServerPlayer> action) {
        site.onClick(local, action);
        StruckBlocks.put(site.level, site.site.world(local), action);
    }

    @Override
    public void end() {
        super.end();
        for (Mirror mirror : plan.mirrors) for (BlockPos at : List.of(mirror.pos(), mirror.pos().below())) StruckBlocks.remove(site.level, site.site.world(at));
        for (BlockPos at : plan.switches) for (BlockPos p : List.of(at, at.below())) StruckBlocks.remove(site.level, site.site.world(p));
        sleep();
    }

    // ---- What a level or a boss asks and does ---------------------------------------------------

    /** Whether somebody whose feet are here burns. World coordinates. */
    public boolean lit(Vec3 world) {
        Vec3 at = world.subtract(Vec3.atLowerCornerOf(site.site.origin));
        return column(at.x, at.y, at.z) || at.y < plan.feet + BEAM_HIGH && at.y > plan.feet - 1 && beams.stream().anyMatch(b -> b.off(at.x, at.z) <= BEAM_HALF + 0.2);
    }

    /** The light that mirrors send on just now. Level coordinates. */
    public List<Beam> beams() {
        return List.copyOf(beams);
    }

    public int mirrors() {
        return ways.length;
    }

    public boolean isLit(int mirror) {
        return lit[mirror];
    }

    public boolean isOpen(int hole) {
        return open.contains(hole);
    }

    public int way(int mirror) {
        return ways[mirror];
    }

    /** Every mirror as it was authored. */
    public void reset() {
        for (int i = 0; i < ways.length; i++) if (ways[i] != plan.mirrors.get(i).way()) point(i, plan.mirrors.get(i).way());
    }

    /** Points a mirror somewhere, for a boss that turns them too. */
    public void point(int mirror, int way) {
        ways[mirror] = Math.floorMod(way, 8);
        dirty = true;
        site.sound(plan.mirrors.get(mirror).pos(), SoundEvents.COPPER_BULB_TURN_ON, 1.2f, 0.7f);
    }

    /** Ices a mirror over, or takes the ice off again. The first hit on an iced one only does that. */
    public void freeze(int mirror, boolean ice) {
        if (frozen[mirror] == ice) return;
        frozen[mirror] = ice;
        dirty = true;
        Vec3 at = Vec3.atCenterOf(plan.mirrors.get(mirror).pos());
        site.sound(plan.mirrors.get(mirror).pos(), ice ? SoundEvents.POWDER_SNOW_PLACE : SoundEvents.GLASS_BREAK, 1.6f, ice ? 0.6f : 1.2f);
        particles(ParticleTypes.SNOWFLAKE, at, 20, 0.6, 0.05);
    }

    public boolean isFrozen(int mirror) {
        return frozen[mirror];
    }

    /** Middle of a mirror, in the world. */
    public Vec3 mirrorAt(int mirror) {
        return site.site.world(Vec3.atCenterOf(plan.mirrors.get(mirror).pos()));
    }

    /** Whether sun falls straight on this mirror. */
    public boolean inSun(int mirror) {
        BlockPos at = plan.mirrors.get(mirror).pos();
        return underSky(at.getX(), at.getZ());
    }

    /** One eighth further, clockwise. */
    public void turn(int mirror, ServerPlayer by) {
        if (rest[mirror] > 0) return;
        rest[mirror] = TURN_REST;
        mover = by;
        if (frozen[mirror]) {
            freeze(mirror, false);
            return;
        }
        point(mirror, ways[mirror] + 1);
    }

    /** Shuts every hole now and opens this one after a warning. */
    public void openInstead(int hole) {
        if (next >= 0) return;
        open.clear();
        next = hole;
        nextIn = WARNING;
        dirty = true;
        shutters();
    }

    /** Opens this one as well, after the same warning. */
    public void openToo(int hole) {
        if (next >= 0 || open.contains(hole)) return;
        next = hole;
        nextIn = WARNING;
        dirty = true;
        shutters();
    }

    /** The one that is open, or about to be. */
    public int openHole() {
        return open.isEmpty() ? next : open.iterator().next();
    }

    public int holes() {
        return plan.holes.size();
    }

    private void press(ServerPlayer by) {
        if (next >= 0 || plan.onSwitch == null) return;
        mover = by;
        plan.onSwitch.accept(this);
    }

    // ---- Ticking --------------------------------------------------------------------------------

    @Override
    protected boolean play() {
        List<ServerPlayer> here = site.playersHere();
        AABB near = site.site.world(plan.box).inflate(AWAKE);
        boolean wanted = here.stream().anyMatch(p -> near.contains(p.position()) && site.level.isPositionEntityTicking(BlockPos.containing(near.getCenter())));
        if (wanted != awake) {
            awake = wanted;
            if (!awake) sleep();
            dirty = true;
        }
        if (!awake) return false;
        for (int i = 0; i < rest.length; i++) if (rest[i] > 0) rest[i]--;
        if (next >= 0 && --nextIn <= 0) {
            int opened = next;
            open.add(next);
            next = -1;
            dirty = true;
            shutters();
            site.sound(middle(plan.holes.get(opened)), SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.4f);
        }
        // A door or a melting block lets the light go further.
        if (dirty || t % 10 == 0) dirty |= trace();
        if (dirty || plan.cover != null && t % 3 == 0) paint();
        if (dirty || t % 20 == 0) displays();
        dirty = false;
        melt();
        burn();
        return false;
    }

    private BlockPos middle(Hole hole) {
        BlockPos at = hole.cells().get(hole.cells().size() / 2);
        return new BlockPos(at.getX(), plan.roof - 1, at.getZ());
    }

    private void shutters() {
        for (int i = 0; i < plan.holes.size(); i++) {
            BlockState state = open.contains(i) ? Blocks.AIR.defaultBlockState() : plan.shutter;
            for (BlockPos cell : plan.holes.get(i).cells()) site.set(new BlockPos(cell.getX(), plan.roof, cell.getZ()), state);
        }
        for (BlockPos at : plan.switches) site.set(at, SunParts.SWITCH.get().defaultBlockState().setValue(SunSwitchBlock.READY, next < 0 && open.size() < plan.holes.size()));
        if (next >= 0) site.sound(middle(plan.holes.get(next)), SoundEvents.PISTON_EXTEND, 2f, 0.6f);
    }

    /** From every mirror that light falls on, as far as it goes, and on from the next one it meets. @return whether anything changed */
    private boolean trace() {
        List<Beam> before = List.copyOf(beams);
        beams.clear();
        java.util.Arrays.fill(lit, false);
        List<Integer> todo = new ArrayList<>();
        for (int i = 0; i < ways.length; i++) {
            BlockPos at = plan.mirrors.get(i).pos();
            if (frozen[i] || !underSky(at.getX(), at.getZ())) continue;
            lit[i] = true;
            todo.add(i);
        }
        while (!todo.isEmpty()) {
            int i = todo.removeFirst();
            Vec3 from = Vec3.atCenterOf(plan.mirrors.get(i).pos()), way = way8(ways[i]);
            double far = 0;
            int hit = -1;
            while (far < 60) {
                far += 0.25;
                Vec3 at = from.add(way.scale(far));
                hit = mirrorNear(at, i);
                if (hit >= 0) break;
                if (far > 0.8 && blocks(site.level.getBlockState(BlockPos.containing(site.site.world(at))))) break;
            }
            Vec3 to = hit >= 0 ? Vec3.atCenterOf(plan.mirrors.get(hit).pos()) : from.add(way.scale(far));
            beams.add(new Beam(from, to, i));
            if (hit >= 0 && !lit[hit] && !frozen[hit]) {
                lit[hit] = true;
                todo.add(hit);
            }
        }
        for (int i = 0; i < ways.length; i++) {
            site.set(plan.mirrors.get(i).pos(), SunParts.MIRROR.get().defaultBlockState().setValue(MirrorBlock.WAY, ways[i]).setValue(MirrorBlock.LIT, lit[i]));
        }
        return !beams.equals(before);
    }

    private int mirrorNear(Vec3 at, int not) {
        for (int i = 0; i < ways.length; i++) if (i != not && Vec3.atCenterOf(plan.mirrors.get(i).pos()).distanceTo(at) < 0.7) return i;
        return -1;
    }

    private static Vec3 way8(int way) {
        double a = way * Math.PI / 4;
        return new Vec3(Math.sin(a), 0, -Math.cos(a));
    }

    private boolean underSky(int x, int z) {
        return open.contains(holeOver.getOrDefault(BlockPos.asLong(x, 0, z), -1));
    }

    private boolean column(double x, double y, double z) {
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        Integer down = landing.get(BlockPos.asLong(cx, 0, cz));
        if (down == null || y < down - 0.2 || y > plan.roof || !underSky(cx, cz)) return false;
        return plan.cover == null || !plan.cover.over(site, x, z, 0);
    }

    /** The floor says it all: bright where it burns, warm where it will in a second. */
    private void paint() {
        java.util.Set<Long> now = new java.util.HashSet<>(), soon = new java.util.HashSet<>();
        for (int i = 0; i < plan.holes.size(); i++) {
            if (!open.contains(i) && i != next) continue;
            for (BlockPos cell : plan.holes.get(i).cells()) {
                if (landing.get(BlockPos.asLong(cell.getX(), 0, cell.getZ())) != plan.feet) continue;
                long at = BlockPos.asLong(cell.getX(), plan.feet - 1, cell.getZ());
                boolean covered = plan.cover != null && plan.cover.over(site, cell.getX() + 0.5, cell.getZ() + 0.5, 0);
                if (i != next && !covered) now.add(at);
                else if (i == next || !plan.cover.over(site, cell.getX() + 0.5, cell.getZ() + 0.5, WARNING)) soon.add(at);
            }
        }
        if (!beams.isEmpty()) {
            for (long cell : plan.floor.keySet()) {
                double x = BlockPos.getX(cell) + 0.5, z = BlockPos.getZ(cell) + 0.5;
                if (beams.stream().anyMatch(b -> b.off(x, z) <= BEAM_HALF)) now.add(cell);
            }
        }
        plan.floor.forEach((cell, plain) -> {
            BlockState want = now.contains(cell) ? SunParts.FLOOR_LIT.get().defaultBlockState() : soon.contains(cell) ? SunParts.FLOOR_WARM.get().defaultBlockState() : plain;
            if (shown.put(cell, want) != want) site.set(BlockPos.of(cell), want);
        });
    }

    private void melt() {
        for (Ice ice : plan.ices) {
            if (site.facts().has("melted", ice.id()) || beams.stream().noneMatch(b -> ice.near(b.to()))) continue;
            int ticks = melting.merge(ice.id(), 1, Integer::sum);
            Vec3 at = Vec3.atCenterOf(ice.from()).add(Vec3.atCenterOf(ice.to())).scale(0.5);
            if (ticks % 3 == 0) particles(ParticleTypes.FALLING_WATER, at, 8, 1, 0);
            if (ticks % 6 == 0) particles(ParticleTypes.CLOUD, at, 3, 1, 0.02);
            if (ticks % 8 == 0) site.sound(ice.from(), SoundEvents.FIRE_EXTINGUISH, 0.5f, 1.2f);
            if (ticks == MELT / 2) for (BlockPos p : BlockPos.betweenClosed(ice.from().atY(ice.to().getY()), ice.to())) site.set(p, Blocks.AIR.defaultBlockState());
            if (ticks < MELT) continue;
            site.facts().mark("melted", ice.id());
            clear(ice);
            site.sound(ice.from(), SoundEvents.GLASS_BREAK, 1.6f, 0.7f);
            ice.melted().accept(site);
            dirty = true;
        }
    }

    private void clear(Ice ice) {
        for (BlockPos p : BlockPos.betweenClosed(ice.from(), ice.to())) site.set(p, Blocks.AIR.defaultBlockState());
        dirty = true;
    }

    private void burn() {
        for (LivingEntity one : site.level.getEntitiesOfClass(LivingEntity.class, site.site.world(plan.box), LivingEntity::isAlive)) {
            boolean player = one instanceof ServerPlayer;
            if (player ? one.isSpectator() || ((ServerPlayer) one).isCreative() : one instanceof BossEntity || !KitTargeting.isValidTarget(null, one)) continue;
            int was = heat.getOrDefault(one.getUUID(), 0);
            if (!lit(one.position())) {
                // Out of the light you cool down twice as fast as you warmed up.
                if (was <= 2) heat.remove(one.getUUID());
                else heat.put(one.getUUID(), Math.min(was, PLAYER_GRACE) - 2);
                continue;
            }
            int ticks = was + 1, grace = player ? PLAYER_GRACE : ENEMY_GRACE, every = player ? PLAYER_EVERY : ENEMY_EVERY;
            heat.put(one.getUUID(), ticks);
            if (ticks > 4 && ticks % 3 == 0) {
                site.level.sendParticles(ParticleTypes.SMOKE, one.getX(), one.getY() + one.getBbHeight() * 0.7, one.getZ(), 2, 0.25, 0.3, 0.25, 0.01);
                if (ticks > grace) site.level.sendParticles(ParticleTypes.FLAME, one.getX(), one.getY() + one.getBbHeight() * 0.5, one.getZ(), 2, 0.25, 0.3, 0.25, 0.02);
            }
            if (ticks == 5) site.level.playSound(null, one.blockPosition(), SoundEvents.LAVA_POP, one.getSoundSource(), 0.8f, 1.5f);
            if (ticks < grace || (ticks - grace) % every != 0) continue;
            ServerPlayer by = mover != null && !mover.isRemoved() ? mover : null;
            double amount = player ? PLAYER_DAMAGE : Math.max(ENEMY_DAMAGE, one.getMaxHealth() * ENEMY_SHARE);
            Combat.api().damage(DamageEvent.of(player ? null : by, one, BURN, DamageEvent.Kind.STATUS, amount).noCrit().hitStop(0).proc(0, DamageEvent.MAX_PROC_DEPTH));
            site.level.playSound(null, one.blockPosition(), SoundEvents.FIRE_EXTINGUISH, one.getSoundSource(), 0.4f, 1.6f);
        }
        if (t % 200 == 0) heat.keySet().removeIf(id -> site.level.getEntity(id) == null);
    }

    // ---- The light you see ----------------------------------------------------------------------

    /** Puts right what is there: one box of light for each open hole and one for each mirror that shines. */
    private void displays() {
        for (int i = 0; i < plan.holes.size(); i++) {
            Hole hole = plan.holes.get(i);
            if (!hole.shaft()) continue;
            if (!open.contains(i)) {
                take(shafts, i);
                continue;
            }
            Entity there = shafts.get(i);
            if (there != null && !there.isRemoved()) continue;
            int x0 = hole.cells().stream().mapToInt(BlockPos::getX).min().orElseThrow(), z0 = hole.cells().stream().mapToInt(BlockPos::getZ).min().orElseThrow();
            int x1 = hole.cells().stream().mapToInt(BlockPos::getX).max().orElseThrow(), z1 = hole.cells().stream().mapToInt(BlockPos::getZ).max().orElseThrow();
            shafts.put(i, box("shaft_" + i, SunParts.SHAFT.get(), new Vec3(x0 + 0.02, plan.feet + 0.02, z0 + 0.02), new Vec3(x1 - x0 + 0.96, plan.roof - plan.feet, z1 - z0 + 0.96), 0));
        }
        for (int i = 0; i < ways.length; i++) {
            Entity there = frosts.get(i);
            if (!frozen[i]) take(frosts, i);
            else if (there == null || there.isRemoved()) frosts.put(i, box("frost_" + i, Blocks.PACKED_ICE, Vec3.atLowerCornerOf(plan.mirrors.get(i).pos()).subtract(0.25, 0.1, 0.25), new Vec3(1.5, 1.5, 1.5), 0));
        }
        for (int i = 0; i < ways.length; i++) {
            int mirror = i;
            Beam beam = beams.stream().filter(b -> b.mirror() == mirror).findFirst().orElse(null);
            Entity there = rays.get(i);
            if (beam == null) {
                take(rays, i);
                continue;
            }
            // Along the block's own north, with its middle where the mirror is.
            Vec3 size = new Vec3(BEAM_HALF * 2 - 0.1, BEAM_HIGH - 0.1, beam.from().distanceTo(beam.to()));
            Vec3 at = new Vec3(beam.from().x, plan.feet + 0.03, beam.from().z);
            if (there == null || there.isRemoved()) rays.put(i, box("ray_" + i, SunParts.BEAM.get(), at, size, ways[i]));
            else if (!beam.equals(drawn.get(i))) shape(there, size, ways[i], 3);
            drawn.put(i, beam);
        }
    }

    private void take(Map<Integer, Entity> from, int i) {
        Entity gone = from.remove(i);
        if (gone != null) gone.discard();
    }

    private void sleep() {
        shafts.values().forEach(Entity::discard);
        rays.values().forEach(Entity::discard);
        frosts.values().forEach(Entity::discard);
        shafts.clear();
        rays.clear();
        frosts.clear();
        drawn.clear();
    }

    private @Nullable Entity box(String name, Block block, Vec3 at, Vec3 size, int way) {
        String id = "sun_" + plan.id + "_" + name;
        // One that went to sleep with its chunk and came back is nobody's any more.
        site.hide(id);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(block.defaultBlockState()));
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 15);
        tag.put("brightness", light);
        tag.putFloat("view_range", 4f);
        tag.put("transformation", block == SunParts.BEAM.get() ? lying(size, way) : transformation(Vec3.ZERO, size, 0));
        return site.spawnDisplay(tag, "kc_show_" + id, at);
    }

    private static CompoundTag lying(Vec3 size, int way) {
        double a = way * Math.PI / 4;
        // The corner of the box, turned about the mirror.
        double x = -size.x / 2, z = -size.z;
        return transformation(new Vec3(x * Math.cos(a) - z * Math.sin(a), 0, x * Math.sin(a) + z * Math.cos(a)), size, -a);
    }

    private static CompoundTag transformation(Vec3 move, Vec3 size, double yaw) {
        CompoundTag out = new CompoundTag();
        out.put("translation", floats(move.x, move.y, move.z));
        out.put("scale", floats(size.x, size.y, size.z));
        out.put("left_rotation", floats(0, Math.sin(yaw / 2), 0, Math.cos(yaw / 2)));
        out.put("right_rotation", floats(0, 0, 0, 1));
        return out;
    }

    private static ListTag floats(double... values) {
        ListTag out = new ListTag();
        for (double value : values) out.add(FloatTag.valueOf((float) value));
        return out;
    }

    private void shape(Entity display, Vec3 size, int way, int ticks) {
        CompoundTag tag = display.saveWithoutId(new CompoundTag());
        tag.put("transformation", lying(size, way));
        tag.putInt("interpolation_duration", ticks);
        tag.putInt("start_interpolation", 0);
        display.load(tag);
    }
}
