package com.killclaude.rooms.content.onboarding;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.director.BossBattle;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.enemy.boss.TutorialEntity.Lesson;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Tutorial's fight on any level's {@link Site.ExamFloor} (docs/BOSSES.md §15). What its lessons need stands on the
 * floor only while they last, so a level has nothing to build for it.
 */
public final class TutorialArena implements TutorialEntity.Arena {
    private static final int[][] CORNERS = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
    private static final int PIER = 12, PIER_HEIGHT = 5, GUST = 9, VALVE = 9, KEG = 9;
    /** Ticks until a burst keg is replaced, and how close to anybody none is put down. */
    private static final int KEG_BACK = 160;
    private static final double ROOM_TO_STEP = 3;
    private static final int[][] CRATES = {{6, 3}, {-6, -3}};

    private final LiveSite live;
    private final Site.ExamFloor floor;
    /** The block the middle of the floor is the bottom of. */
    private final BlockPos middle;
    private TutorialEntity boss;
    /** By spot, while kegs are what the lesson needs. */
    private final Map<Vec3, KegEntity> rack = new LinkedHashMap<>();
    private boolean racked;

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
        List<Lesson> lessons = branches.stream().map(Lesson::of).filter(Objects::nonNull).toList();
        Site.Boss spec = new Site.Boss(KcIds.TUTORIAL, arena.floor.centre(), (site, boss) -> {
            arena.boss = (TutorialEntity) boss;
            arena.boss.setArena(arena, lessons);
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
    public List<Vec3> gusts() {
        return corners(GUST);
    }

    @Override
    public Vec3 plate() {
        return centre();
    }

    @Override
    public Map<String, Vec3> crates() {
        Map<String, Vec3> out = new LinkedHashMap<>();
        for (int i = 0; i < CRATES.length; i++) {
            SableBridge.Body body = SableBridge.info(live.level, live.bodyId(crate(i)));
            // A new one has no place of its own until the physics have run once.
            if (body != null && body.box().getCenter().distanceTo(centre()) < 200) out.put(crate(i), body.box().getCenter());
        }
        return out;
    }

    private static String crate(int i) {
        return "tutorial_crate_" + i;
    }

    @Override
    public void dealCrates() {
        for (int i = 0; i < CRATES.length; i++) {
            BlockPos at = live.site.world(middle.offset(CRATES[i][0], 0, CRATES[i][1]));
            live.dropBody(crate(i));
            live.putBody(crate(i), at, RoomBlocks.PUSH_CRATE.get().defaultBlockState(), Halls.CRATE_MASS);
        }
    }

    @Override
    public void show(Lesson lesson, boolean there) {
        switch (lesson) {
            case CRATE -> {
                paint(middle.below(), 2, there ? Blocks.CUT_COPPER : null);
                paint(middle.below(), 1, there ? Blocks.OCHRE_FROGLIGHT : null);
                if (there) dealCrates();
                else for (int i = 0; i < CRATES.length; i++) live.dropBody(crate(i));
            }
            case FALL -> {
                for (int[] corner : CORNERS) paint(middle.offset(corner[0] * GUST, -1, corner[1] * GUST), 1, there ? Blocks.CHISELED_TUFF : null);
            }
            case SPOUT -> {
                for (int i = 0; i < 2; i++) {
                    BlockPos foot = valveAt(i);
                    set(foot, there ? Blocks.CUT_SANDSTONE : null);
                    set(foot.above(), there ? Blocks.OCHRE_FROGLIGHT : null);
                    int valve = i;
                    for (BlockPos part : List.of(foot, foot.above())) live.onClick(part, there ? player -> boss.turnValve(valve) : null);
                }
            }
            case KEG -> {
                racked = there;
                for (Vec3 spot : kegs()) paint(BlockPos.containing(spot).subtract(live.site.world(BlockPos.ZERO)).below(), 0, there ? Blocks.CHISELED_SANDSTONE : null);
                if (there) kegs().forEach(this::keg);
                else {
                    rack.values().forEach(Entity::discard);
                    rack.clear();
                }
            }
            default -> {}
        }
    }

    @Override
    public List<Vec3> kegs() {
        return List.of(centre().add(KEG, 0, 0), centre().add(0, 0, KEG), centre().add(-KEG, 0, 0), centre().add(0, 0, -KEG));
    }

    /** Puts one out, or waits until nobody stands there. */
    private void keg(Vec3 spot) {
        if (!racked || rack.containsKey(spot)) return;
        if (boss.position().closerThan(spot, ROOM_TO_STEP) || live.playersHere().stream().anyMatch(p -> p.position().closerThan(spot, ROOM_TO_STEP))) {
            live.after(10, () -> keg(spot));
            return;
        }
        KegEntity keg = KegEntity.drop(live.level, spot);
        keg.addTag(Site.RUN_TAG);
        keg.onBurst((at, by) -> {
            rack.remove(spot);
            live.after(KEG_BACK, () -> keg(spot));
        });
        rack.put(spot, keg);
    }

    private BlockPos valveAt(int valve) {
        return middle.offset(valve == 0 ? VALVE : -VALVE, 0, 0);
    }

    /** Where to click for a valve, in the world. */
    public static BlockPos valve(Site site, int valve) {
        return site.world(BlockPos.containing(Objects.requireNonNull(site.examFloor).centre()).offset(valve == 0 ? VALVE : -VALVE, 1, 0));
    }

    @Override
    public void valve(int valve, boolean turned) {
        set(valveAt(valve).above(), turned ? Blocks.WAXED_COPPER_BLOCK : Blocks.OCHRE_FROGLIGHT);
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
