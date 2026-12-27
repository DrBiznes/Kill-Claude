package com.killclaude.stats;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.run.Run;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** A few lines about how it went, for each player back in the hub. */
public final class Summary {
    private Summary() {}

    public static List<Component> lines(Run run, ServerPlayer player) {
        try {
            return made(run, player);
        } catch (RuntimeException e) {
            // The way home matters more than a few numbers.
            KillClaude.LOGGER.error("[stats] no summary", e);
            return List.of();
        }
    }

    private static List<Component> made(Run run, ServerPlayer player) {
        RunStats stats = RunStats.of(run);
        PlayerStats mine = stats == null ? null : stats.player(player.getUUID());
        if (mine == null) return List.of();
        List<Component> out = new ArrayList<>();
        Map<String, Double> dealt = mine.of(Measure.DEALT);
        if (!dealt.isEmpty()) out.add(line("dealt", whole(mine.sum(Measure.DEALT)), weapon(most(dealt))));
        Map<String, Double> taken = new HashMap<>();
        mine.of(Measure.TAKEN).forEach((by, much) -> taken.merge(by.split("/")[0], much, Double::sum));
        if (!taken.isEmpty()) out.add(line("taken", whole(mine.sum(Measure.TAKEN)), cause(most(taken))));
        if (mine.sum(Measure.EARNED) > 0) out.add(line("tokens", whole(mine.sum(Measure.EARNED)), whole(mine.sum(Measure.SPENT))));
        if (stats.players().size() > 1) {
            Map.Entry<UUID, PlayerStats> best = stats.players().entrySet().stream().max(Comparator.comparingInt(e -> e.getValue().allKills())).orElseThrow();
            ServerPlayer who = player.server.getPlayerList().getPlayer(best.getKey());
            if (who != null && best.getValue().allKills() > 0) out.add(line("best", who.getDisplayName(), best.getValue().allKills()));
        }
        return out;
    }

    private static MutableComponent line(String key, Object... with) {
        return Component.translatable("killclaude.stats." + key, with).withStyle(ChatFormatting.GRAY);
    }

    private static int whole(double much) {
        return (int) Math.round(much);
    }

    static String most(Map<String, Double> sums) {
        return sums.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    private static Component weapon(String id) {
        for (WeaponLoot.Entry entry : WeaponLoot.all()) if (entry.id().equals(id)) return entry.stack().get().getHoverName();
        for (String mod : List.of(KillClaude.MODID, "irons_artifice")) {
            // Null for what can't be an id, like Minecraft's own genericKill.
            ResourceLocation at = ResourceLocation.tryBuild(mod, id);
            var item = at == null ? java.util.Optional.<net.minecraft.world.item.Item>empty() : BuiltInRegistries.ITEM.getOptional(at);
            if (item.isPresent()) return item.get().getDescription();
        }
        return other(id);
    }

    private static Component cause(String id) {
        ResourceLocation at = ResourceLocation.tryBuild(KillClaude.MODID, id);
        return at == null ? other(id) : BuiltInRegistries.ENTITY_TYPE.getOptional(at).map(type -> type.getDescription()).orElseGet(() -> other(id));
    }

    /** What is neither an item nor an enemy. A new one without a text shows its id in words. */
    private static Component other(String id) {
        String path = id.substring(id.lastIndexOf('/') + 1);
        return Component.translatableWithFallback("killclaude.stats.by." + path, path.replace('_', ' '));
    }
}
