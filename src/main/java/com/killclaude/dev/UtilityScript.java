package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.utility.UtilityItem;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.grep.GrepPayload;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The UTILITIES page's buttons, and each of the ten used once on a floor of its own with a picture. {@code KC_SELFTEST_ONLY=utilities}. */
final class UtilityScript {
    private UtilityScript() {}

    private static final BlockPos AT = new BlockPos(400, (int) Playground.STAND_Y + 20, 400);

    static void utilities(Map<String, PlacedButton> buttons) {
        for (Item item : UtilityModule.all()) {
            String id = BuiltInRegistries.ITEM.getKey(item).getPath();
            press(buttons, "utilities/" + id, 4);
            then(2, player -> check("utilities: " + id + " is given full", player.getMainHandItem().is(item) && player.getMainHandItem().getCount() == item.getDefaultMaxStackSize(), player.getMainHandItem().toString()));
        }
        shot("hotbar", 20);
        then(1, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            for (int x = -16; x <= 16; x++) {
                for (int z = -12; z <= 30; z++) {
                    level.setBlock(AT.offset(x, -1, z), ((x + z & 1) == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState(), 3);
                    for (int y = 0; y <= 12; y++) level.setBlock(AT.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        });

        scene(UtilityModule.STOP_BUTTON.get(), 12, false);
        then(10, player -> {
            enemy(player, EnemyEntities.SCRAPER.get(), -2, 4);
            enemy(player, EnemyEntities.SCRAPER.get(), 2, 4);
            shots(player, 14);
        });
        shot("stop_button_before", 1);
        use(false, 3);
        shot("stop_button_after", 10);

        scene(UtilityModule.LOGIC_BOMB.get(), 25, false);
        then(10, player -> enemy(player, EnemyEntities.SCRAPER.get(), 1, 6));
        use(false, 25);
        shot("logic_bomb_stuck", 8);
        use(true, 2);
        shot("logic_bomb_blast", 20);

        scene(UtilityModule.HONEYPOT.get(), 15, false);
        then(10, player -> {
            for (int x = -6; x <= 6; x += 4) enemy(player, EnemyEntities.SCRAPER.get(), x, 12).setNoAi(false);
        });
        use(false, 50);
        shot("honeypot_lure", 40);
        for (int i = 0; i < 6; i++) shot("honeypot_burst_" + i, 6);

        scene(UtilityModule.GREP.get(), 0, false);
        then(10, player -> {
            for (int x = -7; x <= 7; x++) {
                for (int y = 0; y <= 5; y++) player.serverLevel().setBlock(AT.offset(x, y, 7), Blocks.STONE_BRICKS.defaultBlockState(), 3);
            }
            for (int x = -4; x <= 4; x += 4) enemy(player, EnemyEntities.SCRAPER.get(), x, 12);
        });
        shot("grep_wall", 2);
        // The playground has no chests of a run: the three colours of places, sent as the server would, before a real one is on.
        then(10, player -> {
            Vec3 at = Vec3.atBottomCenterOf(AT);
            KcNetwork.sendToPlayer(player, new GrepPayload(false, 200, at.x, at.y, at.z, List.of(
                    new GrepPayload.Mark(GrepPayload.CHEST, -1, at.x - 4, at.y + 0.5, at.z + 10),
                    new GrepPayload.Mark(GrepPayload.HIDDEN_CHEST, -1, at.x, at.y + 0.5, at.z + 10),
                    new GrepPayload.Mark(GrepPayload.SECRET, -1, at.x + 4, at.y + 0.5, at.z + 10))));
        });
        shot("grep_places", 4);
        use(false, 14);
        shot("grep_enemies", 10);
        then(1, player -> {
            for (int x = -7; x <= 7; x++) {
                for (int y = 0; y <= 5; y++) player.serverLevel().setBlock(AT.offset(x, y, 7), Blocks.AIR.defaultBlockState(), 3);
            }
            KcNetwork.sendToPlayer(player, new GrepPayload(false, 0, 0, 0, 0, List.of()));
        });

        scene(UtilityModule.THERMAL_PASTE.get(), 25, false);
        then(10, player -> {
            enemy(player, EnemyEntities.SCRAPER.get(), -1, 6);
            enemy(player, EnemyEntities.SCRAPER.get(), 2, 7);
        });
        use(false, 55);
        shot("thermal_paste", 10);

        scene(UtilityModule.LAUNCH_PAD.get(), 35, false);
        use(false, 20);
        shot("launch_pad", 6);
        then(1, player -> {
            player.getInventory().clearContent();
            player.getCooldowns().removeCooldown(UtilityModule.LAUNCH_PAD.get());
        });
        double[] highest = {0};
        then(1, player -> walk("w"));
        for (int i = 0; i < 24; i++) {
            then(1, player -> {
                double up = player.getY() - AT.getY();
                if (up > 1 && PlaygroundSelfTest.walk.length() > 0) {
                    walk("");
                    PlaygroundSelfTest.shotName = "kc_utility_launch_pad_air";
                }
                highest[0] = Math.max(highest[0], up);
            });
        }
        then(30, player -> {
            walk("");
            check("utilities: walking onto a launch pad flings", highest[0] > 3, "up " + highest[0]);
        });

        scene(UtilityModule.SAFE_MODE.get(), 8, false);
        use(false, 10);
        then(1, player -> shots(player, 10));
        shot("safe_mode_inside", 8);
        then(4, player -> PlaygroundSelfTest.backCamera = true);
        then(1, player -> shots(player, 9));
        shot("safe_mode_outside", 10);
        then(1, player -> PlaygroundSelfTest.backCamera = false);

        scene(UtilityModule.PUSH_TO_PROD.get(), 12, false);
        then(10, player -> enemy(player, EnemyEntities.SCRAPER.get(), 0, 7));
        use(false, 14);
        shot("push_to_prod_warning", 18);
        then(3, player -> {});
        shot("push_to_prod_landed", 10);

        scene(UtilityModule.FREE_TRIAL.get(), 5, false);
        use(false, 30);
        shot("free_trial", 5);
        // And sudo on top of it, so that both countdowns are up.
        then(5, player -> give(player, UtilityModule.SUDO.get(), 5));
        use(false, 8);
        shot("sudo_and_trial", 10);
        then(60, player -> PlaygroundSelfTest.backCamera = true);
        shot("sudo_behind", 10);
        then(1, player -> {
            PlaygroundSelfTest.backCamera = false;
            player.getInventory().clearContent();
            clear(player);
        });
    }

    /** A clean floor, the player at its near end looking along it, and a full slot of the item. */
    private static void scene(Item item, float pitch, boolean fly) {
        then(1, player -> {
            clear(player);
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5, Set.of(), 0f, pitch);
        });
        then(45, player -> give(player, item, 0));
    }

    private static void clear(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.serverLevel().getEntities((Entity) null, new AABB(AT).inflate(48), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
    }

    private static void give(ServerPlayer player, Item item, int slot) {
        player.getInventory().setItem(slot, new ItemStack(item, item.getDefaultMaxStackSize()));
        player.getInventory().selected = slot;
        player.connection.send(new ClientboundSetCarriedItemPacket(slot));
    }

    private static Mob enemy(ServerPlayer player, EntityType<? extends Mob> type, int x, int z) {
        Mob mob = type.create(player.serverLevel());
        mob.moveTo(Vec3.atBottomCenterOf(AT.offset(x, 0, z)).x, AT.getY(), AT.getZ() + z + 0.5, 180f, 0f);
        mob.setNoAi(true);
        player.serverLevel().addFreshEntity(mob);
        return mob;
    }

    private static void shots(ServerPlayer player, int from) {
        for (int x = -2; x <= 2; x++) {
            EnemyProjectiles.spawn(player.serverLevel(), null, Vec3.atCenterOf(AT.offset(x, 1, from)), new Vec3(0, 0, -1), 5,
                    ProjectileColor.ORANGE, 1f, KcIds.id("test"), 80);
        }
    }

    private static void use(boolean secondary, int after) {
        then(after, player -> {
            ItemStack stack = player.getMainHandItem();
            int before = stack.getCount();
            if (stack.getItem() instanceof UtilityItem item) item.press(player, stack, secondary);
            if (!secondary) check("utilities: " + item(player) + " did its job", stack.isEmpty() || stack.getCount() < before || !player.getMainHandItem().is(stack.getItem()), "count " + before + " to " + stack.getCount());
        });
    }

    private static String item(ServerPlayer player) {
        return BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
    }

    private static void walk(String keys) {
        PlaygroundSelfTest.walk = keys;
    }

    private static void shot(String name, int after) {
        then(after, player -> PlaygroundSelfTest.shotName = "kc_utility_" + name);
    }
}
