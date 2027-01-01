package com.killclaude.rooms.shrine;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Yards;
import com.killclaude.rooms.block.LootBlock;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.SpotShrines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** The shrines of a run side by side: the two that are used once, to look at and to set off, and the Shrine of Chance to look at. The weapon shrine has a board of its own. */
@PlaygroundStation
public final class ShrineStation extends BasicStation {
    private static final int WIDTH = 17, DEPTH = 16, ROW = 12, COMBAT = 4, CHANCE = 8, MOUNTAIN = 12;

    private static @Nullable Plot place;

    public ShrineStation() {
        super("shrines", "SHRINES", District.PLOTS, 13, Blocks.RED_TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("go", "Go to them", "not used yet", player -> go(player, WIDTH / 2.0, false, false)),
                StationButton.action("ring", "Ring the gong", "Shrine of Combat", player -> {
                    go(player, COMBAT + 0.5, true, false);
                    sound(player, SoundEvents.RAID_HORN.value());
                }),
                StationButton.action("chance", "Which shrine on new layers", "seed, Chance or Copy Press", player -> {
                    SpotShrines.Kind[] all = SpotShrines.Kind.values();
                    SpotShrines.Kind now = SpotShrines.forced;
                    int next = now == null ? 0 : now.ordinal() + 1;
                    SpotShrines.forced = next < all.length ? all[next] : null;
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(SpotShrines.forced == null ? "The seed picks each layer's shrine again"
                            : "Every new layer has the " + (SpotShrines.forced == SpotShrines.Kind.CHANCE ? "Shrine of Chance" : "Copy Press") + " on its shrine spot"), false);
                }),
                StationButton.action("raise", "Raise the mountain", "Mountain challenge", player -> {
                    go(player, MOUNTAIN + 0.5, false, true);
                    sound(player, SoundEvents.BELL_RESONATE);
                }));
    }

    private void go(ServerPlayer player, double x, boolean combat, boolean mountain) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        plot.put(player, x, 0, ROW - 5, 0);
        // The one to look at starts over, so that it moves each time.
        use(player.serverLevel(), plot, COMBAT, false);
        use(player.serverLevel(), plot, MOUNTAIN, false);
        if (combat || mountain) DelayedHits.repeat(15, 1, i -> {
            use(player.serverLevel(), plot, combat ? COMBAT : MOUNTAIN, true);
            return false;
        });
    }

    private static void use(ServerLevel level, Plot plot, int x, boolean used) {
        BlockPos at = plot.at(x, 0, ROW);
        if (level.getBlockState(at).getBlock() instanceof LootBlock) level.setBlockAndUpdate(at, level.getBlockState(at).setValue(LootBlock.USED, used));
    }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        DelayedHits.repeat(15, 1, i -> {
            player.level().playSound(null, player.blockPosition(), sound, SoundSource.BLOCKS, 1.5f, 1);
            return false;
        });
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 6, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        place = plot;
        for (int x = 0; x < WIDTH; x++) for (int z = ROW - 3; z < DEPTH; z++) level.setBlockAndUpdate(plot.at(x, -1, z), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        Yards.shrine(level, plot.at(COMBAT, 0, ROW), RoomBlocks.COMBAT_SHRINE.get());
        Yards.shrine(level, plot.at(MOUNTAIN, 0, ROW), RoomBlocks.MOUNTAIN_SHRINE.get());
        Yards.shrine(level, plot.at(CHANCE, 0, ROW), RoomBlocks.CHANCE_SHRINE.get());
    }

    /** The combat or the mountain shrine, or null before the plot is there. For the robot. */
    public static @Nullable BlockPos where(boolean combat) {
        return place == null ? null : place.at(combat ? COMBAT : MOUNTAIN, 0, ROW);
    }
}
