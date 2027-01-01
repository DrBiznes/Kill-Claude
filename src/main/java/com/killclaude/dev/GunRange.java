package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.gun.ArtificeBridge;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.Vec3;

/** A player on a test floor facing +Z, who never crits, and a 1,000 HP target {@code distance} blocks ahead. */
public record GunRange(ServerLevel level, BlockPos base, ServerPlayer player, LivingEntity target, Vec3 spot) {
    /** Golems this run put beside a target, so clearing strays leaves them. */
    private static final Set<IronGolem> BYSTANDERS = new java.util.HashSet<>();

    public static GunRange at(GameTestHelper helper, BlockPos where, int distance) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, where);
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        Combat.api().stats(player).setModifier(KcIds.id("test"), Stat.CRIT_CHANCE, StatSheet.Op.ADD, -1);
        Vec3 spot = Vec3.atBottomCenterOf(base.offset(0, 1, distance));
        return new GunRange(level, base, player, golem(level, spot), spot);
    }

    private static IronGolem golem(ServerLevel level, Vec3 spot) {
        IronGolem golem = EntityType.IRON_GOLEM.create(level);
        golem.setNoAi(true);
        // More than any one shot does, so what it lost is what the shot did.
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        golem.setHealth(golem.getMaxHealth());
        golem.moveTo(spot.x, spot.y, spot.z, 180f, 0f);
        level.addFreshEntity(golem);
        return golem;
    }

    public GunRange withNewTarget() {
        target.discard();
        return new GunRange(level, base, player, golem(level, spot), spot);
    }

    public void reset() {
        // A failed run never reaches done(), and its target is saved with the test world, on this very spot.
        level.getEntitiesOfClass(IronGolem.class, target.getBoundingBox().inflate(3), other -> other != target && !BYSTANDERS.contains(other)).forEach(IronGolem::discard);
        target.setHealth(target.getMaxHealth());
        target.setDeltaMovement(Vec3.ZERO);
        target.moveTo(spot.x, spot.y, spot.z, 180f, 0f);
    }

    public boolean fire() {
        return ArtificeBridge.fireForTest(player, target.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize());
    }

    public float dealt() {
        return target.getMaxHealth() - target.getHealth();
    }

    public void done(GameTestHelper helper) {
        target.discard();
        leave(player);
        helper.succeed();
    }

    /** Another still target, {@code dx} and {@code dz} blocks from the shooter. */
    public static IronGolem golem(GunRange range, int dx, int dz) {
        IronGolem golem = EntityType.IRON_GOLEM.create(range.level());
        golem.setNoAi(true);
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        golem.setHealth(golem.getMaxHealth());
        Vec3 at = Vec3.atBottomCenterOf(range.base().offset(dx, 1, dz));
        range.level().getEntitiesOfClass(IronGolem.class, net.minecraft.world.phys.AABB.ofSize(at, 2, 3, 2), g -> g != range.target()).forEach(IronGolem::discard);
        golem.moveTo(at.x, at.y, at.z, 180f, 0f);
        range.level().addFreshEntity(golem);
        BYSTANDERS.add(golem);
        return golem;
    }

    /** Whether a hit did this many times the base damage. */
    public static boolean near(float actual, float base, double multiplier) {
        return Math.abs(actual - base * multiplier) < 0.05 * base;
    }
}
