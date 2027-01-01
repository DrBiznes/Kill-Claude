package com.killclaude.combat.gun.own;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.dev.GunRange;
import com.killclaude.dev.ItemTextGameTests;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** For the tests in the guns' folders. */
public final class GunTests {
    private GunTests() {}

    /** Puts a fresh one in the shooter's hand, ready to fire. */
    public static ItemStack hold(GunRange range, OwnGun gun) {
        ItemStack stack = GunBuilds.create(gun.id());
        range.player().setItemInHand(InteractionHand.MAIN_HAND, stack);
        ArtificeBridge.readyForTest(range.player());
        return stack;
    }

    /** The shots of this kind near the shooter. */
    public static <T extends OwnShot> List<T> flying(GunRange range, Class<T> kind) {
        return range.level().getEntitiesOfClass(kind, range.player().getBoundingBox().inflate(12, 3, 12));
    }

    public static float hurt(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    /** It fires, hits the one five blocks ahead, and a round is gone. */
    public static void hits(GameTestHelper helper, OwnGun gun) {
        GunRange range = GunRange.at(helper, new BlockPos(0, 100, -10), 5);
        hold(range, gun);
        helper.runAtTickTime(8, () -> {
            range.reset();
            check(helper, range.fire(), gun.id() + " did not fire");
            ItemStack held = range.player().getMainHandItem();
            check(helper, ArtificeBridge.magazineCount(held) == GunKit.magazineCapacity(held) - 1, "it cost no round");
        });
        helper.runAtTickTime(30, () -> {
            check(helper, range.dealt() > 0, gun.id() + " hit nothing");
            range.done(helper);
        });
    }

    /** Every number in its description, in order, is the one the code has. */
    public static void says(GameTestHelper helper, OwnGun gun, double... numbers) {
        List<String> wrong = new ArrayList<>();
        ItemTextGameTests.says(wrong, "killclaude.gun." + gun.id() + ".desc", numbers);
        check(helper, wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
