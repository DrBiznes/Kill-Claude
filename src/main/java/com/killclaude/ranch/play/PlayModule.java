package com.killclaude.ranch.play;

import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.playground.StationButton;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.Sheet;
import com.killclaude.rooms.content.hub.RanchPool;
import com.killclaude.rooms.content.hub.RanchRailway;
import com.killclaude.rooms.content.hub.RanchStage;
import com.killclaude.rooms.content.hub.RanchTrampoline;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchStation;
import com.killclaude.world.hub.OddPlaces;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Wires the play things. */
public final class PlayModule {
    private PlayModule() {}

    /** The four, in the order of the book. */
    public static final List<Building> THINGS = List.of(Building.TRAMPOLINE, Building.SPARRING_STAGE, Building.SWIMMING_POOL, Building.RAILWAY);

    public static void init(IEventBus modBus) {
        Boosts.source((player, sheet, run) -> from(Profiles.get(player, Built.PART), sheet));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> Pads.register(event.registrar(KcNetwork.VERSION)));
        RanchLook.paint(Building.TRAMPOLINE, RanchTrampoline::paint);
        RanchLook.paint(Building.SPARRING_STAGE, RanchStage::paint);
        RanchLook.paint(Building.SWIMMING_POOL, RanchPool::paint);
        RanchLook.paint(Building.RAILWAY, RanchRailway::paint);
        THINGS.forEach(Building::openUp);
        RanchBook.teach(RanchBook.Step.BUILD);
        Trampoline.init(modBus);
        Stage.init(modBus);
        Pool.init(modBus);
        Rail.init(modBus);
        // Off a tower and beside the mat: it is a playground.
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getSource().is(DamageTypeTags.IS_FALL) && Ranch.at(player)) event.setCanceled(true);
        });
        RanchStation.more(PlayModule::buttons);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> TRIED.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> TRIED.clear());
    }

    /** Each play thing adds its level's percent to its own boost. Public for tests. */
    public static Sheet from(Built built, Sheet sheet) {
        for (Building thing : Building.values()) if (thing.boost() != null) sheet = sheet.plus(thing.boost(), thing.boost().at(built.level(thing)));
        return sheet;
    }

    /** What level 1 of it looks like, in boxes in level coordinates. */
    public static List<AABB> outline(Building thing) {
        return switch (thing) {
            case TRAMPOLINE -> RanchTrampoline.OUTLINE;
            case SPARRING_STAGE -> RanchStage.OUTLINE;
            case SWIMMING_POOL -> RanchPool.OUTLINE;
            case RAILWAY -> RanchRailway.OUTLINE;
            default -> List.of();
        };
    }

    // ---- The playground ----------------------------------------------------------------------------------------

    /** Which sheet each player's button is on, as {@link Boosts#test} is each player's own: none of its own, one play thing at its best, the most there can be. */
    private static final Map<UUID, Integer> TRIED = new HashMap<>();
    private static final List<String> TRIES = List.of("what you built", "none at all", "only the trampoline", "only the stage", "only the pool", "only the railway", "the most there can be");

    private static List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        String[] names = {"Trampolines", "Sparring stage", "Swimming pool", "Railway"};
        for (int i = 0; i < THINGS.size(); i++) {
            Building thing = THINGS.get(i);
            for (int level = 0; level <= Building.TOP; level++) {
                int to = level;
                out.add(StationButton.action(thing.id() + "_" + level, names[i] + ": " + (level == 0 ? "not built" : "level " + level), level == 0 ? "outline and price" : "go and play on it", player -> build(player, built -> built.at(thing, to))));
            }
        }
        out.add(StationButton.action("all_built", "All play things, level 3", "a full meadow", player -> build(player, built -> all(built, Building.TOP))));
        out.add(StationButton.action("none_built", "No play things", "the empty meadow", player -> build(player, built -> all(built, 0))));
        out.add(StationButton.action("boosts", "Boosts at the dummy", "yours, press for next", player -> {
            int tried = TRIED.merge(player.getUUID(), 1, (was, one) -> (was + one) % TRIES.size());
            Boosts.test(player, sheet(tried));
            Sheet now = Boosts.atRanch(player);
            StringBuilder says = new StringBuilder("Your pet has now (" + TRIES.get(tried) + "): ");
            for (Boost boost : Boost.values()) says.append(boost.id()).append(' ').append(now.percent(boost)).append("%  ");
            player.sendSystemMessage(Component.literal(says.append("Press F by the dummy at the ranch.").toString()));
        }));
        return out;
    }

    private static @org.jetbrains.annotations.Nullable Sheet sheet(int which) {
        if (which == 0) return null;
        Sheet sheet = Sheet.NONE;
        if (which >= 2 && which <= 5) return from(Built.NONE.at(THINGS.get(which - 2), Building.TOP), sheet);
        if (which == 6) for (Boost boost : Boost.values()) sheet = sheet.plus(boost, boost.most());
        return sheet;
    }

    private static Built all(Built built, int level) {
        for (Building thing : THINGS) built = built.at(thing, level);
        return built;
    }

    private static void build(ServerPlayer player, UnaryOperator<Built> to) {
        Profiles.change(player, Built.PART, to);
        if (!Ranch.at(player)) OddPlaces.visit(player, "ranch", true);
    }
}
