package com.killclaude.meta.unlock;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.spell.SpellModule;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a defeated enemy counts as. In here because nobody else may see it. */
@GameTestHolder(KillClaude.MODID)
public final class DeedGameTests {
    private DeedGameTests() {}

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "deeds")
    public static void killsCountForWhatTheyAre(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(at.getX(), at.getY(), at.getZ());
        player.setOnGround(true);
        LivingEntity target = EntityType.ZOMBIE.create(helper.getLevel());
        target.moveTo(at.getX() + 3, at.getY(), at.getZ());
        is(helper, player, target, ItemStack.EMPTY, Set.of());
        is(helper, player, target, GunBuilds.create("token_stream"), Set.of(Deed.GUN_KILLS));
        is(helper, player, target, new ItemStack(MeleeModule.POINTER.get()), Set.of(Deed.MELEE_KILLS));
        is(helper, player, target, new ItemStack(SpellModule.SPARK_WAND.get()), Set.of(Deed.SPELL_KILLS));
        target.moveTo(at.getX() + DeedWatch.FAR + 1, at.getY(), at.getZ());
        is(helper, player, target, ItemStack.EMPTY, Set.of(Deed.FAR_KILLS));
        target.moveTo(at.getX() + 3, at.getY(), at.getZ());
        target.igniteForTicks(100);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100));
        is(helper, player, target, ItemStack.EMPTY, Set.of(Deed.BURN_KILLS, Deed.COLD_KILLS));
        target.discard();
        player.setOnGround(false);
        is(helper, player, null, ItemStack.EMPTY, Set.of(Deed.AIR_KILLS));
        helper.succeed();
    }

    private static void is(GameTestHelper helper, ServerPlayer player, LivingEntity target, ItemStack hand, Set<Deed> should) {
        player.setItemInHand(InteractionHand.MAIN_HAND, hand);
        Set<Deed> is = DeedWatch.deeds(player, target);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(is.equals(should), "with " + hand + ": " + is + ", not " + should);
    }
}
