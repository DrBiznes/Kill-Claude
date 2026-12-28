package com.killclaude.ai;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.layout.Wings;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/**
 * His catalogue: a sentence for everything he can talk about or choose (harness §7). Items that say on their own card what
 * they do are read from there, and branches and enemies from their entries. The rest stands here until each thing brings its
 * own sentence; a test fails when one is missing.
 */
public final class Facts {
    private Facts() {}

    private static final Map<String, String> WEAPONS = new LinkedHashMap<>();

    static {
        WEAPONS.put("token_stream", "gun, fast stream of weak bullets");
        WEAPONS.put("hot_path", "gun, sets things on fire and the fire spreads");
        WEAPONS.put("breaking_change", "shotgun with a kick that throws you back");
        WEAPONS.put("full_stop", "heavy gun, slow and hard");
        WEAPONS.put("edge_case", "revolver whose bullets bounce off walls");
        WEAPONS.put("long_context", "long rifle with a scope");
        WEAPONS.put("blade", "a sword");
    }

    /** What a weapon of the pool does, or null if nobody has written it down. */
    public static @org.jetbrains.annotations.Nullable String weapon(String id) {
        String here = WEAPONS.get(id);
        return here != null ? here : card(id);
    }

    public static @org.jetbrains.annotations.Nullable String passive(Passive passive) {
        return card(passive.id);
    }

    private static @org.jetbrains.annotations.Nullable String card(String id) {
        String key = "item.killclaude." + id;
        if (!Language.getInstance().has(key + ".desc")) return null;
        String brief = Component.translatable(key + ".desc").getString();
        return Language.getInstance().has(key + ".more") ? brief + " " + Component.translatable(key + ".more").getString() : brief;
    }

    /** Everything that has no sentence, for the test. */
    public static List<String> missing() {
        List<String> out = new ArrayList<>();
        for (Wings.Wing wing : Wings.all()) if (wing.says() == null) out.add("branch " + wing.id());
        for (Enemy<?> enemy : EnemyEntities.forSale()) if (enemy.says() == null) out.add("enemy " + enemy.id().getPath());
        for (WeaponLoot.Entry entry : WeaponLoot.all()) if (weapon(entry.id()) == null) out.add("weapon " + entry.id());
        for (Passive passive : Passive.values()) if (passive(passive) == null) out.add("item " + passive.id);
        return out;
    }

    private static List<String> page;

    /** The part of the page that stays the same for a whole layer. */
    public static synchronized List<String> page() {
        if (page != null) return page;
        List<String> out = new ArrayList<>();
        out.add("CARDS");
        for (Card card : Card.allBuilt()) out.add("  " + card.id() + ": " + card.says);
        out.add("OPENINGS");
        for (Opening opening : Opening.values()) if (opening != Opening.NOW) out.add("  " + opening.id() + ": " + opening.says);
        out.add("BRANCHES");
        for (Wings.Wing wing : Wings.all()) out.add("  " + wing.id() + ": " + wing.says());
        out.add("ENEMIES");
        for (Enemy<?> enemy : EnemyEntities.forSale()) out.add("  " + enemy.id().getPath() + ": " + enemy.says());
        out.add("WEAPONS");
        for (WeaponLoot.Entry entry : WeaponLoot.all()) {
            out.add("  " + entry.stack().get().getHoverName().getString() + " (" + entry.tier().name().toLowerCase(java.util.Locale.ROOT) + "): " + weapon(entry.id()));
        }
        out.add("ITEMS, they work by being carried");
        for (Passive passive : Passive.values()) {
            out.add("  " + ItemModule.item(passive).getDescription().getString() + " (" + passive.tier.name().toLowerCase(java.util.Locale.ROOT) + "): " + passive(passive));
        }
        page = List.copyOf(out);
        return page;
    }
}
