package com.killclaude.ranch.food;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.items.Hotfix;
import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.Sheet;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.subagent.Herd;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * What was cooked, in a run (docs/RANCH.md §3): it is used up when the run begins for its player, stands in their {@link Sheet} until the run is
 * over, and what a meal does is done here, from that sheet alone. So it ends wherever the sheet ends. Server thread only.
 */
public final class Meals {
    private Meals() {}

    private static final ResourceLocation SOURCE = KcIds.id("ranch_meal");

    private static final ResourceLocation WILD_SOURCE = KcIds.id("ranch_meal_wild");
    /** What of the signature dishes is on each player's numbers now. */
    private static final Map<UUID, Set<Perk>> WILD = new HashMap<>();

    /** Who has the extra heart now. */
    private static final Set<UUID> HEARTY = new HashSet<>();
    /** What is owed of a tenth more, in parts of one Token. */
    private static final Map<UUID, Double> OWED = new HashMap<>();

    static void init(IEventBus bus) {
        Boosts.source(Meals::add);
        bus.addListener((ServerTickEvent.Post event) -> {
            boolean saved = event.getServer().getTickCount() % 20 == 0;
            Run run = RunManager.current();
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) apply(player, false);
            if (saved && run != null && run.counts() && run.kept()) for (ServerPlayer player : run.party()) kept(player, run.id());
        });
        // Their stats go with them, and come back with their pack.
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            HEARTY.remove(event.getEntity().getUUID());
            WILD.remove(event.getEntity().getUUID());
        });
        bus.addListener((ServerStoppedEvent event) -> {
            HEARTY.clear();
            WILD.clear();
            OWED.clear();
        });
    }

    private static void kept(ServerPlayer player, UUID run) {
        if (!Profiles.ready(player)) return;
        RunNote note = Profiles.get(player, Pantry.PART).run(run);
        if (note.served() && !note.kept()) Profiles.change(player, Pantry.PART, pantry -> pantry.kept(run));
    }

    /** The {@link Boosts.Source}. Public for tests. */
    public static Sheet add(ServerPlayer player, Sheet sheet, @Nullable UUID run) {
        Pantry pantry = Profiles.get(player, Pantry.PART);
        Optional<Plate> meal = pantry.meal(), treat = pantry.treat();
        if (run != null) {
            // Whoever owns nobody is handed a Fork in a moment.
            Herd herd = Profiles.get(player, Herd.PART);
            boolean pet = !herd.with().isEmpty() || herd.all().isEmpty(), news = !pantry.run(run).served();
            Profiles.change(player, Pantry.PART, old -> old.begin(run, pet));
            RunNote note = Profiles.get(player, Pantry.PART).run(run);
            meal = note.meal();
            treat = note.treat();
            if (news) Stream.concat(meal.stream(), treat.stream()).forEach(plate -> player.sendSystemMessage(
                    Component.translatable("killclaude.ranch.meal.eaten", plate.title(), plate.gives()).withStyle(ChatFormatting.GOLD)));
        }
        if (meal.isPresent()) sheet = meal.get().onto(sheet);
        if (treat.isPresent()) sheet = treat.get().onto(sheet);
        return sheet;
    }

    /** What counts for this player where they are now. */
    private static Sheet now(ServerPlayer player) {
        return CombatZones.isCombatZone(player) ? Boosts.of(player) : Sheet.NONE;
    }

    /**
     * What this player's meal does, or no longer does, is so now.
     *
     * @param back they come back into a run with what they had, and their health is set next
     */
    public static void apply(ServerPlayer player, boolean back) {
        apply(player, now(player), back);
    }

    /** What the signature dishes add to a player's numbers. */
    private static void wild(ServerPlayer player, Sheet sheet) {
        StatSheet stats = Combat.api().stats(player);
        Set<Perk> now = Stream.of(Perk.values()).filter(perk -> !perk.feastable() && sheet.has(perk.id())).collect(Collectors.toSet());
        if (now.equals(WILD.getOrDefault(player.getUUID(), Set.of()))) return;
        stats.removeModifiers(WILD_SOURCE);
        for (Perk perk : now) {
            switch (perk) {
                case SWIFT -> stats.setModifier(WILD_SOURCE, Stat.MOVE_SPEED, StatSheet.Op.MULTIPLY, 1 + RanchTuning.MEAL_SPEED);
                case TOUGH -> stats.setModifier(WILD_SOURCE, Stat.DAMAGE_REDUCTION, StatSheet.Op.ADD, RanchTuning.MEAL_GUARD);
                case KEEN -> stats.setModifier(WILD_SOURCE, Stat.CRIT_CHANCE, StatSheet.Op.ADD, RanchTuning.MEAL_CRIT);
                case BRISK -> stats.setModifier(WILD_SOURCE, Stat.COOLDOWN_RATE, StatSheet.Op.MULTIPLY, 1 + RanchTuning.MEAL_COOLDOWN);
                case LUCKY -> stats.setModifier(WILD_SOURCE, Stat.LUCK, StatSheet.Op.ADD, RanchTuning.MEAL_LUCK);
                default -> {}
            }
        }
        WILD.put(player.getUUID(), now);
    }

    /** With that sheet: for tests. */
    public static void apply(ServerPlayer player, Sheet sheet, boolean back) {
        wild(player, sheet);
        boolean heart = sheet.has(Perk.HEART.id());
        if (heart && (back || !HEARTY.contains(player.getUUID()))) {
            Combat.api().stats(player).setModifier(SOURCE, Stat.MAX_HEALTH, StatSheet.Op.ADD, RanchTuning.MEAL_HEALTH);
            HEARTY.add(player.getUUID());
            // The new heart comes full.
            if (!back) {
                Combat.api().syncMaxHealth(player);
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + (float) RanchTuning.MEAL_HEALTH));
            }
        } else if (!heart && HEARTY.remove(player.getUUID())) {
            Combat.api().stats(player).removeModifiers(SOURCE);
            Combat.api().syncMaxHealth(player);
        }
        ((Hunger) player.getFoodData()).killclaude$drain(sheet.has(Perk.HUNGER.id()) ? 1 - (float) RanchTuning.MEAL_HUNGER : 1);
        Hotfix.extra(player, sheet.has(Perk.HOTFIX.id()) ? RanchTuning.MEAL_CHARGES : 0);
    }

    /** What {@code mixin/HungerMixin} adds to a player's food bar. */
    public interface Hunger {
        /** @param part of all that makes one hungry, 1 for all of it */
        void killclaude$drain(float part);
    }

    /** How many Tokens come on top of these, whole ones. The rest is kept for the next. */
    public static int more(ServerPlayer player, int tokens) {
        return more(player, now(player), tokens);
    }

    /** With that sheet: for tests. */
    public static int more(ServerPlayer player, Sheet sheet, int tokens) {
        return tokens <= 0 || !sheet.has(Perk.TOKENS.id()) ? 0 : tenth(player.getUUID(), tokens);
    }

    /** The same for somebody of the run who isn't there while the party is paid: what waits for them has the tenth too. */
    public static int moreAway(UUID player, UUID run, int tokens) {
        boolean fed = Profiles.get(player, Pantry.PART).run(run).meal().filter(plate -> plate.perks().contains(Perk.TOKENS)).isPresent();
        return tokens <= 0 || !fed ? 0 : tenth(player, tokens);
    }

    private static int tenth(UUID player, int tokens) {
        double owed = OWED.getOrDefault(player, 0.0) + tokens * RanchTuning.MEAL_TOKENS;
        // A tenth ten times is one.
        int whole = (int) (owed + 1e-6);
        OWED.put(player, owed - whole);
        return whole;
    }

    /** What this player ate before the run, for the live director: "Fish Stew (the Hotfix holds one more charge)", or empty. */
    public static String ate(ServerPlayer player) {
        Run run = RunManager.current();
        if (run == null || !run.counts()) return "";
        RunNote note = Profiles.get(player, Pantry.PART).run(run.id());
        return note.meal().map(plate -> plate.title().getString() + " (" + plate.gives().getString() + ")").orElse("");
    }
}
