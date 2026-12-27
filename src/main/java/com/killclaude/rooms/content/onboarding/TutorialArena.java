package com.killclaude.rooms.content.onboarding;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.director.BossBattle;
import com.killclaude.enemy.boss.Friend;
import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Tutorial's fight on any level's {@link Site.ExamFloor} (docs/BOSSES.md §15). What its helpers need lies on the
 * floor only while they are there, so a level has nothing to build for it.
 */
public final class TutorialArena implements TutorialEntity.Arena {
    private static final int[][] CORNERS = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
    private static final int PIER = 12, PIER_HEIGHT = 5, RAILS = 13;

    private final LiveSite live;
    private final Site.ExamFloor floor;
    /** The block the middle of the floor is the bottom of. */
    private final BlockPos middle;

    private TutorialArena(LiveSite live) {
        this.live = live;
        this.floor = Objects.requireNonNull(live.site.examFloor, () -> live.site.id + " has no floor for its last fight");
        this.middle = BlockPos.containing(floor.centre());
    }

    /**
     * @param branches  what the party finished, in that order
     * @param mountains mountain shrines used: each makes it half as tough again and hit a quarter harder
     * @param health    its own is multiplied by this, for the difficulty
     */
    public static BossBattle fight(LiveSite live, List<String> branches, int party, int mountains, double health, long seed) {
        TutorialArena arena = new TutorialArena(live);
        if (arena.floor.piers() == 0) arena.raisePiers();
        List<Friend> freed = branches.stream().map(Friend::of).filter(Objects::nonNull).toList();
        Site.Boss spec = new Site.Boss(KcIds.TUTORIAL, arena.floor.centre(), (site, boss) -> {
            ((TutorialEntity) boss).setArena(arena, freed);
            if (mountains > 0) Combat.api().stats(boss).setModifier(KcIds.id("mountains"), Stat.DAMAGE, StatSheet.Op.MULTIPLY, 1 + 0.25 * mountains);
        }, (site, round) -> live.run.say(Component.translatable("killclaude.boss.tutorial.round" + round)), player -> {});
        return new BossBattle(live, spec, live.site.examSpawns, party, health * (1 + 0.5 * mountains), seed);
    }

    /** Whoever stands where one comes up is lifted onto it. */
    private void raisePiers() {
        for (int[] corner : CORNERS) {
            BlockPos foot = middle.offset(corner[0] * PIER, 0, corner[1] * PIER);
            for (int y = 0; y < PIER_HEIGHT; y++) {
                Block block = y == 0 || y == PIER_HEIGHT - 1 ? Blocks.CUT_SANDSTONE : y == PIER_HEIGHT - 2 ? Blocks.TERRACOTTA : Blocks.SMOOTH_SANDSTONE;
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) live.set(foot.offset(x, y, z), block.defaultBlockState());
            }
            BlockPos world = live.site.world(foot);
            AABB inside = new AABB(world).inflate(1, 0, 1).expandTowards(0, PIER_HEIGHT - 1, 0);
            for (ServerPlayer player : live.playersHere()) {
                if (player.getBoundingBox().intersects(inside)) live.run.teleport(player, new Vec3(player.getX(), world.getY() + PIER_HEIGHT, player.getZ()), player.getYRot());
            }
        }
    }

    // ---- What the fight asks for ----------------------------------------------------------------

    private List<Vec3> corners(double out) {
        List<Vec3> spots = new ArrayList<>();
        for (int[] corner : CORNERS) spots.add(centre().add(corner[0] * out, 0, corner[1] * out));
        return spots;
    }

    @Override
    public Vec3 centre() {
        return live.site.world(floor.centre());
    }

    @Override
    public double radius() {
        return floor.radius();
    }

    @Override
    public List<Vec3> piers() {
        return corners(floor.piers() == 0 ? PIER : floor.piers());
    }

    @Override
    public void show(Friend friend, Vec3 at, boolean there) {
        if (friend == Friend.STATIONMASTER) {
            int far = Math.min(RAILS, (int) floor.radius());
            for (int x = -far; x <= far; x++) {
                set(middle.offset(x, -1, 0), there ? Blocks.STRIPPED_SPRUCE_WOOD : null);
                BlockPos rail = middle.offset(x, 0, 0);
                live.set(rail, there ? Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST) : live.site.authored(rail));
            }
        } else if (friend == Friend.HIGH_STRIKER) {
            BlockPos plate = BlockPos.containing(at).subtract(live.site.origin).below();
            paint(plate, 1, there ? Blocks.CUT_COPPER : null);
            set(plate, there ? Blocks.SEA_LANTERN : null);
        }
    }

    private void paint(BlockPos at, int out, @Nullable Block block) {
        for (int x = -out; x <= out; x++) for (int z = -out; z <= out; z++) set(at.offset(x, 0, z), block);
    }

    /** Null puts back what was authored. */
    private void set(BlockPos at, @Nullable Block block) {
        BlockState state = block == null ? live.site.authored(at) : block.defaultBlockState();
        live.set(at, state);
    }

    @Override
    public void say(Component line) {
        live.run.say(line);
    }

    @Override
    public @Nullable Vec3 keeperGoes() {
        return floor.keeperGoes() == null ? null : live.site.world(floor.keeperGoes());
    }
}
