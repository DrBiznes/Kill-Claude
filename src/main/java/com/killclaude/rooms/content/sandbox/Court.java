package com.killclaude.rooms.content.sandbox;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.style.Monument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.Vec3;

/**
 * The castle's inside, and the last fight: the monument in the hall, the bells before its door, and what they start. The
 * keep comes down from the top, and the bare court inside its wall is the arena.
 */
final class Court {
    private Court() {}

    private static final int FEET = Sandbox.COURT + 1;
    /** Everything inside this goes when the castle falls: a block past the court's edge, so nothing is left hanging. */
    static final double GONE = Sandbox.ARENA + 1;
    private static final int BELL_Z = 21, GATE = 29;
    /** The fall: so many rows at once, so often. Then a moment to look round. */
    private static final int ROWS = 4, STEP = 3, LOOK_ROUND = 40;

    static void build(Site site) {
        Sculpt s = site.sculpt;
        Monument.build(site, s, 0, FEET, 0);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 8 + k * Math.PI / 4;
            s.set((int) Math.floor(0.5 + Math.cos(a) * 12), FEET, (int) Math.floor(0.5 + Math.sin(a) * 12), Blocks.OCHRE_FROGLIGHT);
        }
        // A roof over your head, so the minimap looks under it.
        site.mapInsides.add(box(-15, FEET - 1, -15, 15, FEET + 24, 15));
        bells(site);
        fight(site);
    }

    /** Two bells on three lolly sticks, over the way from the south gate into the hall. */
    private static void bells(Site site) {
        Sculpt s = site.sculpt;
        for (int x : new int[] {-5, 4}) s.box(x, FEET, BELL_Z, x, FEET + 4, BELL_Z, Blocks.STRIPPED_BIRCH_LOG);
        BlockState beam = Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = -6; x <= 5; x++) s.set(x, FEET + 3, BELL_Z, beam);
        for (int x : new int[] {-3, 2}) s.set(x, FEET + 2, BELL_Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int x = -1; x <= 0; x++) {
            s.set(x, FEET + 2, BELL_Z, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, Direction.NORTH));
            site.interacts.add(new Site.Interact("finale_bell_" + (x + 1), new BlockPos(x, FEET + 2, BELL_Z), (live, player) -> live.run.ringBell(player)));
        }
        site.examBell = new BlockPos(0, FEET + 2, BELL_Z);
        s.sign(5, FEET, BELL_Z + 1, Direction.SOUTH, "killclaude.sign.castle_bell", 4);
    }

    // ---- The fight -------------------------------------------------------------------------------

    private static void fight(Site site) {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 23), FEET, (int) Math.floor(Math.sin(a) * 23)));
        }
        for (int i = 0; i < 4; i++) site.examSpawns.add(air(i % 2 == 0 ? 15 : -16, FEET + 9, i < 2 ? 15 : -16));
        int r = (int) Sandbox.ARENA;
        site.examTrigger = box(-r, FEET, -r, r - 1, FEET + 8, r - 1);
        site.examFloor = new Site.ExamFloor(new Vec3(0, FEET, 0), Sandbox.ARENA, 0, new Vec3(0.5, FEET, -35.5));

        int top = site.volume.bounds()[4], parts = (top - FEET) / ROWS + 1;
        for (int part = 0; part < parts; part++) {
            int high = top - part * ROWS;
            site.stage("fall_" + part, o -> inside((x, z) -> {
                for (int y = Math.max(FEET, high - ROWS + 1); y <= high; y++) {
                    // Near the floor all of it: the monument may have bloomed by then.
                    if (y < FEET + Monument.HEIGHT || !site.volume.isAir(x, y, z)) o.set(x, y, z, Sculpt.AIR);
                }
            }));
        }
        site.stage("gates_shut", o -> {
            for (int w = -4; w <= 4; w++) for (int y = FEET; y <= FEET + 8; y++) {
                for (int[] at : new int[][] {{w, GATE}, {w, -GATE}, {GATE, w}, {-GATE, w}}) if (site.volume.isAir(at[0], y, at[1])) o.set(at[0], y, at[1], Blocks.STRIPPED_BIRCH_LOG);
            }
        });
        site.examDelay = parts * STEP + LOOK_ROUND;
        site.onExamStart = live -> start(live, parts, top);
        site.onExamWon = live -> live.unstage("gates_shut");
    }

    private interface Column {
        void at(int x, int z);
    }

    private static void inside(Column work) {
        int r = (int) Math.ceil(GONE);
        for (int x = -r; x < r; x++) for (int z = -r; z < r; z++) if (Math.hypot(x + 0.5, z + 0.5) <= GONE) work.at(x, z);
    }

    private static void start(LiveSite live, int parts, int top) {
        live.clearMonument();
        live.stage("gates_shut");
        hold(live);
        for (int i = 0; i < parts; i++) {
            int part = i;
            live.after(1 + i * STEP, () -> fall(live, part, top - part * ROWS));
        }
        live.after(live.site.examDelay + 20, () -> keepIn(live));
    }

    private static void fall(LiveSite live, int part, int y) {
        live.stage("fall_" + part);
        var sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
        // Wider further down, as the castle is.
        double wide = Math.min(20, 5 + (Sandbox.COURT + 64 - y) * 0.25);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8 + part;
            Vec3 at = live.site.world(new Vec3(Math.cos(a) * wide, y, Math.sin(a) * wide));
            live.level.sendParticles(sand, at.x, at.y, at.z, 10, 2, 2, 2, 0);
        }
        if (part % 2 == 0) live.sound(new BlockPos(0, y, 0), SoundEvents.SAND_BREAK, 4f, 0.5f);
        if (part % 5 == 0) live.sound(new BlockPos(0, y, 0), SoundEvents.GENERIC_EXPLODE.value(), 3f, 0.5f);
    }

    /** Nobody fights from outside the wall, or stands in a gate that has just shut. */
    private static void hold(LiveSite live) {
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            if (player.isSpectator() || r < GONE && at.y > FEET - 2) continue;
            live.run.teleport(player, live.site.world(new Vec3(at.x / r * 22, FEET, at.z / r * 22)), player.getYRot());
        }
    }

    private static void keepIn(LiveSite live) {
        if (!live.fighting()) return;
        hold(live);
        live.after(20, () -> keepIn(live));
    }
}
