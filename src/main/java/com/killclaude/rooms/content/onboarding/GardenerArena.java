package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.GardenerEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What the Gardener's fight needs of the giant flower's crown (docs/BOSSES.md §13): petals that close all the way
 * round, so the crown holds water; three valves; and a bud round the wool. The flower itself belongs to {@link Greenhouse}.
 */
final class GardenerArena {
    private GardenerArena() {}

    /** The bowl's inside, and how far out the closed petals reach. */
    private static final double BOWL = 8.6, WALL = 10;
    private static final int[][] VALVES = {{0, -6}, {6, 1}, {-6, 1}};
    private static final int BUD_Z = 6;

    /** @param crown feet in the crown */
    static void build(Site site, Sculpt s, int x, int crown, int z) {
        for (int i = 0; i < VALVES.length; i++) {
            int px = x + VALVES[i][0], pz = z + VALVES[i][1], valve = i;
            s.set(px, crown, pz, s.look.stand);
            s.set(px, crown + 1, pz, Blocks.WAXED_COPPER_BLOCK);
            look(site, "ready_" + i, px, crown + 1, pz, Blocks.OCHRE_FROGLIGHT);
            look(site, "rooted_" + i, px, crown + 1, pz, Blocks.MUDDY_MANGROVE_ROOTS);
            for (int y = crown; y <= crown + 1; y++) {
                site.interacts.add(new Site.Interact("crown_valve" + i + "_" + (y - crown), new BlockPos(px, y, pz), (live, player) -> {
                    if (live.memory().get("gardener") instanceof GardenerEntity boss && boss.isAlive()) boss.turn(valve);
                }));
            }
        }

        BlockPos wool = new BlockPos(x, crown + 1, z + BUD_Z);
        WoolStand.build(site, s, "greenhouse", x, crown, z + BUD_Z, Direction.NORTH);
        List<BlockPos> bud = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(wool.offset(-1, -1, -1), wool.offset(1, 1, 1))) {
            if (!at.equals(wool) && s.v.isAir(at.getX(), at.getY(), at.getZ())) bud.add(at.immutable());
        }
        door(site, s, "bud", bud, Blocks.MAGENTA_CONCRETE);

        // Shut, the petals stand up round the crown and fill the gaps in its floor.
        List<BlockPos> petals = new ArrayList<>();
        for (int px = x - 11; px <= x + 11; px++) {
            for (int pz = z - 11; pz <= z + 11; pz++) {
                double d = Math.hypot(px - x, pz - z);
                if (d > WALL) continue;
                boolean floor = false;
                for (int y = crown - 1; y <= crown + 2; y++) floor |= !s.v.isAir(px, y, pz);
                for (int y = crown - 1; y <= crown + 5; y++) {
                    if (s.v.isAir(px, y, pz) && (d > BOWL || y == crown - 1 && !floor)) petals.add(new BlockPos(px, y, pz));
                }
            }
        }
        door(site, s, "crown", petals, Blocks.PINK_CONCRETE);

        site.arrival("boss_greenhouse", x - 4.5, crown, z - 3.5, -50);
        site.fights.add(new Site.Fight("greenhouse_crown", box(x - 5, crown, z - 5, x + 5, crown + 4, z + 4), List.of("crown"), List.of("bud"),
                List.of(ground(x - 4, crown, z + 4), ground(x + 4, crown, z + 4)), 0, BossEntity.ROUNDS, false, null,
                live -> live.run.say(Component.translatable("killclaude.boss.gardener.free"))));
        Vec3 middle = new Vec3(x + 0.5, crown, z + 0.5);
        site.bosses.put("greenhouse_crown", new Site.Boss(KcIds.GARDENER, middle, (live, boss) -> enter(live, boss, middle),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.gardener.round" + round)), player -> {}));
    }

    private static void door(Site site, Sculpt s, String id, List<BlockPos> cells, Block block) {
        site.doors.put(id, new Site.Door(id, cells, block.defaultBlockState(), true));
        for (BlockPos at : cells) s.set(at.getX(), at.getY(), at.getZ(), block);
    }

    private static void look(Site site, String id, int x, int y, int z, Block block) {
        site.stage("crown_" + id, o -> o.set(x, y, z, block));
    }

    private static void enter(LiveSite live, BossEntity boss, Vec3 local) {
        Vec3 middle = live.site.world(local);
        boss.setPerch(middle);
        live.memory().put("gardener", boss);
        ((GardenerEntity) boss).setArena(new GardenerEntity.Arena() {
            @Override
            public Vec3 middle() {
                return middle;
            }

            @Override
            public int valves() {
                return VALVES.length;
            }

            @Override
            public void showValve(int valve, GardenerEntity.Valve look) {
                switch (look) {
                    case READY -> live.stage("crown_ready_" + valve);
                    case ROOTED -> live.stage("crown_rooted_" + valve);
                    case RESTING -> live.unstage("crown_ready_" + valve);
                }
            }

            @Override
            public void water(int layer, boolean in) {
                int cx = (int) Math.floor(local.x), cz = (int) Math.floor(local.z), y = (int) local.y + layer;
                for (int dx = -9; dx <= 9; dx++) {
                    for (int dz = -9; dz <= 9; dz++) {
                        BlockPos at = new BlockPos(cx + dx, y, cz + dz);
                        // The wool is put there by the run: in the authored level its place is empty.
                        if (Math.hypot(dx, dz) > BOWL || at.equals(live.site.wools.get("greenhouse")) || !live.site.volume.isAir(at.getX(), at.getY(), at.getZ())) continue;
                        live.set(at, (in ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                    }
                }
            }
        });
    }
}
