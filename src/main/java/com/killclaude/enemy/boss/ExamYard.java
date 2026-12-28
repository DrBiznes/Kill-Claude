package com.killclaude.enemy.boss;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** All a final boss knows of the floor it fights on, in any layer's arena (docs/BOSSES.md §1a). */
public interface ExamYard {
    /** At foot height. */
    Vec3 middle();

    /** How far from the middle the floor goes. */
    double radius();

    /** Where the Keeper goes afterwards, or null to stay. */
    @Nullable Vec3 keeperGoes();

    /** A block counted from the middle. 0 is where feet are, -1 the floor itself. */
    BlockState get(int x, int y, int z);

    void set(int x, int y, int z, BlockState state);

    /** It is free. */
    void done();

    /** For one that was put into the world by hand: it fights where it is and changes nothing. */
    static ExamYard none(Vec3 here) {
        return new ExamYard() {
            @Override
            public Vec3 middle() {
                return here;
            }

            @Override
            public double radius() {
                return 20;
            }

            @Override
            public @Nullable Vec3 keeperGoes() {
                return null;
            }

            @Override
            public BlockState get(int x, int y, int z) {
                return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            }

            @Override
            public void set(int x, int y, int z, BlockState state) {}

            @Override
            public void done() {}
        };
    }
}
