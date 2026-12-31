package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.rooms.content.parked.ending.EndingModule;
import com.killclaude.rooms.content.parked.ending.boss.ActorEntity;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity;
import com.killclaude.enemy.CursorEntity;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.ParcelEntity;
import com.killclaude.enemy.PatchEntity;
import com.killclaude.physics.SableBridge;
import com.killclaude.subagent.RocketEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

/**
 * What a ray hits on a physics object is where the object is. The ray itself reports the point in Sable's storage, millions of blocks away
 * ({@link SableBridge#toWorld}).
 */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class BodyRayGameTests {
    private BodyRayGameTests() {}

    private static final BlockPos FLOOR = new BlockPos(20, 110, -10);
    private static final String BODY = "kc_ray_body";

    @GameTest(template = "empty", batch = "body_rays", timeoutTicks = 300)
    public static void raysEndOnPhysicsObjects(GameTestHelper helper) {
        BlockPos base = TestKit.floor(helper, FLOOR);
        ServerLevel level = TestKit.arena(helper);
        AABB room = new AABB(base).inflate(30);
        level.getEntities((Entity) null, room, e -> e instanceof KcEnemyEntity || e instanceof EnemyProjectileEntity).forEach(Entity::discard);
        SableBridge.removeInside(level, room);
        List.copyOf(level.getServer().getPlayerList().getPlayers()).forEach(TestKit::leave);
        ServerPlayer player = TestKit.fakePlayer(level);
        player.setGameMode(GameType.ADVENTURE);
        // A wall across the far end, and a low slab to one side.
        body(helper, level, base.offset(-4, 1, 14), base.offset(4, 3, 15));
        body(helper, level, base.offset(4, 1, 2), base.offset(6, 1, 4));
        Vec3 here = Vec3.atBottomCenterOf(base.above()), slab = Vec3.atBottomCenterOf(base.offset(5, 2, 3));
        player.teleportTo(level, here.x, here.y, here.z, 0, 0);
        List<String> wrong = new ArrayList<>();

        List<RocketEntity> rockets = new ArrayList<>();
        EnemyProjectileEntity[] wave = {null};
        CursorEntity cursor = EnemyEntities.CURSOR.get().create(level);
        helper.runAtTickTime(40, () -> {
            RocketEntity.launch(player, player, here.add(0, 1.5, 6), new Vec3(0, 0, 1));
            rockets.addAll(level.getEntitiesOfClass(RocketEntity.class, room));
            wave[0] = EnemyProjectiles.spawn(level, null, slab.add(-1, 0.3, 0), new Vec3(1, 0, 0), 6, ProjectileColor.BLUE, 0, KcIds.id("test"), 100, true);

            PatchEntity patch = PatchEntity.place(PatchEntity.Kind.WEB, player, slab.add(0, 0.5, 0));
            expect(wrong, "a patch on the slab", patch == null ? null : patch.position(), slab, 0.2);

            ActorEntity actor = EndingModule.ACTOR.get().create(level);
            actor.setPos(here);
            HazardEntity beam = HazardEntity.spawn(actor, HazardEntity.Kind.BEAM, here, 0, new Vector3f(20, 1, 100), new Vector3f(), "test", 0);
            near(wrong, "the beam reaches", beam.reach(0, 1), 13.5, 0.3);
            beam.discard();
        });
        helper.runAtTickTime(43, () -> near(wrong, "the wave rolls at", wave[0].getY(), slab.y + 0.02, 0.2));
        helper.runAtTickTime(60, () -> {
            expect(wrong, "the rocket goes off", rockets.isEmpty() ? null : rockets.getFirst().position(), here.add(0, 1.5, 13.5), 0.5);
            // Only now, or the rocket would have gone after it.
            cursor.moveTo(slab.x, slab.y + 1.2, slab.z);
            cursor.setNoAi(true);
            level.addFreshEntity(cursor);
            near(wrong, "the Cursor's floor is", number(cursor, KcEnemyEntity.class, "floorBelow", null), slab.y, 0.1);
            // Between the player and the wall, so that its line runs on to the wall.
            cursor.moveTo(here.x, here.y + 1.2, here.z + 4);
            Vec3 at = here.add(0, 0, 8);
            player.teleportTo(level, at.x, at.y, at.z, 0, 0);
            number(cursor, CursorEntity.class, "startTelegraph", player);
            near(wrong, "the Cursor's line is", cursor.telegraphLength(), 9.5, 0.3);
        });
        // Nobody new can be hurt for the first 60 ticks.
        helper.runAtTickTime(70, () -> {
            player.teleportTo(level, slab.x - 2, here.y, slab.z, 0, 0);
            player.hasChangedDimension();
            player.setHealth(player.getMaxHealth());
            // Meant for the middle of the slab, down on the floor under it.
            ParcelEntity.lob(level, cursor, slab.add(0, 0, 8), slab.add(-0.6, -1, 0), KcIds.id("test"));
        });
        List<ParcelEntity> flying = new ArrayList<>();
        helper.runAtTickTime(71, () -> flying.addAll(level.getEntitiesOfClass(ParcelEntity.class, room)));
        helper.runAtTickTime(200, () -> {
            if (flying.isEmpty()) wrong.add("no Parcel");
            else if (player.getHealth() >= player.getMaxHealth()) wrong.add("the Parcel burst somewhere else, last seen at " + flying.getFirst().position());
            cursor.discard();
            SableBridge.removeNamed(level, BODY);
            TestKit.leave(player);
            TestKit.check(helper, wrong.isEmpty(), String.join("; ", wrong));
            helper.succeed();
        });
    }

    private static void body(GameTestHelper helper, ServerLevel level, BlockPos from, BlockPos to) {
        for (BlockPos at : BlockPos.betweenClosed(from, to)) level.setBlock(at, Blocks.IRON_BLOCK.defaultBlockState(), 3);
        UUID body = SableBridge.assemble(level, from, to, from, BODY);
        TestKit.check(helper, body != null, "no body");
    }

    private static void expect(List<String> wrong, String what, Vec3 is, Vec3 should, double by) {
        if (is == null || is.distanceTo(should) > by) wrong.add(what + " at " + is + ", not " + should);
    }

    private static void near(List<String> wrong, String what, double is, double should, double by) {
        if (!(Math.abs(is - should) <= by)) wrong.add(what + " " + is + ", not " + should);
    }

    /** Calls what only the enemy itself calls. */
    private static double number(CursorEntity cursor, Class<?> in, String name, Player with) {
        try {
            var method = with == null ? in.getDeclaredMethod(name) : in.getDeclaredMethod(name, Player.class);
            method.setAccessible(true);
            Object out = with == null ? method.invoke(cursor) : method.invoke(cursor, with);
            return out instanceof Double number ? number : Double.NaN;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
