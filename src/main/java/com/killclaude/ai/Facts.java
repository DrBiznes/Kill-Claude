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
        WEAPONS.put("hello_world", "revolver, plain and quick to reload");
        WEAPONS.put("quick_reply", "revolver, very fast shots");
        WEAPONS.put("long_poll", "scoped musket, one shot at a time");
        WEAPONS.put("hard_stop", "pistol, one heavy shot that knocks back");
        WEAPONS.put("batch_job", "shotgun whose pellets go through enemies");
        WEAPONS.put("steady_state", "automatic rifle, steady");
        WEAPONS.put("straight_line", "rifle whose bullets never drop");
        WEAPONS.put("live_wire", "fast revolver, lightning jumps between enemies");
        WEAPONS.put("deep_copy", "musket, one heavy shot through a whole line");
        WEAPONS.put("air_gapped", "revolver made for shooting in the air");
        WEAPONS.put("cold_cache", "pistol, freezes and bursts into ice");
        WEAPONS.put("linked_list", "rifle that chains enemies together");
        WEAPONS.put("pull_request", "musket that reels in whatever it hits");
        WEAPONS.put("spray_pray", "automatic shotgun, wild");
        WEAPONS.put("bounce_rate", "revolver whose bullets bounce three times");
        WEAPONS.put("heuristic", "revolver whose bullets seek enemies");
        WEAPONS.put("autopilot", "heavy rifle, automatic");
        WEAPONS.put("garbage_collector", "musket, opens a gravity well that pulls enemies in");
        WEAPONS.put("spin_up", "automatic rifle, stronger the longer it fires");
        WEAPONS.put("ghost_in_the_machine", "revolver, throws soul coins to shoot");
        WEAPONS.put("packet_storm", "shotgun, a cloud of pellets with lightning");
        WEAPONS.put("freeze_frame", "automatic rifle, freezes and bursts into ice");
        WEAPONS.put("flame_war", "automatic, sprays burning bullets");
        WEAPONS.put("infinite_loop", "revolver, very fast, some shots are free");
        WEAPONS.put("zero_day", "rifle, seeking bullets that pierce and spread lightning");
        WEAPONS.put("context_collapse", "musket, pulls everyone together and explodes");
        WEAPONS.put("monolith", "automatic rifle, ice and lightning, stronger the longer it fires");
        WEAPONS.put("verbose_mode", "fast stream of bullets, four at a time, wide");
        WEAPONS.put("keep_alive", "fast stream of bullets, kills refill it");
        WEAPONS.put("remote_call", "musket, stronger the farther away");
        WEAPONS.put("final_answer", "revolver, the last shot does triple damage");
        WEAPONS.put("cold_start", "revolver, freezes, first shot after a reload does double");
        WEAPONS.put("random_seed", "automatic rifle, every shot does random damage");
        WEAPONS.put("edge_network", "scoped rifle, stronger the farther away");
        WEAPONS.put("stream_of_consciousness", "fast stream of bullets with lightning, kills refill it");
        WEAPONS.put("duck_launcher", "launcher, rubber ducks that bounce twice and burst among a group");
        WEAPONS.put("popup_blocker", "automatic, windows stick to an enemy and the fifth closes them all with a bang");
        WEAPONS.put("not_found", "pistol whose bullets vanish and turn up behind the nearest enemy, even through walls");
        WEAPONS.put("kernel_panic", "grenade launcher whose shell goes off twice, the second blast bigger; best on packs that stand together");
        WEAPONS.put("beam_search", "beam gun that forks from whom it hits to three enemies near them; wants a pack");
        WEAPONS.put("ship_it", "rocket launcher, two slow rockets with a huge blast and four small homing rockets after it");
        WEAPONS.put("uplink", "marks a spot and a pillar of light comes down that follows the aim slowly; hurts everybody in it, weak against fast enemies");
        WEAPONS.put("blade", "a sword");
        WEAPONS.put("pointer", "a long spear, hits everyone in a line, can charge through a row");
        WEAPONS.put("tab_shift", "two quick swords, very close, can spin through a crowd");
        WEAPONS.put("legacy_code", "a huge slow stone sword whose every blow leaves a bleeding wound, can leap and smash the ground so that two rings of stone break out all round");
        WEAPONS.put("git_pull", "a halberd, wide sweeps, its hook pulls light enemies in and pulls them to heavy ones");
        WEAPONS.put("ban_hammer", "a huge hammer, its second blow marks enemies so they take more, can drop a giant gavel on a far enemy that flings light ones into walls");
        WEAPONS.put("zero_latency", "a katana, quick cuts a ghost blade repeats, can sheathe it to stop time within ten blocks for a few seconds, dash through the frozen enemies and set all the cuts off at once; bosses are only slowed");
        WEAPONS.put("singularity", "a sword as long as two people, slow huge swings, can raise it to drag every enemy within fourteen blocks to its feet and crush them there");
        WEAPONS.put("hard_fork", "a great trident, long thrusts, can throw it at the sky so it lands as big as a tower where they look and splits the ground into four cracks");
        WEAPONS.put("backslash", "a sabre, three quick cuts, can cut wide and leap back out of reach");
        WEAPONS.put("brute_force", "a club, two slow blows, can hold a blow back until it does more than twice as much");
        WEAPONS.put("cron_job", "a scythe, wide sweeps, can set a sweep to repeat four times at one spot whether they stay there or not");
        WEAPONS.put("ping", "a rapier, fast thin thrusts, can dart to an enemy up to fourteen blocks off, hit it and be back where they stood");
        WEAPONS.put("force_quit", "a great axe, slow heavy blows, one blow does triple to enemies at a third of their health or less and is ready again at once after a kill");
        WEAPONS.put("daisy_chain", "a sword of links on a chain, long narrow sweeps, can lash one enemy and have the hit jump on to five more nearby");
        for (var weapon : com.killclaude.combat.melee.kit.MeleeWeapons.all()) WEAPONS.put(weapon.id(), weapon.fact());
        WEAPONS.put("heavy_load", "wand, throws rocks out of the floor and now and then a whole piece of the ground");
        WEAPONS.put("dark_mode", "wand, splinters of night, and a slow dark moon that eats shots and bursts");
        WEAPONS.put("prompt_wand", "wand, plain straight bolts, and a lance through everyone in a line");
        WEAPONS.put("stack_overflow", "wand, each cast in a row sends one more seeking spark up to five, and lightning on everyone near");
        WEAPONS.put("callback", "wand, rings of light that fly out and come back through everyone, and three big ones at once");
        WEAPONS.put("bubble_sort", "wand, slow bubbles that burst on whatever they touch, and one huge bubble that carries light enemies off and bursts");
        WEAPONS.put("extended_thinking", "wand, hold to draw an arrow of light that hits harder the longer it is held, and three full arrows at once");
        WEAPONS.put("spin_lock", "wand, blades of wind at short range that shove enemies back, and a whirlwind that takes light enemies round with it");
        WEAPONS.put("floating_point", "wand, heavy balls that throw enemies into the air, and a circle where everyone floats up and is thrown at the floor");
        WEAPONS.put("overclock", "wand, a stream of fire at close range, and rings of fire pillars that break out round its owner");
        WEAPONS.put("cutting_edge", "wand, wide crescents of light that go through everyone, and a sword of light ten blocks long swung across the room");
        WEAPONS.put("cherry_picks", "small throwing picks, they stick in enemies and walls and all fly back at once");
        WEAPONS.put("throw_exception", "a javelin, aimed long it goes through a whole row, can leap back and throw three");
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
