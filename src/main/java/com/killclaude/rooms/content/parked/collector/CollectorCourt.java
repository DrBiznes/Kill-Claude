package com.killclaude.rooms.content.parked.collector;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.CollectorEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Collector on the floor of a layer's last fight (docs/BOSSES.md §42), and the least court it can be fought on while no world has
 * it: a round deck of dark planks, radius 24, with a copper rim and a low rail, open above. It needs 20 clear blocks round the middle
 * and 10 up, and changes no block. The Cache's own arena, the inside of a sea chest, was not kept.
 */
public final class CollectorCourt {
    private CollectorCourt() {}

    public static final FinalBoss COLLECTOR = new FinalBoss(KcIds.id("collector"), false, (boss, floor, branches) -> ((CollectorEntity) boss).setYard(floor.yard("collector")));

    public static final String ID = "collector_court";
    /** East of where The Cache stood, with nothing round it. */
    public static final BlockPos ORIGIN = new BlockPos(2048, 48, -3072);
    /** The deck's planks are at 63. */
    public static final int FEET = 64;
    public static final double RADIUS = 24;
    private static final int EDGE = 30;

    /** The court alone. Only the playground starts it ({@link com.killclaude.layout.Layers#PARKED}). */
    public static final Layer COURT = new Layer(ID, List.of(), (map, buildings) -> build(), List.of(), List.of(COLLECTOR));

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0xC011EC7L);
        site.biome = Biomes.WARM_OCEAN;
        Sculpt s = site.sculpt;
        BlockState planks = Blocks.DARK_OAK_PLANKS.defaultBlockState(), pale = Blocks.SPRUCE_PLANKS.defaultBlockState(), copper = Blocks.WAXED_CUT_COPPER.defaultBlockState(),
                stone = Blocks.DARK_PRISMARINE.defaultBlockState(), lamp = Blocks.SEA_LANTERN.defaultBlockState();
        for (int x = -EDGE - 2; x < EDGE + 2; x++) for (int z = -EDGE - 2; z < EDGE + 2; z++) {
            double far = Math.hypot(x + 0.5, z + 0.5);
            if (far > EDGE + 1) continue;
            // Dark planks to fight on, with a paler board every fourth row, a copper ring where they end, and stone out to the rail.
            s.box(x, FEET - 4, z, x, FEET - 2, z, stone);
            s.box(x, FEET - 1, z, x, FEET - 1, z, far <= RADIUS ? Math.floorMod(z, 4) == 0 ? pale : planks : far <= RADIUS + 1 ? copper : stone);
            if (far > EDGE - 1) s.box(x, FEET, z, x, FEET, z, far > EDGE ? copper : stone);
        }
        // Lamps in the floor, so that nothing stands in the way of an arm.
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            int x = (int) Math.floor(Math.cos(a) * (RADIUS + 3)), z = (int) Math.floor(Math.sin(a) * (RADIUS + 3));
            s.box(x, FEET - 1, z, x, FEET - 1, z, lamp);
        }
        site.arrival("in", 0.5, FEET, 20.5, 180);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 21), FEET, (int) Math.floor(Math.sin(a) * 21)));
        }
        for (int i = 0; i < 4; i++) site.examSpawns.add(air(i % 2 == 0 ? 15 : -16, FEET + 9, i < 2 ? 15 : -16));
        int r = (int) RADIUS;
        site.examTrigger = box(-r, FEET, -r, r, FEET + 8, r);
        site.examFloor = new Site.ExamFloor(new Vec3(0, FEET, 0), RADIUS, 0, new Vec3(0.5, FEET, EDGE - 3.5));
        site.pits.add(box(-200, -60, -200, 200, FEET - 12, 200));
        site.camera("court", 0.5, FEET + 22, 44, 0.5, FEET, 0);
        site.camera("above", 0.5, FEET + 60, 12, 0.5, FEET, 0);
        return site;
    }
}
