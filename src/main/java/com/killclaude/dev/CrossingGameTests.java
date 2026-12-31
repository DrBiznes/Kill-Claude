package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.camera.Ceremony;
import com.killclaude.camera.Films;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.TestRun;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.ShownWorld;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;

/** From one layer to the next (docs/CAMERA.md §4d): the Keeper shows the next world, nobody goes before that, nothing hurts them, and nothing of it stays. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class CrossingGameTests {
    private CrossingGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -10);
    /** From the first tick until a party of one is taken away. */
    private static final int ALL = Ceremony.TURN_TICKS + ShownWorld.UNPACK_TICKS + Films.leaveTicks(1);

    private static ServerPlayer player(ServerLevel level, Vec3 at) {
        ServerPlayer player = TestKit.fakePlayer(level);
        player.teleportTo(level, at.x, at.y, at.z, 0, 0);
        // What their client would say. Until then nothing can hurt them.
        player.hasChangedDimension();
        return player;
    }

    private static KeeperEntity keeper(ServerLevel level, Vec3 at) {
        KeeperEntity keeper = EnemyEntities.KEEPER.get().create(level);
        // Away from the party, so that they have to turn round.
        keeper.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(keeper);
        return keeper;
    }

    private static List<ShownWorld> shown(ServerLevel level, BlockPos at) {
        return level.getEntitiesOfClass(ShownWorld.class, new AABB(at).inflate(40));
    }

    /** By what gets through every other protection. */
    private static boolean hurts(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().fellOutOfWorld(), 3);
        boolean hurt = player.getHealth() < player.getMaxHealth();
        player.setHealth(player.getMaxHealth());
        return hurt;
    }

    private static double off(float yaw, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1).normalize();
        return Math.toDegrees(Math.acos(Math.min(1, way.dot(Vec3.directionFromRotation(0, yaw)))));
    }

    /** Turned, unpacked, gone, in this order and at these times, and safe until they have looked around. */
    @GameTest(template = "empty", batch = "crossing_order", timeoutTicks = 400)
    public static void theKeeperShowsTheWorldBeforeAnybodyGoes(GameTestHelper helper) {
        ServerLevel level = TestKit.arena(helper);
        Vec3 middle = Vec3.atBottomCenterOf(TestKit.floor(helper, AT).above());
        ServerPlayer player = player(level, middle);
        check(helper, hurts(player), "nothing hurts them to begin with");
        KeeperEntity keeper = keeper(level, middle.add(0, 0, 5));
        Ceremony ceremony = new Ceremony(level, "sandbox", keeper);
        int[] tick = {0}, landed = {-1};
        TestKit.eachTick(helper, () -> {
            int now = tick[0]++;
            if (landed[0] >= 0) {
                int since = now - landed[0];
                if (since < Films.LANDING_TICKS) check(helper, !hurts(player), "hurt " + since + " ticks after landing");
                if (since < Films.LANDING_TICKS + 5) return;
                check(helper, hurts(player), "nothing ever hurts them again");
                keeper.discard();
                TestKit.leave(player);
                helper.succeed();
                return;
            }
            boolean gone = ceremony.tick(List.of(player), List.of());
            check(helper, !hurts(player), "hurt in tick " + now);
            check(helper, gone == (now == ALL), "taken away in tick " + now + ", not " + ALL);
            check(helper, shown(level, AT).size() == (now >= Ceremony.TURN_TICKS ? 1 : 0), shown(level, AT).size() + " worlds in tick " + now);
            check(helper, ceremony.leaving() == (now >= Ceremony.TURN_TICKS + ShownWorld.UNPACK_TICKS), "the film in tick " + now);
            if (now == Ceremony.TURN_TICKS + 2) {
                check(helper, off(keeper.getYRot(), keeper.position(), player.position()) < 2, "the Keeper looks past the party: " + keeper.getYRot());
                ShownWorld world = ceremony.shown();
                check(helper, world.world().equals("sandbox") && world.getTags().contains(Site.RUN_TAG), "it shows " + world.world());
                check(helper, off(world.getYRot(), world.position(), player.position()) < 2, "its front looks past the party: " + world.getYRot());
                check(helper, Math.abs(world.getY() - middle.y) < 0.01 && world.distanceTo(keeper) > 1.99 && world.distanceTo(player) > 1.9, "it stands at " + world.position());
                check(helper, off(keeper.getYRot() + 90, keeper.position(), world.position()) < 3, "it is not at the Keeper's right hand: " + world.position());
                check(helper, !world.save(new CompoundTag()) && keeper.shows() && !keeper.shouldBeSaved(), "it would be saved");
            }
            if (!gone) return;
            ceremony.end();
            check(helper, shown(level, AT).isEmpty(), "the next world stayed behind");
            Films.land(List.of(player), List.of());
            landed[0] = now + 1;
        });
    }

    /** Called off at any time, nothing of it is left, and they can be hurt again. */
    @GameTest(template = "empty", batch = "crossing_off", timeoutTicks = 400)
    public static void calledOffNothingStays(GameTestHelper helper) {
        ServerLevel level = TestKit.arena(helper);
        Vec3 middle = Vec3.atBottomCenterOf(TestKit.floor(helper, AT).above());
        ServerPlayer player = player(level, middle);
        // Before it is there, while it grows, and while they go.
        int[] ends = {Ceremony.TURN_TICKS / 2, Ceremony.TURN_TICKS + 15, Ceremony.TURN_TICKS + ShownWorld.UNPACK_TICKS + 20};
        int[] state = {0, 0};
        Ceremony[] on = {new Ceremony(level, "terraces", null)};
        TestKit.eachTick(helper, () -> {
            int now = state[1]++, end = ends[state[0]];
            // Whoever goes away during it is not asked for: the last time there is nobody of the party left.
            if (now < end) on[0].tick(state[0] == 2 && now > end - 5 ? List.of() : List.of(player), List.of());
            if (now == end - 1) {
                // Without a Keeper it is shown beside the party.
                check(helper, shown(level, AT).size() == (state[0] == 0 ? 0 : 1), "no world without a Keeper: " + state[0] + ", " + on[0].shown() + ", " + player.position() + ", " + player.level().dimension().location() + ", spectator " + player.isSpectator());
                on[0].end();
                check(helper, shown(level, AT).isEmpty() && on[0].shown() == null, "it stayed, called off in tick " + now);
            }
            if (now < end + 6) return;
            check(helper, hurts(player), "still guarded after it was called off");
            state[1] = 0;
            if (++state[0] < ends.length) {
                on[0] = new Ceremony(level, "terraces", null);
                return;
            }
            TestKit.leave(player);
            helper.succeed();
        });
    }

    /** Not in a wall, not over an edge, not on somebody; and with no room at all they go without it. */
    @GameTest(template = "empty", batch = "crossing_room", timeoutTicks = 400)
    public static void itStandsWhereThereIsRoom(GameTestHelper helper) {
        ServerLevel level = TestKit.arena(helper);
        BlockPos base = TestKit.floor(helper, AT);
        Vec3 middle = Vec3.atBottomCenterOf(base.above());
        // A wall close to the Keeper on one side, and on the other an edge.
        for (int z = -6; z <= 18; z++) {
            for (int y = 1; y <= 4; y++) level.setBlock(base.offset(2, y, z), Blocks.STONE.defaultBlockState(), 3);
            for (int x = -7; x <= -2; x++) level.setBlock(base.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 3);
        }
        ServerPlayer player = player(level, middle);
        KeeperEntity keeper = keeper(level, middle.add(0, 0, 5));
        ShownWorld narrow = place(level, keeper, player);
        check(helper, narrow != null, "no room between a wall and an edge");
        check(helper, level.noCollision(null, narrow.getBoundingBox().deflate(0.01)) && narrow.getX() > base.getX() - 1 && narrow.getX() < base.getX() + 2, "it stands at " + narrow.position());
        narrow.discard();
        // One block to stand on, for each of them, and the land the floor was laid in is far down.
        for (int x = -7; x <= 7; x++) for (int z = -6; z <= 18; z++) for (int y = -4; y < 0; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
        for (int x = -7; x <= 7; x++) for (int z = -6; z <= 18; z++) if (x != 0 || z != 0 && z != 5) level.setBlock(base.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 3);
        for (int z = -6; z <= 18; z++) for (int y = 1; y <= 4; y++) level.setBlock(base.offset(2, y, z), Blocks.AIR.defaultBlockState(), 3);
        Ceremony without = new Ceremony(level, "sandbox", keeper);
        int ticks = 0;
        while (!without.tick(List.of(player), List.of())) {
            check(helper, without.shown() == null, "it hangs in the air at " + without.shown());
            check(helper, ++ticks < 200, "without room nobody ever goes");
        }
        check(helper, ticks == Films.leaveTicks(1), "they waited for a world that is not there: " + ticks);
        keeper.discard();
        TestKit.leave(player);
        TestKit.floor(helper, AT);
        helper.succeed();
    }

    private static ShownWorld place(ServerLevel level, KeeperEntity keeper, ServerPlayer player) {
        Ceremony ceremony = new Ceremony(level, "sandbox", keeper);
        for (int i = 0; i <= Ceremony.TURN_TICKS; i++) ceremony.tick(List.of(player), List.of());
        return ceremony.shown();
    }

    /**
     * The cubes fly to where the model is drawn: every bone of every world's model, read by the library that draws them and put through
     * the renderer's own matrix, is where {@link ShownWorld#pointOf} says, whichever way it is turned.
     */
    @GameTest(template = "empty", batch = "crossing_intake")
    public static void theIntakeIsWhereTheModelIsDrawn(GameTestHelper helper) {
        ShownWorld shown = ShownWorld.TYPE.get().create(helper.getLevel());
        for (MiniWorld world : MiniWorld.ALL) {
            shown.world(world.id());
            Model model = read(world.id());
            Deque<GeoBone> bones = new ArrayDeque<>(BakedModelFactory.DEFAULT_FACTORY.constructGeoModel(GeometryTree.fromModel(model)).topLevelBones());
            var raw = model.minecraftGeometry()[0].bones();
            while (!bones.isEmpty()) {
                GeoBone bone = bones.pop();
                bones.addAll(bone.getChildBones());
                double[] pivot = java.util.Arrays.stream(raw).filter(b -> b.name().equals(bone.getName())).findFirst().orElseThrow().pivot();
                if (pivot == null || pivot.length < 3) continue;
                for (float yaw : new float[] {0, 37, 90, 180, -125}) {
                    shown.moveTo(10, 64, -20, yaw, 0);
                    Vector3f drawn = shown.onPedestal(1).transformPosition(new Vector3f(bone.getPivotX(), bone.getPivotY(), bone.getPivotZ()).div(16));
                    Vec3 at = shown.pointOf(new Vec3(pivot[0], pivot[1], pivot[2])), is = shown.position().add(drawn.x, drawn.y, drawn.z);
                    check(helper, at.distanceTo(is) < 0.001, world.id() + "'s " + bone.getName() + " at yaw " + yaw + " is drawn at " + is + ", not " + at);
                    if (bone.getName().equals("intake")) check(helper, shown.intake().distanceTo(is) < 0.001, world.id() + "'s intake at yaw " + yaw + " is " + shown.intake() + ", drawn at " + is);
                }
            }
            check(helper, Math.abs(shown.intake().x - 10) < 1.2 && Math.abs(shown.intake().z + 20) < 1.2 && shown.intake().y > 64.7 && shown.intake().y < 67.3, world.id() + "'s intake is outside of it: " + shown.intake());
        }
        // The front is north in the file, and faces the entity's yaw: a pixel's 16 are a block, times the scale.
        for (float yaw : new float[] {0, 90, 180, 270, 33}) {
            shown.moveTo(0, 0, 0, yaw, 0);
            Vec3 front = shown.pointOf(new Vec3(0, 0, -16)), should = Vec3.directionFromRotation(0, yaw).scale(ShownWorld.SCALE).add(0, ShownWorld.PEDESTAL_TOP, 0);
            check(helper, front.distanceTo(should) < 0.001, "at yaw " + yaw + " the front is at " + front + ", not " + should);
        }
        helper.succeed();
    }

    private static Model read(String world) {
        try (InputStream in = ShownWorld.class.getResourceAsStream("/assets/killclaude/geo/block/world_" + world + ".geo.json")) {
            return KeyFramesAdapter.GEO_GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Model.class);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** The playground's button: a Keeper, the next world, away and back, and nothing left of any of it. Also when they leave in the middle. */
    @GameTest(template = "empty", batch = "crossing_tryout", timeoutTicks = 400)
    public static void theTryoutCleansUp(GameTestHelper helper) {
        ServerLevel level = TestKit.arena(helper);
        Vec3 middle = Vec3.atBottomCenterOf(TestKit.floor(helper, AT).above());
        ServerPlayer player = player(level, middle);
        AABB around = new AABB(AT).inflate(40);
        int[] tick = {0};
        Films.cross(player, "cold_storage");
        TestKit.eachTick(helper, () -> {
            int now = tick[0]++;
            // A second press changes nothing.
            if (now == 20) Films.cross(player, "sandbox");
            if (now == 30 || now == ALL + 40) {
                check(helper, level.getEntitiesOfClass(KeeperEntity.class, around).size() == 1, "no Keeper, or two");
                check(helper, shown(level, AT).size() == 1 && shown(level, AT).getFirst().world().equals("cold_storage"), "shown: " + shown(level, AT));
            }
            if (now == ALL + 5) {
                check(helper, level.getEntitiesOfClass(KeeperEntity.class, around).isEmpty() && shown(level, AT).isEmpty(), "something is left of the tryout");
                check(helper, player.position().distanceTo(middle) < 0.5 && !hurts(player), "they did not come back where they stood, or not safely");
                Films.cross(player, "cold_storage");
            }
            if (now == ALL + 41) TestKit.leave(player);
            if (now < ALL + 44) return;
            check(helper, level.getEntitiesOfClass(KeeperEntity.class, around).isEmpty() && shown(level, AT).isEmpty(), "something is left after they went away in the middle");
            helper.succeed();
        });
    }

    /** In a run: from the second answer on, for as long as the next layer takes to build, and not a moment before or after it is called off. */
    @GameTest(template = "empty", batch = "crossing_run", timeoutTicks = 4000)
    public static void nothingHurtsWhileTheNextLayerIsBuilt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Site site = Levels.get("terraces").join();
        Path save;
        try {
            save = Files.createTempDirectory("kc_crossing").resolve("run.dat");
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        TestRun run = TestRun.begin(level, List.of("terraces", "sandbox"), site, save);
        ServerPlayer player = TestKit.fakePlayer(level);
        check(helper, run.join(player), "nobody gets in");
        run.run.examWon(run.run.hub());
        KeeperEntity keeper = keeper(level, player.position().add(2, 0, 0));
        check(helper, run.run.outcome() == Run.Outcome.NEXT && run.run.keeperWaits(), "the layer is not won");
        int[] tick = {0, -1};
        TestKit.eachTick(helper, () -> {
            int now = tick[0]++;
            if (tick[1] < 0) {
                run.tick();
                check(helper, !Films.crossing(player), "guarded before anybody answered");
                if (now % 10 == 0) run.run.askKeeper(player, keeper);
                if (run.run.keeperWaits()) return;
                tick[1] = now;
            } else if (now - tick[1] < 120) run.tick();
            else if (now - tick[1] == 120) run.end();
            else if (now - tick[1] > 125) {
                check(helper, !Films.crossing(player), "guarded after the run was left");
                keeper.discard();
                TestKit.leave(player);
                helper.succeed();
                return;
            }
            if (now - tick[1] < 120) check(helper, Films.crossing(player) && !hurts(player), "hurt " + (now - tick[1]) + " ticks after the second answer");
        });
    }
}
