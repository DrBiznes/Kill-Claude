package com.killclaude.rooms.level;

import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The cracked lids of a level ({@link Site.Lid}, docs/ROOMS_AND_PUZZLES.md §2d): a Slam that lands on one breaks it, for the rest of the run. Server thread only. */
public final class Lids {
    private Lids() {}

    private static final String LID = "lid";
    /** How far beside a lid a landing still counts. */
    private static final double REACH = 0.8;

    public static void init() {
        MoveServer.onSlam(Lids::slammed);
    }

    /** Those that were broken before the run was left. */
    static void setup(LiveSite live) {
        for (Site.Lid lid : live.site.lids) if (live.facts().has(LID, lid.id())) open(live, lid);
    }

    private static void slammed(ServerPlayer player) {
        Run run = RunManager.current();
        LiveSite live = run == null ? null : run.siteOf(player);
        if (live == null) return;
        Vec3 feet = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
        for (Site.Lid lid : live.site.lids) {
            if (lid.cells().stream().noneMatch(cell -> under(feet, cell)) || !live.facts().mark(LID, lid.id())) continue;
            for (BlockPos cell : lid.cells()) {
                Vec3 at = Vec3.atCenterOf(live.site.world(cell));
                live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, live.site.authored(cell)), at.x, at.y, at.z, 14, 0.3, 0.3, 0.3, 0.1);
            }
            open(live, lid);
            live.sound(lid.cells().get(lid.cells().size() / 2), SoundEvents.DECORATED_POT_SHATTER, 1.6f, 0.6f);
        }
    }

    private static boolean under(Vec3 feet, BlockPos cell) {
        double off = feet.y - cell.getY() - 1;
        return off > -0.6 && off < 0.6 && Math.abs(feet.x - cell.getX() - 0.5) <= 0.5 + REACH && Math.abs(feet.z - cell.getZ() - 0.5) <= 0.5 + REACH;
    }

    private static void open(LiveSite live, Site.Lid lid) {
        for (BlockPos cell : lid.cells()) live.set(cell, Blocks.AIR.defaultBlockState());
    }
}
