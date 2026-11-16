package com.killclaude.world;

import com.killclaude.KcIds;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Snapshot of a player's survival state taken when they enter the arena (CONTRACT design call 5).
 * Kept as plain NBT in a player attachment, so it is written in the same player file as the
 * cleared inventory: a save contains either both or neither. Stand-in for the M0 isolation module.
 */
public record ArenaStash(CompoundTag data) {
    public static final Codec<ArenaStash> CODEC = CompoundTag.CODEC.xmap(ArenaStash::new, ArenaStash::data);

    public static ArenaStash capture(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        Inventory inv = player.getInventory();
        tag.put("Inventory", inv.save(new ListTag()));
        tag.putInt("SelectedSlot", inv.selected);

        tag.putInt("XpLevel", player.experienceLevel);
        tag.putFloat("XpProgress", player.experienceProgress);
        tag.putInt("XpTotal", player.totalExperience);

        tag.putFloat("Health", player.getHealth());
        tag.putFloat("Absorption", player.getAbsorptionAmount());

        CompoundTag food = new CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        tag.put("Food", food);

        ListTag effects = new ListTag();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            effects.add(effect.save());
        }
        tag.put("Effects", effects);

        tag.putString("GameMode", player.gameMode.getGameModeForPlayer().getName());

        tag.putString("Dimension", player.level().dimension().location().toString());
        tag.putDouble("X", player.getX());
        tag.putDouble("Y", player.getY());
        tag.putDouble("Z", player.getZ());
        tag.putFloat("Yaw", player.getYRot());
        tag.putFloat("Pitch", player.getXRot());
        return new ArenaStash(tag);
    }

    /**
     * Puts everything except the position back. Replaces the whole inventory, so the caller must
     * have removed anything worth keeping (there is nothing: arena items are disposable).
     */
    public void apply(ServerPlayer player) {
        Inventory inv = player.getInventory();
        inv.load(data.getList("Inventory", Tag.TAG_COMPOUND));
        stripKit(player);
        inv.selected = Mth.clamp(data.getInt("SelectedSlot"), 0, Inventory.getSelectionSize() - 1);
        player.connection.send(new ClientboundSetCarriedItemPacket(inv.selected));

        player.experienceProgress = data.getFloat("XpProgress");
        player.totalExperience = data.getInt("XpTotal");
        player.setExperienceLevels(data.getInt("XpLevel"));

        player.removeAllEffects();
        ListTag effects = data.getList("Effects", Tag.TAG_COMPOUND);
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance effect = MobEffectInstance.load(effects.getCompound(i));
            if (effect != null) player.addEffect(effect);
        }

        player.setGameMode(GameType.byName(data.getString("GameMode"), GameType.SURVIVAL));
        player.getFoodData().readAdditionalSaveData(data.getCompound("Food"));
        player.setAbsorptionAmount(data.getFloat("Absorption"));
        applyHealth(player);

        player.inventoryMenu.broadcastChanges();
    }

    /** Saved health clamped to the current max. Run after the combat core has removed its max-health modifier. */
    public void applyHealth(ServerPlayer player) {
        player.setHealth(clampHealth(player, data.getFloat("Health")));
    }

    public static float clampHealth(ServerPlayer player, float health) {
        return Mth.clamp(health, 1.0f, player.getMaxHealth());
    }

    public float health() {
        return data.getFloat("Health");
    }

    public ResourceKey<Level> returnDimension() {
        ResourceLocation id = ResourceLocation.tryParse(data.getString("Dimension"));
        return ResourceKey.create(Registries.DIMENSION, id != null ? id : Level.OVERWORLD.location());
    }

    public Vec3 returnPos() {
        return new Vec3(data.getDouble("X"), data.getDouble("Y"), data.getDouble("Z"));
    }

    public float returnYaw() {
        return data.getFloat("Yaw");
    }

    public float returnPitch() {
        return data.getFloat("Pitch");
    }

    public static boolean isKitItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.equals(KcIds.BLADE) || id.equals(KcIds.REPEATER);
    }

    /** Kit items only exist inside the arena; remove any that reached a survival inventory. */
    public static void stripKit(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isKitItem(inv.getItem(i))) inv.setItem(i, ItemStack.EMPTY);
        }
    }
}
