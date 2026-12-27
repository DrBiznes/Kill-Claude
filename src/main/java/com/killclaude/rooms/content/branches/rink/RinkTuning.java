package com.killclaude.rooms.content.branches.rink;

import com.killclaude.KcIds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Every tuning number for The Rink in one place (docs/layers/BRANCH_JOBS.md §1, docs/layers/cold_storage/README.md §4c).
 * Distances are in blocks, stone speeds in blocks per second, enemy speeds in blocks per tick, times in ticks.
 */
public final class RinkTuning {
    private RinkTuning() {}

    public static final String LEVEL_ID = "rink";
    /** Cold Storage's first sealed-branch plot (docs/layers/NEW_WORLD.md §1). */
    public static final BlockPos ORIGIN = new BlockPos(-1024, 112, -384);

    /** Stand-in block for a curling stone: dark stone with a ring motif so it reads sharply on pale ice. */
    public static final Block STONE_BLOCK = Blocks.CHISELED_POLISHED_BLACKSTONE;

    public static final ResourceLocation SLIDE_SOURCE = KcIds.id("ice_slide");
    public static final ResourceLocation STONE_SOURCE = KcIds.id("curling_stone");

    // ---- Design numbers from Cold Storage §4c ----------------------------------------------------
    /** Damage when a sliding enemy hits a rink board or wall. */
    public static final double WALL_DAMAGE = 8.0;
    /** Damage to both enemies when a sliding enemy crashes into another enemy. */
    public static final double ENEMY_DAMAGE = 8.0;
    /** Damage when a sliding curling stone hits an enemy. */
    public static final double STONE_DAMAGE = 18.0;
    /** Target slide distance of a launched curling stone on clear ice. */
    public static final double STONE_RANGE = 25.0;

    // ---- Curling stone physics (blocks per second) -----------------------------------------------
    /** Light enough that walking and every starting weapon (Blade, Revolver, Wand, Chakram) move it cleanly. */
    public static final double STONE_MASS = 0.8;
    /** Minimum horizontal speed from a hit/push to kick off a glide on clear ice. */
    public static final double STONE_TRIGGER_SPEED = 0.9;
    /** Glide speed after a walking push on clear ice. */
    public static final double STONE_PUSH_SPEED = 9.0;
    /** Glide speed after a weapon hit or shove on clear ice (~25 blocks at STONE_ICE_KEEP = 0.98). */
    public static final double STONE_LAUNCH_SPEED = 10.6;
    /** Upper cap on curling stone horizontal speed. */
    public static final double STONE_MAX_SPEED = 12.0;
    /** Slower than this a stone is left to come to rest. */
    public static final double STONE_STOP_SPEED = 0.6;
    /** Minimum stone speed to deal STONE_DAMAGE to an enemy on contact. */
    public static final double STONE_HIT_SPEED = 2.4;
    /** Fraction of horizontal speed kept per tick on clear ice. */
    public static final double STONE_ICE_KEEP = 0.98;
    /** Fraction of horizontal speed kept per tick on snow or other grip blocks. */
    public static final double STONE_GRIP_KEEP = 0.72;
    /** Speed drop ratio indicating the stone collided with a board/wall. */
    public static final double STONE_KNOCKED = 0.45;
    /** Fraction of speed kept after plowing through an enemy. */
    public static final double STONE_THROUGH_KEEP = 0.82;
    /** Ticks before the same stone can hit the same enemy again. */
    public static final int STONE_REHIT_TICKS = 12;

    // ---- Enemy sliding physics (blocks per tick) -------------------------------------------------
    /** Knockback horizontal speed that counts as a "hard hit" on clear ice. */
    public static final double HARD_HIT_KB = 0.30;
    /** Damage that also triggers a slide on clear ice for lower-knockback ranged hits. */
    public static final double HARD_HIT_DAMAGE = 10.0;
    /** Multiplier converting hit knockback to initial enemy slide speed. */
    public static final double ENEMY_KB_BOOST = 1.25;
    /** Minimum and maximum initial slide speeds for a launched enemy on clear ice. */
    public static final double ENEMY_MIN_LAUNCH = 0.55;
    public static final double ENEMY_MAX_SPEED = 1.15;
    /** Slower than this an enemy slide ends. */
    public static final double ENEMY_STOP_SPEED = 0.14;
    /** Minimum slide speed needed to deal wall/enemy crash damage. */
    public static final double ENEMY_CRASH_MIN_SPEED = 0.22;
    /** Fraction of speed kept per tick on clear ice. */
    public static final double ENEMY_ICE_KEEP = 0.965;
    /** Fraction of speed kept per tick on snow or other grip blocks. */
    public static final double ENEMY_GRIP_KEEP = 0.65;
    /** Fraction of speed passed on when a sliding enemy crashes into another enemy. */
    public static final double ENEMY_PASS_ON = 0.92;
    /** Maximum chain passes in a single billiard sequence. */
    public static final int MAX_PASSES = 8;
    /** Maximum ticks an enemy slide can last before timing out. */
    public static final int ENEMY_SLIDE_MAX_TICKS = 80;
    /** Ticks a freshly killed enemy can still glide and knock into living enemies. */
    public static final int CORPSE_SLIDE_TICKS = 18;
}
