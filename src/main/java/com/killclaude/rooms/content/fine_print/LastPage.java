package com.killclaude.rooms.content.fine_print;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.GhostwriterEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Ghostwriter on the floor of a layer's last fight (docs/layers/fine_print/GHOSTWRITER.md), and a court of its own to try it on
 * while The Fine Print has no land: round, radius 26, flat brown card, open above. That is all the castle's court promises it.
 */
public final class LastPage {
    private LastPage() {}

    /** It lays its crease, its rail and its letters on the floor it is given, and takes them away again. */
    public static final FinalBoss GHOSTWRITER = new FinalBoss(KcIds.id("ghostwriter"), false, (boss, floor, branches) -> ((GhostwriterEntity) boss).setYard(floor.yard("ghostwriter")));

    public static final String ID = "last_page";
    /** As high as the land, well above the sea of clouds. */
    public static final BlockPos ORIGIN = new BlockPos(2048, FinePrint.ORIGIN.getY(), -1600);
    /** As in the land: the floor block is at 62. */
    public static final int FEET = 63;
    public static final double RADIUS = 26;
    private static final int EDGE = 34;

    /** The court alone. Only the playground starts it ({@link com.killclaude.layout.Layers#COURTS}). */
    public static final Layer COURT = new Layer(ID, List.of(), (map, buildings) -> build(), List.of(), List.of(GHOSTWRITER));

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x1A57FA6EL);
        site.biome = Biomes.BIRCH_FOREST;
        Sculpt s = site.sculpt;
        BlockState card = PaperBlocks.CARD.get().defaultBlockState(), pale = PaperBlocks.CARD_PALE.get().defaultBlockState(), cloth = PaperBlocks.CLOTH.get().defaultBlockState();
        for (int x = -EDGE - 2; x < EDGE + 2; x++) for (int z = -EDGE - 2; z < EDGE + 2; z++) {
            double far = Math.hypot(x + 0.5, z + 0.5);
            if (far > EDGE + 1) continue;
            // Brown card to fight on, a pale ring where it ends, and a low wall of card with a cloth edge round all of it.
            s.box(x, FEET - 4, z, x, FEET - 1, z, far <= RADIUS ? card : far <= RADIUS + 1 ? pale : far <= EDGE - 1 ? PaperBlocks.PAGE.get().defaultBlockState() : pale);
            if (far > EDGE - 1) s.box(x, FEET, z, x, FEET + 2, z, far > EDGE ? cloth : pale);
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 8 + k * Math.PI / 4;
            int x = (int) Math.floor(Math.cos(a) * (EDGE - 3)), z = (int) Math.floor(Math.sin(a) * (EDGE - 3));
            s.box(x, FEET, z, x, FEET + 3, z, pale);
            s.set(x, FEET + 4, z, PaperBlocks.SHADE.get());
        }
        site.arrival("in", 0.5, FEET, 20.5, 180);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 23), FEET, (int) Math.floor(Math.sin(a) * 23)));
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
