package com.killclaude.rooms.content.cold_storage;

import com.killclaude.rooms.content.cold_storage.PoolMap.Cell;
import com.killclaude.rooms.content.cold_storage.PoolMap.Load;
import com.killclaude.rooms.content.cold_storage.PoolMap.State;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Prop;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One of Thaw's pools in a running level (docs/layers/cold_storage/README.md §4d). The rules are {@link PoolMap}'s; this moves the water,
 * the ice and the loads, and tells the level when every plate is down. Server thread only.
 */
public final class PoolPlay {
    /**
     * @param x,z    the lowest corner of the grid; its first row is the far one, at the highest z
     * @param feet   where people stand round it. The highest ice is a block lower
     * @param climbs whether the water moves by itself, or stands at the top
     * @param out    the door it opens
     */
    public record Pool(String id, PoolMap map, int x, int feet, int z, boolean climbs, List<BlockPos> levers, List<Direction> leverFaces, BlockPos reset, String out) {
        int bottom() {
            return feet - map.high - 1;
        }

        public BlockPos corner(int col, int row, int up) {
            return new BlockPos(x + col * 2, bottom() + up, z + (map.rows - 1 - row) * 2);
        }

        /** Room for the whole of it and a little over the rim. */
        AABB room() {
            return Site.box(x - 6, bottom() - 1, z - 12, x + map.cols * 2 + 5, feet + 8, z + map.rows * 2 + 11);
        }
    }

    /** Ticks for each block the water climbs or falls, how long it waits at either end, and ticks a load needs for each cell. */
    static final int STEP = 20;
    private static final int REST = 40, GLIDE = 3;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), WATER = Blocks.WATER.defaultBlockState(), ICE = Blocks.ICE.defaultBlockState();
    static final BlockState PLATE = Blocks.CHISELED_COPPER.defaultBlockState(), LIT = Blocks.OCHRE_FROGLIGHT.defaultBlockState();

    private final LiveSite live;
    private final Pool pool;
    private final PoolMap map;
    private State state;
    private final int[] levels, way, waits;
    private final Prop[] props;
    private final Map<BlockPos, BlockState> shown = new HashMap<>();
    private final boolean[] down;
    private int busy;

    private PoolPlay(LiveSite live, Pool pool) {
        this.live = live;
        this.pool = pool;
        this.map = pool.map;
        this.state = map.start();
        this.levels = new int[map.zones];
        this.way = new int[map.zones];
        this.waits = new int[map.zones];
        Arrays.fill(levels, map.high);
        Arrays.fill(way, -1);
        Arrays.fill(waits, REST);
        this.props = new Prop[map.starts.size()];
        this.down = new boolean[map.plates.size()];
        shown.putAll(blocks(pool, state, levels));
    }

    public static PoolPlay of(LiveSite live, String id) {
        return (PoolPlay) live.memory().get("pool_" + id);
    }

    // ---- Building it -----------------------------------------------------------------------------------

    /** Digs the pool into a floor that is there already, and has it ready in every run. */
    static void author(Site site, Sculpt s, Pool pool) {
        PoolMap map = pool.map;
        int x1 = pool.x + map.cols * 2 - 1, z1 = pool.z + map.rows * 2 - 1, bottom = pool.bottom();
        s.box(pool.x - 2, bottom - 2, pool.z - 2, x1 + 2, pool.feet - 2, z1 + 2, Blocks.POLISHED_DEEPSLATE);
        for (int row = 0; row < map.rows; row++) {
            for (int col = 0; col < map.cols; col++) {
                Cell cell = map.cell(col, row);
                BlockPos at = pool.corner(col, row, 0);
                int px = at.getX(), pz = at.getZ();
                if (!map.wet(col, row)) {
                    boolean rock = cell.h() > map.high + 1;
                    s.box(px, bottom - 1, pz, px + 1, bottom + cell.h() - 1, pz + 1, rock ? Blocks.STONE : Blocks.SNOW_BLOCK);
                    if (rock) s.box(px, bottom + cell.h() - 1, pz, px + 1, bottom + cell.h() - 1, pz + 1, Blocks.SNOW_BLOCK);
                    continue;
                }
                // A plate's height is painted all the way down the ledge it is on.
                if (cell.h() > 0) s.box(px, bottom, pz, px + 1, bottom + cell.h() - 1, pz + 1, cell.plate() ? band(cell.h()) : Blocks.STONE.defaultBlockState());
                BlockState top = cell.plate() ? PLATE : cell.grip() ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                s.box(px, bottom + cell.h() - 1, pz, px + 1, bottom + cell.h() - 1, pz + 1, top);
                s.clear(px, bottom + cell.h(), pz, px + 1, pool.feet + 1, pz + 1);
            }
        }
        // Lamps in the sides, one in each corner of the bottom, and a stripe where each plate's ledge is.
        for (int row = 1; row < map.rows; row += 3) {
            for (int px : new int[] {pool.x - 1, x1 + 1}) {
                int pz = pool.corner(0, row, 0).getZ();
                s.set(px, bottom + 1, pz, Blocks.OCHRE_FROGLIGHT);
            }
        }
        for (int[] plate : map.plates) {
            int h = map.cell(plate[0], plate[1]).h();
            if (h == 0) continue;
            for (int pz = pool.z - 1; pz <= z1 + 1; pz++) for (int px : new int[] {pool.x - 1, x1 + 1}) if (!s.v.at(px, bottom + h - 1, pz).is(Blocks.OCHRE_FROGLIGHT)) s.set(px, bottom + h - 1, pz, band(h));
        }
        // Out of the empty pool, in notches so that no load ever meets a ladder.
        for (int row : map.zones == 1 ? new int[] {map.rows / 2} : new int[] {2, map.rows - 3}) {
            for (int side : new int[] {-1, 1}) {
                int px = side < 0 ? pool.x - 1 : x1 + 1, pz = pool.corner(0, row, 0).getZ();
                if (!map.wet(side < 0 ? 0 : map.cols - 1, row)) continue;
                for (int y = bottom; y < pool.feet; y++) s.set(px, y, pz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, side < 0 ? Direction.EAST : Direction.WEST));
            }
        }
        State start = map.start();
        int[] levels = new int[map.zones];
        Arrays.fill(levels, map.high);
        blocks(pool, start, levels).forEach((at, block) -> s.set(at.getX(), at.getY(), at.getZ(), block));
        for (int i = 0; i < pool.levers.size(); i++) {
            BlockPos at = pool.levers.get(i);
            s.set(at.getX(), at.getY(), at.getZ(), PoolBlocks.lever(pool.leverFaces.get(i), true));
            site.interacts.add(new Site.Interact(pool.id + "_lever_" + i, at, (live, player) -> of(live, pool.id).flip()));
        }
        s.set(pool.reset.getX(), pool.reset.getY() - 1, pool.reset.getZ(), Blocks.POLISHED_DEEPSLATE);
        s.set(pool.reset.getX(), pool.reset.getY(), pool.reset.getZ(), Blocks.BIRCH_BUTTON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        site.interacts.add(new Site.Interact(pool.id + "_reset", pool.reset, (live, player) -> of(live, pool.id).again()));
        site.onSetup.add(live -> {
            PoolPlay play = new PoolPlay(live, pool);
            live.memory().put("pool_" + pool.id, play);
            for (int row = 0; row < map.rows; row++) for (int col = 0; col < map.cols; col++) {
                if (!map.wet(col, row)) continue;
                for (int up = 0; up <= map.high + 2; up++) for (int i = 0; i < 4; i++) live.onClick(pool.corner(col, row, up).offset(i & 1, 0, i >> 1), play::pushed);
            }
            if (live.facts().has("thaw", pool.id)) live.openDoor(pool.out);
            play.tick();
        });
    }

    private static BlockState band(int h) {
        return (h > 3 ? Blocks.ORANGE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE).defaultBlockState();
    }

    /** Everything in the pool that is not ground, as it is now. */
    private static Map<BlockPos, BlockState> blocks(Pool pool, State state, int[] levels) {
        PoolMap map = pool.map;
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (int row = 0; row < map.rows; row++) {
            for (int col = 0; col < map.cols; col++) {
                if (!map.wet(col, row)) continue;
                Cell cell = map.cell(col, row);
                int level = levels[cell.zone()];
                for (int up = cell.h(); up <= map.high + 2; up++) {
                    BlockState block = up >= level ? AIR : up == level - 1 && state.frozen() == cell.zone() ? ICE : WATER;
                    for (int i = 0; i < 4; i++) out.put(pool.corner(col, row, up).offset(i & 1, 0, i >> 1), block);
                }
            }
        }
        for (int l = 0; l < state.loads().size(); l++) {
            Load load = state.loads().get(l);
            int foot = foot(map, state.loads(), load, l, levels);
            for (int i = 0; i < 8; i++) out.put(pool.corner(load.col(), load.row(), foot + (i >> 2)).offset(i & 1, 0, i >> 1 & 1), PoolBlocks.LOAD.get().defaultBlockState());
        }
        return out;
    }

    private static int foot(PoolMap map, List<Load> loads, Load load, int index, int[] levels) {
        return load.z() == PoolMap.AFLOAT ? map.rests(loads, index, levels[map.cell(load.col(), load.row()).zone()]) : load.z();
    }

    // ---- What a player does ----------------------------------------------------------------------------

    /** The one lever of the room: the only zone freezes or thaws, or the two change places. */
    void flip() {
        if (busy > 0) return;
        if (map.zones == 2) {
            int next = 1 - state.frozen();
            state = map.freeze(state, next, levels[next]);
            thawed(1 - next);
            freezes(next);
        } else if (state.frozen() == 0) {
            state = afloat(new State(-1, levels[0], state.loads()));
            thawed(0);
        } else {
            state = map.freeze(state, 0, levels[0]);
            freezes(0);
        }
        cue(state.frozen() >= 0 && map.zones == 1);
        show();
    }

    /** With the only zone thawed, what floats goes with the water and what is heavy goes down. */
    private State afloat(State s) {
        List<Load> loads = new ArrayList<>();
        for (int i = 0; i < s.loads().size(); i++) {
            Load l = s.loads().get(i);
            int ground = map.cell(l.col(), l.row()).h();
            loads.add(new Load(l.col(), l.row(), map.floats.get(i) ? PoolMap.AFLOAT : ground));
        }
        return new State(s.frozen(), s.level(), List.copyOf(loads));
    }

    private void thawed(int zone) {
        waits[zone] = pool.climbs ? REST / 2 : 0;
        if (levels[zone] == 0) way[zone] = 1;
        if (levels[zone] == map.high) way[zone] = -1;
    }

    /** Nobody is shut in under the ice: it lifts them. */
    private void freezes(int zone) {
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            int col = Math.floorDiv((int) Math.floor(at.x) - pool.x, 2), row = map.rows - 1 - Math.floorDiv((int) Math.floor(at.z) - pool.z, 2);
            if (col < 0 || row < 0 || col >= map.cols || row >= map.rows || !map.wet(col, row) || map.cell(col, row).zone() != zone) continue;
            double top = pool.bottom() + Math.max(levels[zone], map.cell(col, row).h());
            for (int i = 0; i < state.loads().size(); i++) {
                Load l = state.loads().get(i);
                if (l.col() == col && l.row() == row) top = Math.max(top, pool.bottom() + foot(map, state.loads(), l, i, levels) + 2);
            }
            if (at.y < top - 0.01) live.run.teleport(player, live.site.world(new Vec3(at.x, top + 0.05, at.z)), player.getYRot());
        }
    }

    private void cue(boolean cold) {
        BlockPos middle = pool.corner(map.cols / 2, map.rows / 2, map.high);
        live.sound(middle, cold || map.zones == 2 ? SoundEvents.GLASS_PLACE : SoundEvents.BUCKET_EMPTY, 1.4f, cold ? 0.7f : 0.85f);
        if (map.zones == 2) live.sound(middle, SoundEvents.BUCKET_EMPTY, 1.2f, 0.85f);
        Vec3 at = live.site.world(Vec3.atLowerCornerOf(middle));
        live.level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.6, at.z, 40, map.cols * 0.6, 0.3, map.rows * 0.6, 0.02);
        for (int i = 0; i < pool.levers.size(); i++) live.set(pool.levers.get(i), PoolBlocks.lever(pool.leverFaces.get(i), state.frozen() == 0));
    }

    /** Somebody hit or used a load: it goes away from them. */
    private void pushed(ServerPlayer player) {
        Vec3 from = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin)), eye = from.add(0, player.getEyeHeight(), 0), look = player.getLookAngle();
        int hit = -1;
        double best = 9;
        for (int i = 0; i < state.loads().size(); i++) {
            Vec3 corner = Vec3.atLowerCornerOf(corner(i));
            var at = new AABB(corner, corner.add(2, 2, 2)).inflate(0.05).clip(eye, eye.add(look.scale(7)));
            if (at.isPresent() && at.get().distanceTo(eye) < best) {
                best = at.get().distanceTo(eye);
                hit = i;
            }
        }
        if (hit < 0) return;
        Vec3 middle = Vec3.atLowerCornerOf(corner(hit)).add(1, 0, 1), away = middle.subtract(from);
        boolean alongX = Math.abs(away.x) > Math.abs(away.z);
        // Rows count towards the way in.
        push(hit, alongX ? (int) Math.signum(away.x) : 0, alongX ? 0 : -(int) Math.signum(away.z));
    }

    /** @return whether it went anywhere */
    boolean push(int load, int dx, int dz) {
        if (busy > 0) return false;
        Load was = state.loads().get(load);
        State next = map.push(state, load, dx, dz);
        BlockPos from = corner(load);
        if (next.equals(state)) {
            live.sound(from, map.floats.get(load) ? SoundEvents.BARREL_CLOSE : SoundEvents.ANVIL_HIT, 0.7f, 0.6f);
            return false;
        }
        state = next;
        Load now = state.loads().get(load);
        int cells = Math.abs(now.col() - was.col()) + Math.abs(now.row() - was.row()), ticks = Math.max(4, cells * GLIDE);
        busy = ticks;
        live.sound(from, SoundEvents.GLASS_STEP, 1.2f, 0.5f);
        clearWay(was, now);
        show();
        // Along the ice first; what falls off its end falls at the end.
        pose(load, new Load(now.col(), now.row(), was.z()), ticks);
        live.after(ticks, () -> {
            pose(load, null, 5);
            live.sound(corner(load), map.floats.get(load) ? SoundEvents.WOOD_PLACE : SoundEvents.ANVIL_LAND, 0.8f, 0.7f);
            check();
        });
        return true;
    }

    /** Whoever stands in the way of a load is put on top of where it stops, unhurt. */
    private void clearWay(Load was, Load now) {
        BlockPos a = pool.corner(Math.min(was.col(), now.col()), Math.max(was.row(), now.row()), was.z()), b = pool.corner(Math.max(was.col(), now.col()), Math.min(was.row(), now.row()), was.z());
        AABB lane = live.site.world(Site.box(a.getX(), a.getY(), a.getZ(), b.getX() + 1, a.getY() + 1, b.getZ() + 1));
        BlockPos start = pool.corner(was.col(), was.row(), was.z());
        AABB behind = live.site.world(Site.box(start.getX(), start.getY(), start.getZ(), start.getX() + 1, start.getY() + 1, start.getZ() + 1));
        for (ServerPlayer player : live.playersHere()) {
            if (!player.getBoundingBox().intersects(lane) || player.getBoundingBox().intersects(behind)) continue;
            BlockPos end = pool.corner(now.col(), now.row(), was.z() + 2);
            live.run.teleport(player, live.site.world(new Vec3(end.getX() + 1, end.getY() + 0.05, end.getZ() + 1)), player.getYRot());
        }
    }

    /** Everything as it was when the party came in. The door stays open once it is. */
    void again() {
        if (busy > 0) return;
        state = map.start();
        Arrays.fill(levels, map.high);
        Arrays.fill(way, -1);
        Arrays.fill(waits, REST);
        freezes(0);
        cue(true);
        show();
        for (int i = 0; i < props.length; i++) pose(i, null, 10);
    }

    // ---- Running ---------------------------------------------------------------------------------------

    private void tick() {
        AABB room = live.site.world(pool.room());
        List<ServerPlayer> here = live.playersHere();
        if (here.stream().noneMatch(p -> room.contains(p.position()))) {
            live.after(10, this::tick);
            return;
        }
        live.after(1, this::tick);
        if (busy > 0) busy--;
        boolean moved = false;
        for (int zone = 0; zone < map.zones; zone++) {
            if (zone == state.frozen() || !pool.climbs || --waits[zone] > 0) continue;
            levels[zone] += way[zone];
            waits[zone] = STEP;
            if (levels[zone] <= 0 || levels[zone] >= map.high) {
                way[zone] = levels[zone] <= 0 ? 1 : -1;
                waits[zone] = REST;
            }
            moved = true;
        }
        if (moved) {
            show();
            BlockPos middle = pool.corner(map.cols / 2, map.rows / 2, 1);
            live.sound(middle, SoundEvents.WATER_AMBIENT, 0.8f, 0.7f + 0.1f * levels[map.zones == 1 ? 0 : 1 - Math.max(0, state.frozen())]);
            for (int i = 0; i < props.length; i++) if (state.loads().get(i).z() == PoolMap.AFLOAT) pose(i, null, STEP);
        }
        for (int i = 0; i < props.length; i++) {
            if (props[i] != null && !props[i].gone()) continue;
            int load = i;
            props[i] = Prop.block(live, "pool_" + pool.id + "_" + i, (map.floats.get(i) ? PoolBlocks.BARREL : PoolBlocks.WEIGHT).get().defaultBlockState(),
                    Vec3.atLowerCornerOf(pool.corner(map.starts.get(i)[0], map.starts.get(i)[1], map.high)), new Vector3f(1));
            live.after(2, () -> pose(load, null, 0));
        }
        if (busy == 0) check();
    }

    private BlockPos corner(int load) {
        Load l = state.loads().get(load);
        return pool.corner(l.col(), l.row(), foot(map, state.loads(), l, load, levels));
    }

    /** Moves the picture of a load to where it is, or to {@code at} first. */
    private void pose(int load, @Nullable Load at, int ticks) {
        if (props[load] == null) return;
        Load l = at == null ? state.loads().get(load) : at;
        Vec3 to = Vec3.atLowerCornerOf(pool.corner(l.col(), l.row(), foot(map, state.loads(), l, load, levels)));
        // It lies in the water a little, where there is some under it.
        boolean swims = l.z() == PoolMap.AFLOAT && foot(map, state.loads(), l, load, levels) > map.cell(l.col(), l.row()).h();
        props[load].pose(swims ? to.add(0, -0.4, 0) : to, new Quaternionf(), new Vector3f(1), ticks);
    }

    private void show() {
        Map<BlockPos, BlockState> want = blocks(pool, state, levels);
        want.forEach((at, block) -> {
            if (shown.put(at, block) != block) live.set(at, block);
        });
        // Water that is put down plans to flow. In here it only does what the pump says.
        BlockPos a = live.site.world(new BlockPos(pool.x - 1, pool.bottom() - 1, pool.z - 1)), b = live.site.world(new BlockPos(pool.x + map.cols * 2, pool.feet + 2, pool.z + map.rows * 2));
        live.level.getFluidTicks().clearArea(BoundingBox.fromCorners(a, b));
        // Heavy things go down as soon as they are let go, and nothing is drawn where it no longer is.
        if (busy == 0) for (int i = 0; i < props.length; i++) if (state.loads().get(i).z() != PoolMap.AFLOAT) pose(i, null, 12);
    }

    /** Lights each plate that is held, and opens the door the first time all of them are. */
    private void check() {
        int held = 0;
        for (int i = 0; i < down.length; i++) {
            boolean is = holds(i);
            if (is) held++;
            if (is == down[i]) continue;
            down[i] = is;
            int[] at = map.plates.get(i);
            BlockPos corner = pool.corner(at[0], at[1], map.cell(at[0], at[1]).h() - 1);
            for (int c = 0; c < 4; c++) live.set(corner.offset(c & 1, 0, c >> 1), is ? LIT : PLATE);
            live.sound(corner, is ? SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON : SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF, 1.4f, is ? 0.8f : 0.6f);
        }
        if (held == down.length && live.facts().mark("thaw", pool.id)) live.openDoor(pool.out);
    }

    private boolean holds(int plate) {
        int[] at = map.plates.get(plate);
        for (int i = 0; i < state.loads().size(); i++) {
            Load l = state.loads().get(i);
            if (l.col() == at[0] && l.row() == at[1] && map.floats.get(i).equals(map.plateFloats.get(plate)) && foot(map, state.loads(), l, i, levels) == map.cell(at[0], at[1]).h()) return true;
        }
        return false;
    }

    // ---- For tests and the robot -----------------------------------------------------------------------

    public State state() {
        return state;
    }

    public int level(int zone) {
        return levels[zone];
    }

    public boolean busy() {
        return busy > 0;
    }

    public Pool pool() {
        return pool;
    }
}
