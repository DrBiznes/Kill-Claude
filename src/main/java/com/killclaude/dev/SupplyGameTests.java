package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KillClaude;
import com.killclaude.director.LootRolls;
import com.killclaude.director.Pacer;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.utility.UtilityItem;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.stopbutton.StopButtonItem;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Where utilities come from (docs/UTILITIES.md §3): supply chests, elites and the Stop Button at the start of a layer. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SupplyGameTests {
    private SupplyGameTests() {}

    private static final String BATCH = "supply";

    private static int count(List<ItemStack> loot) {
        return (int) loot.stream().filter(stack -> stack.getItem() instanceof UtilityItem).count();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void supplyChestsGiveUtilities(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        for (int layer = 1; layer <= 3; layer++) {
            int commons = 0;
            for (int seed = 0; seed < 300; seed++) {
                List<ItemStack> loot = LootRolls.supply(player, layer, seed * 7919L);
                check(helper, count(loot) == LootRolls.SUPPLY_UTILITIES, "layer " + layer + " gave " + loot);
                commons += (int) loot.stream().filter(stack -> stack.getItem() instanceof UtilityItem && ItemTiers.of(stack) == Tier.COMMON).count();
            }
            KillClaude.LOGGER.info("[loot] supply chests on layer {}: {} of 600 utilities were Common", layer, commons);
            check(helper, layer == 1 ? commons > 400 : commons < 400, "layer " + layer + " gave " + commons + " Commons in 600");
        }
        leave(player);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void elitesDropUtilities(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-40, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        LivingEntity plain = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 6))), elite = token(level, Vec3.atBottomCenterOf(base.offset(3, 1, 6)));
        elite.addTag(Modifiers.STRONG);
        AABB room = new AABB(base).inflate(24);
        Pacer pacer = new Pacer(4711);
        helper.runAtTickTime(20, () -> {
            int[] dropped = new int[2];
            LivingEntity[] killed = {plain, elite};
            for (int which = 0; which < 2; which++) {
                for (int i = 0; i < 400; i++) {
                    pacer.killed(player, killed[which]);
                    for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, room)) {
                        if (item.getItem().getItem() instanceof UtilityItem) dropped[which]++;
                        item.discard();
                    }
                }
            }
            check(helper, dropped[0] == 0, "an ordinary enemy dropped " + dropped[0] + " utilities");
            check(helper, dropped[1] > 60 && dropped[1] < 140, "400 elites dropped " + dropped[1] + " utilities");
            plain.discard();
            elite.discard();
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void stopButtonTopUp(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(40, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.setGameMode(GameType.ADVENTURE);
        var button = UtilityModule.STOP_BUTTON.get();
        StopButtonItem.topUp(player);
        StopButtonItem.topUp(player);
        check(helper, player.getInventory().countItem(button) == 1, "has " + player.getInventory().countItem(button));

        player.getInventory().clearContent();
        for (int i = 0; i < 9; i++) player.getInventory().setItem(i, new ItemStack(UtilityModule.LOGIC_BOMB.get(), 5));
        helper.runAtTickTime(20, () -> {
            AABB room = new AABB(base).inflate(8);
            StopButtonItem.topUp(player);
            check(helper, player.getInventory().countItem(UtilityModule.LOGIC_BOMB.get()) == 45, "something in the full hotbar is gone");
            List<ItemEntity> lying = level.getEntitiesOfClass(ItemEntity.class, room, item -> item.getItem().is(button));
            check(helper, lying.size() == 1 && player.getUUID().equals(lying.get(0).getTarget()), "not at their feet for them: " + lying);
            lying.forEach(ItemEntity::discard);
            leave(player);
            helper.succeed();
        });
    }
}
