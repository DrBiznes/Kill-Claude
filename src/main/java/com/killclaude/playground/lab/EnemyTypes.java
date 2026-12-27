package com.killclaude.playground.lab;

import com.killclaude.KillClaude;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BossEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/** Every enemy the mod registers, weakest first. Nobody lists them here: a new one is found by itself. Needs a running server. */
public final class EnemyTypes {
    private EnemyTypes() {}

    /** @param path the id without the namespace */
    public record Entry(ResourceLocation id, String path, String name, float health, float width, float height, boolean boss) {}

    private static @Nullable List<Entry> all;

    /** Bosses too. */
    public static synchronized List<Entry> all() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (all != null || server == null) return all == null ? List.of() : all;
        List<Entry> found = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals(KillClaude.MODID) || !DefaultAttributes.hasSupplier(type)) continue;
            // A type doesn't know its class, so ask one that never enters the world.
            Entity sample = type.create(server.overworld());
            if (sample instanceof KcEnemyEntity enemy) {
                found.add(new Entry(id, id.getPath(), type.getDescription().getString(), enemy.getMaxHealth(), enemy.getBbWidth(), enemy.getBbHeight(),
                        enemy instanceof BossEntity));
            }
            if (sample != null) sample.discard();
        }
        found.sort(java.util.Comparator.comparingDouble(Entry::health).thenComparing(Entry::path));
        all = List.copyOf(found);
        return all;
    }

    /** The ones that turn up in ordinary fights. */
    public static List<Entry> common() {
        return all().stream().filter(e -> !e.boss()).toList();
    }
}
