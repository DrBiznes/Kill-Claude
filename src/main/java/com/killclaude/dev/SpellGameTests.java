package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.spell.SpellItems.SpellbookItem;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.Spells;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyProjectile;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Wands, books and scrolls (docs/MAGIC.md). */
@GameTestHolder(KillClaude.MODID)
public final class SpellGameTests {
    private SpellGameTests() {}

    private static final String BATCH = "arsenal";

    /** Spark hits a Token; a book spends and refills a charge; Interrupt deletes enemy shots. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void spellsWork(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 6)));
        float startHp = token.getHealth();

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpellModule.SPARK_WAND.get()));
        SpellModule.SPARK_WAND.get().press(player, player.getMainHandItem(), false);
        check(helper, player.getCooldowns().isOnCooldown(SpellModule.SPARK_WAND.get()), "wand has no cooldown after a cast");

        ItemStack book = new ItemStack(SpellModule.BOOK_OF_COLD_STORAGE.get());
        check(helper, SpellbookItem.charges(book) == 1, "new book should be full");
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        SpellModule.BOOK_OF_COLD_STORAGE.get().press(player, book, false);
        check(helper, SpellbookItem.charges(book) == 0, "book did not spend a charge");
        player.getInventory().add(book.copy());
        check(helper, SpellModule.refillBooks(player) >= 1, "refill found no empty book");

        for (int i = 0; i < 3; i++) {
            EnemyProjectiles.spawn(level, null, Vec3.atCenterOf(base.offset(i - 1, 2, 8)), new Vec3(0, 0, -1), 6,
                    ProjectileColor.ORANGE, 1f, KcIds.id("test"), 200);
        }
        helper.runAtTickTime(20, () -> {
            check(helper, token.getHealth() < startHp || !token.isAlive(), "spark missed the token (hp " + token.getHealth() + ")");
            int deleted = Spells.interrupt(player);
            check(helper, deleted >= 1, "interrupt deleted nothing");
            check(helper, level.getEntities((Entity) null, new AABB(base).inflate(40), e -> e instanceof KcEnemyProjectile).isEmpty(),
                    "enemy shots left after interrupt");
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** The wands' big spells: Thunderstrike hurts, one press spends it, Ice Wave holds what it hits, and a black hole pulls. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void bigSpellsWork(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(20, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        net.minecraft.world.entity.Mob target = com.killclaude.enemy.EnemyEntities.SPINNER.get().create(level);
        target.moveTo(Vec3.atBottomCenterOf(base.offset(0, 1, 6)));
        target.setNoAi(true);
        level.addFreshEntity(target);
        float[] hp = {target.getHealth()};

        ItemStack wand = new ItemStack(SpellModule.SPARK_WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        check(helper, SpellItems.left(wand, level.getGameTime()) == 0, "a new wand should be ready");
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        SpellModule.SPARK_WAND.get().press(player, wand, true);
        SpellItems.Recharge first = wand.get(SpellModule.RECHARGE.get());
        check(helper, first != null, "Thunderstrike did not start its recharge");
        SpellModule.SPARK_WAND.get().press(player, wand, true);
        check(helper, first.equals(wand.get(SpellModule.RECHARGE.get())), "a wand cast its big spell twice");
        SpellItems.speedUp(wand, first.total());
        check(helper, SpellItems.left(wand, level.getGameTime()) == 0, "speeding the recharge up did not finish it");

        helper.runAtTickTime(20, () -> {
            check(helper, target.getHealth() < hp[0], "Thunderstrike missed");
            hp[0] = target.getHealth();
            ItemStack frost = new ItemStack(SpellModule.FROST_WAND.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, frost);
            SpellModule.FROST_WAND.get().press(player, frost, true);
        });
        helper.runAtTickTime(45, () -> {
            check(helper, target.getHealth() < hp[0], "Ice Wave missed");
            check(helper, target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "Ice Wave did not slow");
            target.discard();
            LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(4, 1, 8)));
            ((Mob) token).setNoAi(false); // without AI it would not move at all, pulled or not
            ItemStack book = new ItemStack(SpellModule.BOOK_OF_GARBAGE_COLLECTION.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, book);
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atBottomCenterOf(base.offset(0, 1, 8)));
            SpellModule.BOOK_OF_GARBAGE_COLLECTION.get().press(player, book, false);
            helper.runAfterDelay(30, () -> {
                Vec3 hole = Vec3.atBottomCenterOf(base.offset(0, 1, 8));
                check(helper, !token.isAlive() || token.position().distanceTo(hole) < 2.5, "the black hole did not pull: " + token.position().distanceTo(hole));
                token.discard();
                leave(player);
                helper.succeed();
            });
        });
    }
}
