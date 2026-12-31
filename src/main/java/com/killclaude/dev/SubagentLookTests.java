package com.killclaude.dev;

import static com.killclaude.dev.SubagentGameTests.aim;
import static com.killclaude.dev.SubagentGameTests.owner;
import static com.killclaude.dev.SubagentGameTests.sturdy;
import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;

import com.killclaude.KillClaude;
import com.killclaude.subagent.CanEntity;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Dressed;
import com.killclaude.subagent.FireballEntity;
import com.killclaude.subagent.ForkEntity;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.PropEntity;
import com.killclaude.subagent.RocketEntity;
import com.killclaude.subagent.SawbladeEntity;
import com.killclaude.subagent.StormCloudEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentProps;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import com.killclaude.subagent.VendingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Whatever a dressed and painted Subagent turns into or brings has its skin and clothes (docs/SUBAGENTS.md §2b). */
@GameTestHolder(KillClaude.MODID)
public final class SubagentLookTests {
    private SubagentLookTests() {}

    private static final String BATCH = "subagents_look_";
    private static final BlockPos SPOT = new BlockPos(-16, 142, -10);
    private static final Outfit WEARS = new Outfit(Clothes.SHERIFF_HAT, Clothes.BANDANA, Clothes.BEDROLL, "Pip");

    /** One F, and this long after it: all of these that are out, at least so many, look as the pet does. */
    private static <T extends Entity> void carries(GameTestHelper helper, SubagentKind kind, Class<T> type, java.util.function.Predicate<? super T> which, int least, int after, int away) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = owner(helper, base);
        Subagents.call(player, kind, SubagentSkin.STARRY);
        Subagents.dress(player, WEARS);
        LivingEntity target = sturdy(level, base, away);
        // Gathered as they come: a rocket is gone within ticks.
        java.util.Set<T> out = new java.util.HashSet<>();
        helper.onEachTick(() -> {
            out.addAll(level.getEntitiesOfClass(type, new AABB(base).inflate(32, 16, 32), which));
            // What lands on a spot is aimed at its floor.
            if (kind == SubagentKind.DELIVERY || kind == SubagentKind.BLACK_HOLE) player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.position());
            else aim(player, target);
        });
        helper.runAtTickTime(30, () -> {
            if (kind == SubagentKind.SPROUT) player.setHealth(4);
            check(helper, Subagents.use(player), "F did nothing");
        });
        helper.runAtTickTime(30 + after, () -> {
            check(helper, out.size() >= least, kind + ": " + out.size() + " out");
            for (T one : out) {
                Dressed look = (Dressed) one;
                check(helper, look.skin() == SubagentSkin.STARRY, kind + " is " + look.skin());
                check(helper, look.hat() == WEARS.hat() && look.scarf() == WEARS.scarf() && look.back() == WEARS.back(), kind + " wears " + look.hat() + " " + look.scarf() + " " + look.back());
                // The copies go without the name tag.
                if (one instanceof ForkEntity) check(helper, one.getCustomName() == null, "a copy has the name tag");
            }
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    private static void prop(GameTestHelper helper, SubagentKind kind, net.minecraft.world.entity.EntityType<?> type, int after, int away) {
        carries(helper, kind, PropEntity.class, one -> one.getType() == type, 1, after, away);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "fork", timeoutTicks = 120)
    public static void subagentLookFork(GameTestHelper helper) {
        carries(helper, SubagentKind.FORK, ForkEntity.class, one -> true, 4, 30, 7);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "rocket", timeoutTicks = 120)
    public static void subagentLookRocket(GameTestHelper helper) {
        carries(helper, SubagentKind.ROCKET, RocketEntity.class, one -> true, 1, 30, 20);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "storm", timeoutTicks = 120)
    public static void subagentLookStorm(GameTestHelper helper) {
        carries(helper, SubagentKind.STORM, StormCloudEntity.class, one -> true, 1, 20, 8);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "saw", timeoutTicks = 120)
    public static void subagentLookSawblade(GameTestHelper helper) {
        carries(helper, SubagentKind.SAWBLADE, SawbladeEntity.class, one -> true, 1, 14, 6);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "dragon", timeoutTicks = 120)
    public static void subagentLookDragon(GameTestHelper helper) {
        carries(helper, SubagentKind.DRAGON, FireballEntity.class, one -> true, 1, 15, 3);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "hole", timeoutTicks = 140)
    public static void subagentLookBlackHole(GameTestHelper helper) {
        prop(helper, SubagentKind.BLACK_HOLE, SubagentProps.BLACK_HOLE.get(), 25, 6);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "parry", timeoutTicks = 100)
    public static void subagentLookParry(GameTestHelper helper) {
        prop(helper, SubagentKind.PARRY, SubagentProps.SHIELD.get(), 4, 4);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "sprout", timeoutTicks = 120)
    public static void subagentLookSprout(GameTestHelper helper) {
        prop(helper, SubagentKind.SPROUT, SubagentProps.FLOWER.get(), 20, 6);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "vending", timeoutTicks = 160)
    public static void subagentLookVending(GameTestHelper helper) {
        carries(helper, SubagentKind.DELIVERY, VendingEntity.class, one -> true, 1, 30, 6);
    }

    /** A can copies the machine it came out of. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "can", timeoutTicks = 200)
    public static void subagentLookCan(GameTestHelper helper) {
        carries(helper, SubagentKind.DELIVERY, CanEntity.class, one -> true, 1, 90, 6);
    }
}
