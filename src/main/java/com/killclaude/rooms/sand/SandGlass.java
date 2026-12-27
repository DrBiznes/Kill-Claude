package com.killclaude.rooms.sand;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.IntToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A round floor of sand that sinks and fills again with everyone on it, in a running level. The level says where it is with
 * {@link #author} and drives it with {@link #run}; the wheels on its walls drive it by themselves until {@link #onWheel} says otherwise.
 * Heights are in blocks over the lowest. Server thread only.
 */
public final class SandGlass {
    /** What a wheel does by itself: brings the sand to {@code station}, or to {@code other} if it is there already. */
    public record Wheel(Vec3 middle, Direction faces, double station, double other) {}

    /**
     * @param id     its name within the level
     * @param x      the middle, and {@code z} too: 0.5 for the middle of a block
     * @param low    feet on the lowest sand. There has to be a floor under that
     * @param high   feet on the highest
     * @param radius how far the sand reaches at a block's height. It only ever takes the place of air
     * @param start  how high it stands when the party comes
     * @param ring   a dark ring this far from the middle, always on top, or 0
     * @param spout  the block it pours out of when it fills, over the middle, or null if it comes from below
     * @param speed  blocks a second when a wheel is turned
     */
    public record Shape(String id, double x, double z, int low, int high, IntToDoubleFunction radius, double start, double ring, @Nullable Integer spout, double speed, List<Wheel> wheels) {}

    private record Column(int x, int z, double out, double jitter, boolean mark, boolean middle, boolean[] mine) {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final int AWAY = 20;

    private final LiveSite live;
    private final Shape shape;
    private final List<Column> columns = new ArrayList<>();
    /** What each column shows, in quarters. */
    private final int[] shown;
    private final SandWheel[] wheels;
    private Map<BlockPos, BlockState> things = Map.of();
    private double height, to, perTick;
    /** Below 0 its middle runs ahead downwards, above 0 it heaps up there. 0 at rest. */
    private double lean;
    private boolean pours, hands;
    private @Nullable BiConsumer<ServerPlayer, Integer> onWheel;
    private int ticks;

    /** Puts the sand into the level as it is before anybody comes, and has it ready in every run. Call it when the walls stand. */
    public static void author(Site site, Sculpt s, Shape shape) {
        for (Column column : columns(site, shape)) {
            for (int y = shape.low; y < shape.high; y++) {
                BlockState state = state(column, y - shape.low, (int) Math.round(shape.start * 4));
                if (column.mine[y - shape.low] && !state.isAir()) s.set(column.x, y, column.z, state);
            }
        }
        site.onSetup.add(live -> {
            SandGlass glass = new SandGlass(live, shape);
            live.memory().put(key(shape.id), glass);
            glass.tick();
        });
    }

    private static String key(String id) {
        return "sand_" + id;
    }

    public static SandGlass of(LiveSite live, String id) {
        SandGlass glass = (SandGlass) live.memory().get(key(id));
        if (glass == null) throw new IllegalArgumentException(live.site.id + " has no sand " + id);
        return glass;
    }

    private static List<Column> columns(Site site, Shape shape) {
        double wide = 0;
        for (int y = shape.low; y < shape.high; y++) wide = Math.max(wide, shape.radius.applyAsDouble(y));
        List<Column> out = new ArrayList<>();
        int r = (int) Math.ceil(wide) + 1, mx = Mth.floor(shape.x), mz = Mth.floor(shape.z);
        for (int x = mx - r; x <= mx + r; x++) {
            for (int z = mz - r; z <= mz + r; z++) {
                double d = Math.hypot(x + 0.5 - shape.x, z + 0.5 - shape.z);
                boolean[] mine = new boolean[shape.high - shape.low];
                boolean any = false;
                for (int i = 0; i < mine.length; i++) {
                    BlockState there = site.authored(new BlockPos(x, shape.low + i, z));
                    mine[i] = d <= shape.radius.applyAsDouble(shape.low + i) && (there == null || there.isAir() || there.getBlock() instanceof SinkSandBlock);
                    any |= mine[i];
                }
                double jitter = Math.floorMod(x * 7 + z * 13, 11) / 11.0;
                if (any) out.add(new Column(x, z, Math.min(1, d / wide), jitter, shape.ring > 0 && Math.abs(d - shape.ring) < 0.55, x == mx && z == mz, mine));
            }
        }
        return out;
    }

    private SandGlass(LiveSite live, Shape shape) {
        this.live = live;
        this.shape = shape;
        columns.addAll(columns(live.site, shape));
        shown = new int[columns.size()];
        java.util.Arrays.fill(shown, (int) Math.round(shape.start * 4));
        wheels = new SandWheel[shape.wheels.size()];
        height = to = shape.start;
    }

    // ---- For whoever drives it ---------------------------------------------------------------------

    /** Blocks over the lowest, now. */
    public double height() {
        return height;
    }

    public double top() {
        return shape.high - shape.low;
    }

    public boolean moving() {
        return height != to;
    }

    /** Sinks or fills to a height, in this many ticks from now. */
    public void run(double to, int ticks) {
        this.to = Mth.clamp(to, 0, top());
        perTick = Math.abs(this.to - height) / Math.max(1, ticks);
    }

    /** At the pace of its wheels. */
    public void run(double to) {
        run(to, (int) Math.round(Math.abs(Mth.clamp(to, 0, top()) - height) / shape.speed * 20));
    }

    public void stop() {
        to = height;
    }

    /** At once, for a level that is being set up. */
    public void put(double height) {
        this.height = to = Mth.clamp(height, 0, top());
        lean = 0;
        show();
    }

    /** Who turned which wheel. The wheels no longer do anything by themselves; null gives them back. */
    public void onWheel(@Nullable BiConsumer<ServerPlayer, Integer> told) {
        onWheel = told;
    }

    /** A boss has it: {@link #handsOff} says so to whatever else the level does with the sand. */
    public void hands(boolean off) {
        hands = off;
    }

    public boolean handsOff() {
        return hands;
    }

    /** Turns a wheel as if this player had hit it. */
    public void turn(int wheel, ServerPlayer player) {
        if (wheels[wheel] != null) wheels[wheel].turn(player);
    }

    /** What stands in the sand and keeps its place while it moves. The next call takes the last one's away. */
    public void things(Map<BlockPos, BlockState> cells) {
        Map<BlockPos, BlockState> before = things;
        things = Map.copyOf(cells);
        Map<Long, Integer> index = new HashMap<>();
        for (int i = 0; i < shown.length; i++) index.put(BlockPos.asLong(columns.get(i).x, 0, columns.get(i).z), i);
        Set<BlockPos> changed = new HashSet<>(before.keySet());
        changed.addAll(things.keySet());
        for (BlockPos at : changed) {
            BlockState state = things.get(at);
            if (state != null) {
                live.set(at, state);
                continue;
            }
            Integer i = index.get(BlockPos.asLong(at.getX(), 0, at.getZ()));
            int up = at.getY() - shape.low;
            boolean sand = i != null && up >= 0 && up < shape.high - shape.low && columns.get(i).mine[up];
            live.set(at, sand ? state(columns.get(i), up, shown[i]) : live.site.authored(at) == null ? AIR : live.site.authored(at));
        }
    }

    // ---- Running -----------------------------------------------------------------------------------

    private static BlockState state(Column column, int up, int quarters) {
        int parts = quarters - up * 4;
        return parts <= 0 ? AIR : SandModule.SAND.get().defaultBlockState().setValue(SinkSandBlock.PARTS, Math.min(4, parts)).setValue(SinkSandBlock.MARK, column.mark);
    }

    private void tick() {
        // While nobody is in the level it stands still.
        if (live.playersHere().isEmpty()) {
            live.after(AWAY, this::tick);
            return;
        }
        live.after(1, this::tick);
        ticks++;
        if (ticks % 10 == 0) hang();
        if (height == to && lean == 0 && !pours) return;
        double way = Math.signum(to - height);
        height = Math.abs(to - height) <= perTick ? to : height + way * perTick;
        lean = Mth.approach((float) lean, (float) way, 0.1f);
        show();
        pour(way > 0);
        if (way != 0) fx(way);
        if (way > 0) items();
    }

    /** What lies about comes up too. An item stuck in a block asks no block what to do, so it is done here. */
    private void items() {
        AABB all = live.site.world(new AABB(shape.x - 17, shape.low, shape.z - 17, shape.x + 17, shape.high, shape.z + 17));
        for (ItemEntity item : live.level.getEntitiesOfClass(ItemEntity.class, all)) {
            if (live.level.getBlockState(item.blockPosition()).getBlock() instanceof SinkSandBlock) SinkSandBlock.raise(live.level, item.blockPosition(), item);
        }
    }

    private void show() {
        // Twice as fast is not twice as many blocks: it goes in halves then.
        boolean coarse = perTick * 4 > 0.45 && height != to;
        int most = (int) Math.round(top() * 4);
        for (int i = 0; i < shown.length; i++) {
            Column column = columns.get(i);
            double ahead = lean * ((1 - column.out) * (lean < 0 ? 3 : 2) + column.jitter);
            int want = Mth.clamp((int) Math.round(height * 4 + ahead), 0, most);
            if (coarse) want &= ~1;
            if (want == shown[i]) continue;
            int from = Math.min(want, shown[i]) / 4, end = (Math.max(want, shown[i]) + 3) / 4;
            shown[i] = want;
            for (int up = from; up < end; up++) {
                BlockPos at = new BlockPos(column.x, shape.low + up, column.z);
                if (column.mine[up] && !things.containsKey(at)) live.set(at, state(column, up, want));
            }
        }
    }

    /** The thread of sand from the spout to the heap under it. */
    private void pour(boolean on) {
        if (shape.spout == null || !on && !pours) return;
        pours = on;
        BlockState stream = SandModule.STREAM.get().defaultBlockState();
        for (int i = 0; i < shown.length; i++) {
            Column column = columns.get(i);
            if (!column.middle) continue;
            for (int y = shape.low + (shown[i] + 3) / 4; y <= shape.spout; y++) {
                BlockPos at = new BlockPos(column.x, y, column.z);
                if (things.containsKey(at)) continue;
                live.set(at, on ? stream : AIR);
            }
        }
    }

    private void fx(double way) {
        if (ticks % 4 != 0) return;
        ServerLevel level = live.level;
        Vec3 middle = live.site.world(new Vec3(shape.x, shape.low + height, shape.z));
        double wide = shape.radius.applyAsDouble(Math.min(shape.high - 1, shape.low + (int) height));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), middle.x, middle.y + 0.2, middle.z, 14, wide * 0.4, 0.1, wide * 0.4, 0.02);
        level.playSound(null, BlockPos.containing(middle), SoundEvents.SAND_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1.6f, way < 0 ? 0.55f : 0.8f);
    }

    /** A wheel isn't saved with its chunk, so it is hung up again when it is missing. */
    private void hang() {
        for (int i = 0; i < wheels.length; i++) {
            Wheel wheel = shape.wheels.get(i);
            Vec3 at = live.site.world(wheel.middle);
            if (wheels[i] != null && !wheels[i].isRemoved() || !live.level.isLoaded(BlockPos.containing(at)) || live.playersHere().stream().noneMatch(p -> p.position().closerThan(at, 80))) continue;
            int index = i;
            wheels[i] = SandWheel.hang(live.level, at, wheel.faces, player -> turned(index, player));
            wheels[i].addTag(Site.RUN_TAG);
        }
    }

    private void turned(int index, ServerPlayer player) {
        if (onWheel != null) {
            onWheel.accept(player, index);
            return;
        }
        Wheel wheel = shape.wheels.get(index);
        run(Math.abs(height - wheel.station) > 0.3 ? wheel.station : wheel.other);
    }
}
