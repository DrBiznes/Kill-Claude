package com.killclaude.rooms.content.cache;

import com.killclaude.KcIds;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Full-size tide ring basin for The Cache (radius 46..57, 4 moving layers) with a dry south causeway,
 * a tide wheel stand-in, and a live floating server tick-time readout.
 */
@PlaygroundStation
public final class CacheTidePlot extends BasicStation {
    private static final int SIZE = 122;
    private static final int HEIGHT = 12;
    private static final int CENTER_X = 61;
    private static final int CENTER_Z = 61;
    private static final int FLOOR_OFFSET_Y = 1;
    private static final int LOW_OFFSET = 1;
    private static final int DECK_OFFSET = 6;
    private static final int WHEEL_DX = 7;
    private static final int WHEEL_DZ = 58;
    private static final int INNER_R2 = Tide.INNER_RADIUS * Tide.INNER_RADIUS;
    private static final int OUTER_R2 = (int) ((Tide.OUTER_RADIUS - 0.5) * (Tide.OUTER_RADIUS - 0.5));

    private static final String RING_ID = "playground_tide";
    private static final String LABEL_TAG = "kc_cache_tide_label";
    private static final int LABEL_BACKGROUND = 0xEB1F1E1D;

    private static @Nullable CacheTidePlot instance;
    private static boolean initialized;
    private @Nullable String lastLabel;

    public CacheTidePlot() {
        super("cache_tide", "THE CACHE: TIDE", District.PLOTS, 35, Blocks.PRISMARINE);
        instance = this;
    }

    public static void init() {
        if (initialized) return;
        initialized = true;
        NeoForge.EVENT_BUS.addListener(CacheTidePlot::onUseWheel);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            if (instance != null) instance.lastLabel = null;
        });
    }

    private static void onUseWheel(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.dimension() != KcIds.PLAYGROUND || instance == null) return;
        Plot plot = PlaygroundBuilder.plot(instance);
        if (plot == null) return;
        BlockPos wheelBase = wheelBase(plot);
        BlockPos clicked = event.getPos();
        if (!clicked.equals(wheelBase) && !clicked.equals(wheelBase.above())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            instance.toggle(player);
        }
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(SIZE, HEIGHT, SIZE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("toggle", "Turn Tide", "low <-> high", this::toggle),
                StationButton.action("high", "High Tide", "rise 4 layers", this::high),
                StationButton.action("low", "Low Tide", "drop to ankle", this::low),
                StationButton.action("causeway", "Causeway", "stand by wheel", this::causeway),
                StationButton.action("reset", "Reset", "low + clear ms", this::reset));
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        int baseY = plot.origin().getY();
        int floorY = floorY(plot);
        int lowY = floorY + LOW_OFFSET;
        int deckY = floorY + DECK_OFFSET;
        BlockPos center = center(plot);

        BlockState sand = Blocks.SAND.defaultBlockState();
        BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
        BlockState prismarine = Blocks.PRISMARINE.defaultBlockState();
        BlockState planks = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < SIZE; lx++) {
            int dx = lx - CENTER_X;
            int wx = plot.origin().getX() + lx;
            for (int lz = 0; lz < SIZE; lz++) {
                int dz = lz - CENTER_Z;
                int wz = plot.origin().getZ() + lz;
                int r2 = dx * dx + dz * dz;

                boolean onCauseway = dz > 0 && Math.abs(dx) <= Tide.CAUSEWAY_HALF_WIDTH;
                boolean inLagoon = r2 >= INNER_R2 && r2 <= OUTER_R2 && !onCauseway;
                boolean causewayBridge = onCauseway && dz >= Tide.INNER_RADIUS - 2;

                if (inLagoon) {
                    level.setBlock(pos.set(wx, baseY, wz), sandstone, Tide.SET_FLAGS);
                    BlockState floorBlock = ((dx + dz) & 3) == 0 ? prismarine : sandstone;
                    level.setBlock(pos.set(wx, floorY, wz), floorBlock, Tide.SET_FLAGS);
                    level.setBlock(pos.set(wx, lowY, wz), water, Tide.SET_FLAGS);
                    for (int y = lowY + 1; y <= deckY + 2; y++) {
                        pos.set(wx, y, wz);
                        if (!level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, air, Tide.SET_FLAGS);
                        }
                    }
                } else if (causewayBridge) {
                    BlockState support = Math.abs(dx) == Tide.CAUSEWAY_HALF_WIDTH ? planks : sandstone;
                    for (int y = baseY; y < deckY; y++) {
                        level.setBlock(pos.set(wx, y, wz), support, Tide.SET_FLAGS);
                    }
                    level.setBlock(pos.set(wx, deckY, wz), planks, Tide.SET_FLAGS);
                    if (Math.abs(dx) == Tide.CAUSEWAY_HALF_WIDTH && (dz % 4 == 0 || dz == WHEEL_DZ)) {
                        level.setBlock(pos.set(wx, deckY + 1, wz), lantern, Tide.SET_FLAGS);
                    }
                } else {
                    for (int y = baseY; y < deckY; y++) {
                        level.setBlock(pos.set(wx, y, wz), sandstone, Tide.SET_FLAGS);
                    }
                    level.setBlock(pos.set(wx, deckY, wz), sand, Tide.SET_FLAGS);
                }
            }
        }

        // Tide wheel stand-in beside the south causeway at (dx = 7, y = floorY + 7, dz = 58).
        BlockPos wheelBase = wheelBase(plot);
        level.setBlock(wheelBase, Blocks.COPPER_BLOCK.defaultBlockState(), Tide.SET_FLAGS);
        level.setBlock(wheelBase.above(), Blocks.GRINDSTONE.defaultBlockState(), Tide.SET_FLAGS);
        level.setBlock(wheelBase.east(), Blocks.OAK_FENCE.defaultBlockState(), Tide.SET_FLAGS);
        level.setBlock(wheelBase.east().above(), lantern, Tide.SET_FLAGS);

        Tide.unregister(RING_ID);
        Tide.Ring ring = Tide.register(RING_ID, level, center, floorY);
        ring.setImmediate(false);
        lastLabel = null;
        updateLabel(level, plot, ring, true);
    }

    @Override
    public void keep(ServerLevel level, Plot plot) {
        Tide.Ring current = ensureRing(level, plot);
        updateLabel(level, plot, current, false);
    }

    private void toggle(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Tide.Ring current = ensureRing(level, plot);
        current.startToggle();
        player.displayClientMessage(Component.literal(current.statusLine()), false);
        updateLabel(level, plot, current, false);
    }

    private void high(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Tide.Ring current = ensureRing(level, plot);
        current.setTarget(true);
        player.displayClientMessage(Component.literal(current.statusLine()), false);
        updateLabel(level, plot, current, false);
    }

    private void low(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Tide.Ring current = ensureRing(level, plot);
        current.setTarget(false);
        player.displayClientMessage(Component.literal(current.statusLine()), false);
        updateLabel(level, plot, current, false);
    }

    private void causeway(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        plot.put(player, CENTER_X + 3.5, FLOOR_OFFSET_Y + DECK_OFFSET + 1.0, CENTER_Z + 59.5, -165f);
    }

    private void reset(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Tide.Ring current = ensureRing(level, plot);
        current.setImmediate(false);
        current.resetStats();
        player.displayClientMessage(Component.literal(current.statusLine()), false);
        updateLabel(level, plot, current, true);
    }

    private Tide.Ring ensureRing(ServerLevel level, Plot plot) {
        BlockPos center = center(plot);
        int floorY = floorY(plot);
        Tide.Ring existing = Tide.get(RING_ID);
        if (existing == null || existing.level() != level || !existing.center().equals(center) || existing.floorY() != floorY) {
            return Tide.register(RING_ID, level, center, floorY);
        }
        return existing;
    }

    private void updateLabel(ServerLevel level, Plot plot, Tide.Ring current, boolean force) {
        String text = current.statusLine();
        List<? extends Display.TextDisplay> existing = level.getEntities(
                EntityTypeTest.forClass(Display.TextDisplay.class), e -> e.getTags().contains(LABEL_TAG));
        if (!force && existing.size() == 1 && text.equals(lastLabel)) return;

        existing.forEach(Entity::discard);

        BlockPos center = center(plot);
        Vec3 at = new Vec3(center.getX() + WHEEL_DX + 0.5, floorY(plot) + 9.8, center.getZ() + WHEEL_DZ + 0.5);

        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:text_display");
        tag.putString("text", Component.Serializer.toJson(Component.literal(text), level.registryAccess()));
        tag.putString("billboard", "center");
        tag.putString("alignment", "center");
        tag.putInt("line_width", 360);
        tag.putInt("background", LABEL_BACKGROUND);
        tag.putFloat("view_range", 4.0f);
        CompoundTag brightness = new CompoundTag();
        brightness.putInt("sky", 15);
        brightness.putInt("block", 15);
        tag.put("brightness", brightness);

        Entity entity = EntityType.loadEntityRecursive(tag, level, e -> e);
        if (entity == null) return;
        entity.moveTo(at.x, at.y, at.z);
        entity.addTag(LABEL_TAG);
        PlaygroundEntities.add(level, entity);
        lastLabel = text;
    }

    private static BlockPos center(Plot plot) {
        return plot.at(CENTER_X, FLOOR_OFFSET_Y, CENTER_Z);
    }

    private static BlockPos wheelBase(Plot plot) {
        BlockPos c = center(plot);
        return new BlockPos(c.getX() + WHEEL_DX, floorY(plot) + 7, c.getZ() + WHEEL_DZ);
    }

    private static int floorY(Plot plot) {
        return plot.origin().getY() + FLOOR_OFFSET_Y;
    }
}
