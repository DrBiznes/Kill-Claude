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
import java.util.Locale;
import java.util.Map;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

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
    public static @Nullable String weapon(String id) {
        String here = WEAPONS.get(id);
        return here != null ? here : card(id);
    }

    public static @Nullable String passive(Passive passive) {
        return card(passive.id);
    }

    private static @Nullable String card(String id) {
        String key = "item.killclaude." + id;
        if (!Language.getInstance().has(key + ".desc")) return null;
        String brief = Component.translatable(key + ".desc").getString();
        return Language.getInstance().has(key + ".more") ? brief + " " + Component.translatable(key + ".more").getString() : brief;
    }

    /** What a passive or a weapon is called, or null for anything that isn't worth talking about, such as bullets. */
    static @Nullable String name(String id) {
        for (Passive passive : Passive.values()) if (passive.id.equals(id)) return ItemModule.item(passive).getDescription().getString();
        for (WeaponLoot.Entry entry : WeaponLoot.all()) if (entry.id().equals(id)) return entry.stack().get().getHoverName().getString();
        return null;
    }

    static @Nullable String branch(String id) {
        for (Wings.Wing wing : Wings.all()) if (wing.id().equals(id) && wing.says() != null) return wing.title().getString() + ": " + wing.says();
        return null;
    }

    private static Map<String, String> book;

    /** Everything with a name, in small letters, and what there is to say about it. */
    private static synchronized Map<String, String> book() {
        if (book != null) return book;
        Map<String, String> out = new LinkedHashMap<>();
        for (Wings.Wing wing : Wings.all()) out.put(wing.title().getString(), String.valueOf(wing.says()));
        for (Enemy<?> enemy : EnemyEntities.forSale()) out.put(enemy.id().getPath().replace('_', ' '), String.valueOf(enemy.says()));
        for (WeaponLoot.Entry entry : WeaponLoot.all()) out.put(entry.stack().get().getHoverName().getString(), String.valueOf(weapon(entry.id())));
        for (Passive passive : Passive.values()) out.put(ItemModule.item(passive).getDescription().getString(), String.valueOf(passive(passive)));
        book = out;
        return out;
    }

    /** What is known about the things a text names, a few at most. So a page only ever holds what it needs. */
    static List<String> about(String text) {
        String words = " " + text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ") + " ";
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> entry : book().entrySet()) {
            String name = entry.getKey().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
            if (!name.isEmpty() && (words.contains(" " + name + " ") || words.contains(" " + name + "s "))) out.add(entry.getKey() + ": " + entry.getValue());
            if (out.size() == 4) break;
        }
        return out;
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

    /** Everything he could be told about, for the playground. A model only ever gets what is about the moment. */
    public static List<String> page() {
        List<String> out = new ArrayList<>(cards());
        book().forEach((name, says) -> out.add("  " + name + ": " + says));
        return out;
    }

    static List<String> cards() {
        List<String> out = new ArrayList<>();
        out.add("CARDS");
        for (Card card : Card.allBuilt()) out.add("  " + card.id() + ": " + card.says);
        out.add("OPENINGS");
        for (Opening opening : Opening.values()) if (opening != Opening.NOW) out.add("  " + opening.id() + ": " + opening.says);
        return out;
    }
}
