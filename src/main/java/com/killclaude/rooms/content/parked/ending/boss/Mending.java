package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.show.Show;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Blocks that come back one after another. */
final class Mending extends Show {
    private final List<Map.Entry<BlockPos, BlockState>> blocks;
    private final int wait, ticks;
    private int done;

    private Mending(LiveSite live, Map<BlockPos, BlockState> blocks, Comparator<BlockPos> order, int wait, int ticks) {
        super(live);
        this.blocks = new ArrayList<>(blocks.entrySet());
        this.blocks.sort(Map.Entry.comparingByKey(order));
        this.wait = wait;
        this.ticks = ticks;
    }

    /** A house, from the ground up. */
    static Mending house(LiveSite live, String id, int wait, int ticks) {
        return new Mending(live, live.site.stages.get("mend_" + id).blocks(), Comparator.comparingInt(BlockPos::getY), wait, ticks);
    }

    /** A floor, from its middle outwards. */
    static Mending floor(LiveSite live, Map<BlockPos, BlockState> blocks, int wait, int ticks) {
        return new Mending(live, blocks, Comparator.comparingInt((BlockPos p) -> (p.getX() * p.getX() + p.getZ() * p.getZ()) / 40).thenComparingInt(BlockPos::getY), wait, ticks);
    }

    @Override
    protected boolean play() {
        int until = (int) Math.min(this.blocks.size(), (long) this.blocks.size() * Math.max(0, this.t - this.wait) / this.ticks);
        for (; this.done < until; this.done++) {
            Map.Entry<BlockPos, BlockState> block = this.blocks.get(this.done);
            this.site.set(block.getKey(), block.getValue());
            if (this.done % 40 == 0) particles(ParticleTypes.WAX_ON, Vec3.atCenterOf(block.getKey()), 3, 0.6, 1);
            if (this.done % 200 == 0) this.site.sound(block.getKey(), SoundEvents.AMETHYST_BLOCK_PLACE, 1.5f, 0.9f);
        }
        return this.done >= this.blocks.size();
    }
}
