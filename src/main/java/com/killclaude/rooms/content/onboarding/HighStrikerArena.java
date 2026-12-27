package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.HighStrikerEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What the High Striker's fight needs of the Drop Tower's deck (docs/BOSSES.md §11): lamps in the three stands, a cage
 * round the wool, and a net for whoever is blown off. The deck and its stands belong to {@link DropTower}.
 */
final class HighStrikerArena {
    private HighStrikerArena() {}

    private static final int DECK = 12;

    /**
     * @param top    feet on the deck
     * @param stands x and z from the middle, and feet above the deck, lowest first
     * @param below  the lowest a player can fall to
     */
    static void build(Site site, Sculpt s, int x, int top, int z, int[][] stands, int below) {
        for (int i = 0; i < stands.length; i++) {
            int px = x + stands[i][0], y = top + stands[i][2] - 1, pz = z + stands[i][1];
            site.stage("striker_lit_" + i, o -> o.box(px - 1, y, pz - 1, px + 1, y, pz + 1, s.look.light));
        }
        BlockPos wool = site.wools.get("drop_tower");
        List<BlockPos> cage = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(wool.offset(-1, -1, -1), wool.offset(1, 1, 1))) {
            if (at.getX() != wool.getX() || at.getZ() != wool.getZ() || at.getY() > wool.getY()) cage.add(at.immutable());
        }
        site.doors.put("cage_drop_tower", new Site.Door("cage_drop_tower", cage, Blocks.WAXED_COPPER_GRATE.defaultBlockState(), true));
        for (BlockPos at : cage) s.set(at.getX(), at.getY(), at.getZ(), Blocks.WAXED_COPPER_GRATE);

        site.arrival("boss_drop_tower", x + 0.5, top, z + 9.5, 180);
        site.fights.add(new Site.Fight("drop_top", box(x - DECK, top, z - DECK, x + DECK, top + 17, z + DECK), List.of(), List.of("cage_drop_tower"),
                List.of(ground(x - 9, top, z + 9), ground(x + 6, top, z + 9)), 0, BossEntity.ROUNDS, false, null, live -> {
                    live.net(null);
                    live.run.say(Component.translatable("killclaude.boss.high_striker.free"));
                }));
        Vec3 middle = new Vec3(x + 0.5, top, z + 0.5);
        site.bosses.put("drop_top", new Site.Boss(KcIds.HIGH_STRIKER, middle, (live, boss) -> enter(live, boss, middle, stands, below),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.high_striker.round" + round)), player -> {}));
    }

    private static void enter(LiveSite live, BossEntity boss, Vec3 local, int[][] stands, int below) {
        Vec3 middle = live.site.world(local);
        // In a corner no stand is over, clear of the plank.
        boss.setPerch(middle.add(-8, 0, 7));
        live.net(live.site.world(box((int) local.x - 40, below, (int) local.z - 40, (int) local.x + 40, (int) local.y - 5, (int) local.z + 40)));
        List<Vec3> tops = java.util.Arrays.stream(stands).map(d -> middle.add(d[0], d[2], d[1])).toList();
        ((HighStrikerEntity) boss).setArena(new HighStrikerEntity.Arena() {
            @Override
            public Vec3 middle() {
                return middle;
            }

            @Override
            public double reach() {
                return DECK - 3;
            }

            @Override
            public List<Vec3> stands() {
                return tops;
            }

            @Override
            public void light(int stand) {
                for (int i = 0; i < stands.length; i++) {
                    if (i == stand) live.stage("striker_lit_" + i);
                    else live.unstage("striker_lit_" + i);
                }
            }
        });
    }
}
