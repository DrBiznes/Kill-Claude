package com.killclaude.utility.logicbomb;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.Toys;
import com.killclaude.utility.UtilityModule;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Logic Bomb (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class LogicBombGameTests {
    private LogicBombGameTests() {}

    private static final BlockPos AT = new BlockPos(-20, 102, -20);

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "logic_bomb_floor", timeoutTicks = 200)
    public static void chargesStickAndGoOffTogether(GameTestHelper helper) {
        UtilityBench b = new UtilityBench(helper, AT);
        LivingEntity token = b.enemy(KcIds.TOKEN, b.at(0, 0, 4), false);
        b.hold(new ItemStack(UtilityModule.LOGIC_BOMB.get(), 2));
        helper.startSequence()
                .thenExecuteAfter(5, () -> b.click(b.at(-1.2, -0.5, 3.5), false))
                .thenExecuteAfter(2, () -> b.click(b.at(1.2, -0.5, 3.5), false))
                .thenExecuteAfter(30, () -> {
                    List<LogicBombEntity> out = LogicBombItem.charges(b.player);
                    b.check(out.size() == 2 && out.stream().allMatch(c -> c.resting() && c.host() == null), "two charges should lie there, not " + out);
                    b.check(LogicBombItem.isDetonator(b.player.getMainHandItem()), "the last throw should leave a detonator, not " + b.player.getMainHandItem());
                    b.check(token.getHealth() == 500, "nothing goes off by itself");
                    b.click(b.at(0, 0, 4), true);
                })
                .thenExecuteAfter(2, () -> {
                    b.check(LogicBombItem.charges(b.player).isEmpty(), "all go at once");
                    double lost = 500 - token.getHealth();
                    b.check(lost > LogicBombEntity.DAMAGE * 1.2, "both should have hurt it: " + lost);
                    b.check(b.player.getMainHandItem().isEmpty(), "the detonator goes with the last charge");
                    b.check(b.player.getHealth() == 1000, "and not the thrower");
                    b.done();
                });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "logic_bomb_enemy", timeoutTicks = 200)
    public static void aChargeRidesAnEnemyAndDropsWhenItDies(GameTestHelper helper) {
        UtilityBench b = new UtilityBench(helper, AT);
        LivingEntity token = b.enemy(KcIds.TOKEN, b.at(0, 0, 4), false);
        b.hold(new ItemStack(UtilityModule.LOGIC_BOMB.get(), 5));
        helper.startSequence()
                .thenExecuteAfter(5, () -> b.click(token.getBoundingBox().getCenter().add(0, 0.2, 0), false))
                .thenExecuteAfter(15, () -> {
                    List<LogicBombEntity> out = LogicBombItem.charges(b.player);
                    b.check(out.size() == 1 && out.get(0).host() == token, "it should stick to the enemy: " + out);
                    b.check(b.player.getMainHandItem().getCount() == 4, "one used");
                    token.teleportTo(token.getX() + 3, token.getY(), token.getZ());
                })
                .thenExecuteAfter(5, () -> {
                    LogicBombEntity charge = LogicBombItem.charges(b.player).get(0);
                    b.check(charge.distanceTo(token) < 1.5, "it should ride along: " + charge.distanceTo(token));
                    token.discard();
                })
                .thenExecuteAfter(30, () -> {
                    LogicBombEntity charge = LogicBombItem.charges(b.player).get(0);
                    b.check(charge.host() == null && charge.resting() && Math.abs(charge.getY() - b.at(0, 0, 0).y) < 0.3, "it should drop to the floor: " + charge.position());
                    // A charge nobody sets off gives up, and takes the detonator with it.
                    charge.age = LogicBombEntity.LIFE - 2;
                })
                .thenExecuteAfter(5, () -> {
                    b.check(LogicBombItem.charges(b.player).isEmpty(), "it should have fizzled");
                    b.done();
                });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "logic_bomb_loose", timeoutTicks = 200)
    public static void chargesShoveCratesAndLeaveWithTheirThrower(GameTestHelper helper) {
        UtilityBench b = new UtilityBench(helper, AT);
        UUID[] crate = {null};
        Vec3[] home = {null};
        b.hold(new ItemStack(UtilityModule.LOGIC_BOMB.get(), 5));
        helper.startSequence()
                .thenExecuteAfter(5, () -> crate[0] = Toys.crate(b.level, AT.offset(0, 1, 4), "test/utility"))
                .thenExecuteAfter(10, () -> b.click(b.at(0, -0.6, 2.8), false))
                .thenExecuteAfter(20, () -> {
                    home[0] = SableBridge.info(b.level, crate[0]).position();
                    b.click(home[0], true);
                })
                .thenExecuteAfter(8, () -> {
                    b.check(SableBridge.info(b.level, crate[0]).position().distanceTo(home[0]) > 0.3, "the blast should move the crate");
                    b.click(b.at(2, -0.5, 4), false);
                })
                .thenExecuteAfter(10, () -> {
                    b.check(LogicBombItem.charges(b.player).size() == 1, "one out");
                    b.player.getServer().getPlayerList().remove(b.player);
                })
                .thenExecuteAfter(5, () -> {
                    b.check(b.level.getEntities(LogicBombItem.CHARGE.get(), e -> e.distanceToSqr(b.at(0, 0, 0)) < 400).isEmpty(), "a thrower who left takes them along");
                    helper.succeed();
                });
    }
}
