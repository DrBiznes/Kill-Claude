package com.killclaude.ai;

import com.killclaude.combat.loot.WeaponLoot;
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
 * they do are read from there. The rest stands here until each thing brings its own sentence; a test fails when one is missing.
 */
public final class Facts {
    private Facts() {}

    private static final Map<String, String> BRANCHES = new LinkedHashMap<>();
    private static final Map<String, String> ENEMIES = new LinkedHashMap<>();
    private static final Map<String, String> WEAPONS = new LinkedHashMap<>();

    static {
        BRANCHES.put("moving_parts", "A garden railway. Decks, lifts and a turntable that keep moving over a drop. Boss: the Stationmaster, hit from behind.");
        BRANCHES.put("containment", "A walled playground. Locked rooms full of enemies, little jumping. Boss: the Hall Monitor, who runs into posts.");
        BRANCHES.put("load_test", "A quay warehouse. Push heavy crates onto plates. Boss: the Dockhand, who throws crates.");
        BRANCHES.put("line_of_sight", "An observatory in a cliff. Swing over gaps with the Hookshot. Boss: the Stargazer, hooked by its handles.");
        BRANCHES.put("drop_tower", "A fairground ride. Climb it, then drop on things. Boss: the High Striker, beaten by falling on its pad.");
        BRANCHES.put("greenhouse", "A dome with a giant flower. Valves raise the water, and you swim up. Boss: the Gardener, hit while it drinks.");

        ENEMIES.put("token", "Small and quick, comes in groups, hits up close.");
        ENEMIES.put("cursor", "Flies and shoots aimed shots from a distance.");
        ENEMIES.put("spinner", "Big, fills the room with spirals of shots.");

        WEAPONS.put("token_stream", "gun, fast stream of weak bullets");
        WEAPONS.put("hot_path", "gun, sets things on fire and the fire spreads");
        WEAPONS.put("breaking_change", "shotgun with a kick that throws you back");
        WEAPONS.put("full_stop", "heavy gun, slow and hard");
        WEAPONS.put("edge_case", "revolver whose bullets bounce off walls");
        WEAPONS.put("long_context", "long rifle with a scope");
        WEAPONS.put("blade", "a sword");
    }

    static @org.jetbrains.annotations.Nullable String branch(String id) {
        return BRANCHES.get(id);
    }

    static @org.jetbrains.annotations.Nullable String enemy(String id) {
        return ENEMIES.get(id);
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
        String key = "item.killclaude." + id + ".desc";
        return Language.getInstance().has(key) ? Component.translatable(key).getString() : null;
    }

    /** Everything that has no sentence, for the test. */
    public static List<String> missing() {
        List<String> out = new ArrayList<>();
        List<String> wings = new ArrayList<>(Wings.sealed());
        wings.addAll(Wings.buildings());
        for (String wing : wings) if (branch(wing) == null) out.add("branch " + wing);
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
        BRANCHES.forEach((id, text) -> out.add("  " + id + ": " + text));
        out.add("ENEMIES");
        ENEMIES.forEach((id, text) -> out.add("  " + id + ": " + text));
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
