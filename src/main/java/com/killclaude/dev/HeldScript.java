package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.backCamera;
import static com.killclaude.dev.PlaygroundSelfTest.bladeKeys;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.holdUse;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The look of every melee weapon, between a wand and a gun: in your own hand, from behind, from the front,
 * swung, in the slots and on the ground. For {@link PlaygroundSelfTest}. A new weapon adds its id here.
 */
final class HeldScript {
    private HeldScript() {}

    private static final String[] WEAPONS = {"blade", "reply_all", "pointer", "tab_shift", "legacy_code", "git_pull", "ban_hammer", "zero_latency", "singularity", "hard_fork", "backslash", "brute_force", "cron_job", "ping", "force_quit", "daisy_chain", "cherry_picks", "throw_exception"};

    /** Only these, by id and with commas in between, when there is no time for all of them. */
    private static final String ONLY = System.getenv("KC_HELD");

    static void held(Map<String, PlacedButton> buttons) {
        // A number is the ticks a step stands before the next one.
        then(10, player -> {
            player.getInventory().clearContent();
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), 0.5, Playground.STAND_Y, -20.5, 0f, 0f);
            List<ItemStack> all = all();
            for (int i = 0; i < Math.min(9, all.size()); i++) player.getInventory().setItem(i, all.get(i));
            closeUp = true;
        });
        for (int i = 0; i < all().size(); i++) {
            int slot = i;
            then(20, player -> {
                // The last one's special may have carried them away.
                player.teleportTo(player.serverLevel(), 0.5, Playground.STAND_Y, -20.5, 0f, 0f);
                // There are more of them than slots.
                player.getInventory().setItem(slot % 9, all().get(slot));
                player.getInventory().selected = slot % 9;
                player.connection.send(new ClientboundSetCarriedItemPacket(slot % 9));
                look(player, new Vec3(0.5, Playground.STAND_Y + 1.6, 0));
            });
            then(12, player -> backCamera = true);
            then(12, player -> {
                backCamera = false;
                frontCamera = true;
            });
            then(8, player -> frontCamera = false);
            if (slot >= all().size() - 2) continue;
            // With the real keys: both buttons, one after the other.
            then(30, player -> bladeKeys = "");
            then(30, player -> bladeKeys = null);
            then(4, player -> holdUse = true);
            then(40, player -> holdUse = false);
        }
        then(40, player -> {
            player.getInventory().clearContent();
            List<ItemStack> all = all();
            for (int i = 0; i < all.size(); i++) {
                ItemEntity item = new ItemEntity(player.level(), 2.5 - i * 0.8, Playground.STAND_Y + 0.2, -18, all.get(i), 0, 0, 0);
                item.setNeverPickUp();
                player.level().addFreshEntity(item);
            }
            look(player, new Vec3(0.5, Playground.STAND_Y, -17.8));
        });
        then(5, player -> {
            player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8)).forEach(ItemEntity::discard);
        });
        // From the side, in the hands of stands.
        then(30, player -> {
            List<ItemStack> all = all();
            CompoundTag arms = new CompoundTag();
            arms.putBoolean("ShowArms", true);
            for (int i = 0; i < all.size(); i++) {
                ArmorStand stand = new ArmorStand(player.level(), 0, 0, 0);
                stand.readAdditionalSaveData(arms);
                stand.moveTo(4.5 - i % 3 * 3, Playground.STAND_Y + i / 3 * 2.2, -16, 90, 0);
                stand.setNoGravity(true);
                stand.setItemInHand(InteractionHand.MAIN_HAND, all.get(i));
                player.level().addFreshEntity(stand);
            }
            look(player, new Vec3(0.5, Playground.STAND_Y + 1.9, -16));
        });
        then(1, player -> {
            player.serverLevel().getEntitiesOfClass(ArmorStand.class, player.getBoundingBox().inflate(9)).forEach(ArmorStand::discard);
            closeUp = false;
        });
    }

    private static List<ItemStack> all() {
        List<ItemStack> out = new ArrayList<>();
        for (String id : ONLY == null ? WEAPONS : ONLY.split(",")) out.add(new ItemStack(BuiltInRegistries.ITEM.get(KcIds.id(id))));
        out.add(new ItemStack(Wands.SPARK_WAND.get()));
        out.add(GunBuilds.create("token_stream"));
        return out;
    }
}
