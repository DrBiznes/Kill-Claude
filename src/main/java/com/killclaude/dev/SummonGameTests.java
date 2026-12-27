package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KillClaude;
import com.killclaude.combat.summon.CompanionWolf;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.combat.summon.SummonTuning;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The wolves and the whip that sends them (docs/m1b/arsenal.md §4b). */
@GameTestHolder(KillClaude.MODID)
public final class SummonGameTests {
    private SummonGameTests() {}

    private static final String BATCH = "arsenal";

    /** Three whistles leave two wolves (the oldest replaced); they all vanish when the owner leaves the zone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void summonCapAndExit(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 78, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        ItemStack whistle = new ItemStack(SummonModule.WOLF_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        List<CompanionWolf> made = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            player.getCooldowns().removeCooldown(whistle.getItem());
            SummonModule.WOLF_WHISTLE.get().press(player, whistle, false);
            made.add(SummonModule.live(player).peekLast());
        }
        check(helper, SummonModule.live(player).size() == SummonTuning.CAP, "live wolves " + SummonModule.live(player).size());
        check(helper, made.get(0).isRemoved(), "the oldest wolf was not replaced at the cap");
        check(helper, !made.get(1).isRemoved() && !made.get(2).isRemoved(), "a newer wolf was removed");
        check(helper, player.getCooldowns().isOnCooldown(whistle.getItem()), "no whistle cooldown");
        helper.runAtTickTime(5, () -> {
            // The owner dies: every companion must remove itself on its next tick. (Logout is covered by
            // companionsAreAllies; a fake player can't change dimension on the test server.)
            player.setHealth(0f);
        });
        helper.runAtTickTime(12, () -> {
            check(helper, level.getEntitiesOfClass(CompanionWolf.class, new AABB(base).inflate(24, 3, 24)).isEmpty(),
                    "companions outlived their owner");
            check(helper, SummonModule.live(player).isEmpty(), "live list not cleared");
            leave(player);
            helper.succeed();
        });
    }

    /** Whipping the far Token tags it: the wolf runs past the near Token and bites the tagged one, through the pipeline. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 140)
    public static void whipTagsForWolf(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 86, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        // Near Token beside the player; tagged Token 4 blocks ahead.
        LivingEntity near = token(level, Vec3.atBottomCenterOf(base.offset(-3, 1, 1)));
        LivingEntity far = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 4)));
        float nearHp = near.getHealth(), farHp = far.getHealth();
        ItemStack whistle = new ItemStack(SummonModule.WOLF_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        SummonModule.WOLF_WHISTLE.get().press(player, whistle, false);
        CompanionWolf wolf = SummonModule.live(player).peekLast();
        check(helper, wolf != null, "no wolf summoned");
        wolf.moveTo(base.getX() - 2.5, base.getY() + 1, base.getZ() + 0.5); // start next to the near Token

        ItemStack whip = new ItemStack(SummonModule.TAGGING_WHIP.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whip);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, far.getBoundingBox().getCenter());
        SummonModule.TAGGING_WHIP.get().press(player, whip, false);
        check(helper, SummonModule.tagged(player) == far, "the whip did not tag the Token ahead");
        float afterWhip = far.getHealth();
        boolean[] nearFirst = {false};
        helper.onEachTick(() -> {
            // Once the tagged Token is dead the wolf may move on; before that, the near one must be untouched.
            if (far.isAlive() && near.getHealth() < nearHp) nearFirst[0] = true;
        });
        check(helper, afterWhip < farHp, "the whip did no damage");
        helper.runAtTickTime(80, () -> {
            KillClaude.LOGGER.info("[arsenal] whip+wolf: far {} -> {} -> {}, near {} -> {}", farHp, afterWhip, far.getHealth(),
                    nearHp, near.getHealth());
            check(helper, far.getHealth() < afterWhip || !far.isAlive(), "the wolf never bit the tagged Token");
            check(helper, !nearFirst[0], "the wolf bit the untagged Token while the tagged one was alive");
            check(helper, !wolf.isRemoved(), "the wolf vanished while its owner was in the zone");
            near.discard();
            far.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Player attacks never hit a companion. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void companionsAreAllies(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 94, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        ItemStack whistle = new ItemStack(SummonModule.WOLF_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        SummonModule.WOLF_WHISTLE.get().press(player, whistle, false);
        CompanionWolf wolf = SummonModule.live(player).peekLast();
        check(helper, !com.killclaude.combat.weapon.KitTargeting.isValidTarget(player, wolf), "a companion is a valid player target");
        leave(player);
        helper.runAtTickTime(3, () -> {
            check(helper, wolf.isRemoved(), "companion outlived its owner logging out");
            helper.succeed();
        });
    }
}
