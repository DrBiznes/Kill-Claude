package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.items.Hotfix;
import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.Sheet;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Perk;
import com.killclaude.ranch.food.Plate;
import com.killclaude.run.Run;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** For the robot that plays runs: a feast and a treat are eaten once, last through every layer and every break, and the garden grows when it is all over. */
record MealCheck(UUID id, int grown, double hearts) {
    private static final Plate FEAST = Plate.of(Dish.FEAST, List.of(Perk.HEART, Perk.HOTFIX)), BITES = Plate.of(Dish.FISH_BITES, List.of());

    /** Before the start: puts both on their table. */
    static MealCheck serve(ServerPlayer player) {
        Profiles.change(player, Pantry.PART, pantry -> pantry.serve(FEAST).serve(BITES));
        return new MealCheck(player.getUUID(), Profiles.get(player, Pantry.PART).grown(), Combat.api().stats(player).get(Stat.MAX_HEALTH));
    }

    /** @return what is wrong in the middle of the run */
    List<String> during(MinecraftServer server, Run run) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) return List.of("somebody is gone whose meal was to be checked");
        List<String> wrong = new ArrayList<>();
        Pantry pantry = Profiles.get(player, Pantry.PART);
        Sheet sheet = Boosts.of(player);
        if (!sheet.has(Perk.HEART.id()) || !sheet.has(Perk.HOTFIX.id()) || sheet.has(Perk.TOKENS.id()) || sheet.percent(Boost.PUNCH) < RanchTuning.TREAT) wrong.add("a feast and a treat give " + sheet);
        if (pantry.meal().isPresent() || pantry.treat().isPresent()) wrong.add("still on the table in the run: " + pantry);
        if (Combat.api().stats(player).get(Stat.MAX_HEALTH) < hearts + RanchTuning.MEAL_HEALTH) wrong.add("no heart from the feast: " + Combat.api().stats(player).get(Stat.MAX_HEALTH));
        if (Hotfix.version(player) > 0 && Hotfix.capacity(player) != Hotfix.capacity(Hotfix.version(player)) + RanchTuning.MEAL_CHARGES) wrong.add("the Hotfix holds " + Hotfix.capacity(player));
        if (pantry.grown() != grown) wrong.add("the garden grew in the middle of the run");
        if (run.kept() && !pantry.run(run.id()).kept()) wrong.add("a saved run's meal isn't noted as eaten");
        return wrong;
    }

    /** @param branches how many they finished in it */
    List<String> after(MinecraftServer server, int branches) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) return List.of("somebody is gone whose garden was to be checked");
        List<String> wrong = new ArrayList<>();
        Pantry pantry = Profiles.get(player, Pantry.PART);
        KillClaude.LOGGER.info("[runtest] the garden has grown {} times for {} branches: {}", pantry.grown() - grown, branches, pantry.ripe());
        if (!Boosts.of(player).equals(Sheet.NONE)) wrong.add("the sheet outlived the run: " + Boosts.of(player));
        if (Combat.api().stats(player).get(Stat.MAX_HEALTH) != hearts) wrong.add("the feast's heart came home");
        if (pantry.meal().isPresent() || pantry.treat().isPresent()) wrong.add("the meal came back after the run: " + pantry);
        if (pantry.grown() - grown != Math.min(RanchTuning.GROWS_MOST, branches)) wrong.add(branches + " branches made the garden grow " + (pantry.grown() - grown) + " times");
        return wrong;
    }
}
