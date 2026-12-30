package com.killclaude.rooms.content.onboarding.built.greenhouse;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.GardenerEntity;
import com.killclaude.enemy.boss.Waterworks;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.block.ValveBlock;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What stands on the Greenhouse's garden and what is fought there (docs/BOSSES.md §13): three valves, three flowers in pots,
 * two fights and the Gardener. In which order is {@link GardenLessons}'s business, the ground itself {@link Greenhouse}'s.
 */
final class GardenerArena {
    private GardenerArena() {}

    /** How far out the valves and the flowers stand, and at which angles: 0 is east, 90 south. The way in is west. */
    private static final double OUT = 10.5;
    private static final int[] VALVES = {0, 120, 240}, POTS = {180, 300, 60};

    /**
     * @param x,feet,z the middle of the garden, feet on it
     * @param pond     how far from there water can stand
     * @param garden   how far from there the garden reaches
     * @param crown    feet in the flower where the wool is
     */
    static void build(Site site, Sculpt s, int x, int feet, int z, double pond, double garden, AABB inside, int crown) {
        List<BlockPos> valves = new ArrayList<>(), pots = new ArrayList<>();
        for (int i = 0; i < VALVES.length; i++) {
            BlockPos at = at(x, feet, z, VALVES[i], OUT), pipe = at(x, feet, z, VALVES[i], OUT + 1.45);
            int valve = i;
            valves.add(at);
            s.set(at.getX(), feet, at.getZ(), Blocks.WAXED_COPPER_BLOCK);
            // The wheel faces the middle.
            Direction in = Direction.getNearest(x - at.getX(), 0, z - at.getZ());
            s.set(at.getX(), feet + 1, at.getZ(), RoomBlocks.VALVE.get().defaultBlockState().setValue(ValveBlock.FACING, in));
            s.box(pipe.getX(), feet, pipe.getZ(), pipe.getX(), feet + 2, pipe.getZ(), Blocks.WAXED_CUT_COPPER);
            s.set(pipe.getX(), feet + 3, pipe.getZ(), Blocks.WAXED_COPPER_GRATE);
            site.interacts.add(new Site.Interact("garden_valve" + i, at.above(), (live, player) -> GardenLessons.of(live).turn(valve)));
        }
        for (int angle : POTS) {
            BlockPos at = at(x, feet, z, angle, OUT);
            pots.add(at);
            int px = at.getX(), pz = at.getZ();
            s.box(px - 1, feet, pz - 1, px + 1, feet, pz + 1, Blocks.TERRACOTTA);
            s.box(px - 1, feet + 1, pz - 1, px + 1, feet + 1, pz + 1, Blocks.STRIPPED_BIRCH_WOOD);
            s.set(px, feet + 1, pz, Blocks.MOSS_BLOCK);
        }

        List<Site.Spawn> spawns = new ArrayList<>();
        for (int angle : new int[] {30, 90, 150, 210, 270, 330}) {
            BlockPos at = at(x, feet, z, angle, 8);
            spawns.add(ground(at.getX(), feet, at.getZ()));
        }
        List<Site.Spawn> all = new ArrayList<>(spawns);
        for (int angle : new int[] {30, 150, 270}) {
            BlockPos at = at(x, feet, z, angle, 9);
            all.add(air(at.getX(), feet + 6, at.getZ()));
        }
        site.fights.add(new Site.Fight(GardenLessons.FIGHTS.get(0), Site.NEVER, List.of(), List.of(), all, 8, 2, false, null, live -> GardenLessons.of(live).breathe())
                .wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.one(Tag.FLYING, Tag.SHOOTER), Asks.many(Tag.GROUND, Tag.FODDER)));
        site.fights.add(new Site.Fight(GardenLessons.FIGHTS.get(1), Site.NEVER, List.of(), List.of(), all, 13, 2, false, null, live -> GardenLessons.of(live).breathe()));

        site.arrival("boss_greenhouse", x - 6.5, feet, z + 4.5, -120);
        site.fights.add(new Site.Fight(GardenLessons.FIGHTS.get(2), Site.NEVER, List.of(), List.of("bud"), spawns, 0, BossEntity.ROUNDS, false, null, live -> {
            GardenLessons.of(live).freed();
            live.run.say(Component.translatable("killclaude.boss.gardener.free"));
        }));
        Vec3 middle = new Vec3(x + 0.5, feet, z + 0.5);
        site.bosses.put(GardenLessons.FIGHTS.get(2), new Site.Boss(KcIds.GARDENER, middle, (live, boss) -> enter(live, boss, middle),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.gardener.round" + round)), player -> {}));
        GardenLessons.add(site, new GardenLessons.Plan(new BlockPos(x, feet, z), valves, pots, pond, garden, inside, crown));
    }

    private static BlockPos at(int x, int y, int z, double degrees, double r) {
        double a = Math.toRadians(degrees);
        return BlockPos.containing(x + 0.5 + Math.cos(a) * r, y, z + 0.5 + Math.sin(a) * r);
    }

    private static void enter(LiveSite live, BossEntity boss, Vec3 local) {
        Vec3 middle = live.site.world(local);
        GardenLessons garden = GardenLessons.of(live);
        boss.setPerch(middle);
        live.memory().put("gardener", boss);
        ((GardenerEntity) boss).setArena(new GardenerEntity.Arena() {
            @Override
            public Vec3 middle() {
                return middle;
            }

            @Override
            public int valves() {
                return garden.valves();
            }

            @Override
            public void showValve(int valve, Waterworks.Valve look) {
                garden.showValve(valve, look);
            }

            @Override
            public void water(int layer, boolean in) {
                garden.water(layer, in);
            }
        });
    }
}
