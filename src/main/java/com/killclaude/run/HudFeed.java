package com.killclaude.run;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemServer;
import com.killclaude.items.Passive;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.Tokens;
import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.RunStatusPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Feeds our HUD (HUD_AND_UI §2): difficulty, what the boss bars mean, the party's health and builds, and the
 * player's own stats. Outside a run the party is whoever shares the zone, so the playground shows it too.
 * Server thread only.
 */
public final class HudFeed {
    private HudFeed() {}

    private static final int INTERVAL = 5, BUILDS_INTERVAL = 20;
    private static final int MAX_GEAR = 5;
    private static final ResourceLocation RELOAD = ResourceLocation.fromNamespaceAndPath("irons_artifice", "reload_speed_multiplier");

    private record Reported(HudPayload.Fight fight, int tick) {}

    private static final Map<UUID, Reported> FIGHTS = new HashMap<>();
    private static final Map<UUID, HudPayload> SENT = new HashMap<>();

    /** Stand-ins for looking at the HUD alone (the playground's HUD console). */
    public static final List<HudPayload.Member> EXTRA_PARTY = new ArrayList<>();
    public static final List<BuildsPayload.Build> EXTRA_BUILDS = new ArrayList<>();
    /** Shown where there is no run; 0 shows none. */
    public static double extraDifficulty;
    public static boolean extraClock;
    public static @Nullable RunStatusPayload extraStatus;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> SENT.remove(event.getEntity().getUUID()));
        // The client forgets everything when it changes level.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> SENT.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> SENT.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            FIGHTS.clear();
            SENT.clear();
            clearExtras();
        });
    }

    public static void clearExtras() {
        EXTRA_PARTY.clear();
        EXTRA_BUILDS.clear();
        extraDifficulty = 0;
        extraClock = false;
        extraStatus = null;
    }

    /** Says what a boss bar is about. Call it every tick of the fight; it is forgotten soon after the last call. */
    public static void fight(MinecraftServer server, HudPayload.Fight fight) {
        FIGHTS.put(fight.bar(), new Reported(fight, server.getTickCount()));
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % INTERVAL != 0) return;
        FIGHTS.values().removeIf(reported -> now - reported.tick() > 2 * INTERVAL);
        List<HudPayload.Fight> fights = FIGHTS.values().stream().map(Reported::fight).toList();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean zone = CombatZones.isCombatZone(player);
            Run run = RunManager.current();
            if (run != null && !run.has(player) && !com.killclaude.watch.Watchers.isWatching(player)) run = null;
            List<ServerPlayer> party = !zone ? List.of() : run != null ? run.party() : player.serverLevel().players();
            HudPayload payload = payload(player, zone, run, party, fights);
            if (!payload.equals(SENT.put(player.getUUID(), payload))) KcNetwork.sendToPlayer(player, payload);
            if (zone && now % BUILDS_INTERVAL == 0) KcNetwork.sendToPlayer(player, builds(party));
            RunStatusPayload status = run != null ? run.status(player) : extraStatus;
            if (zone && status != null && now % BUILDS_INTERVAL == 0) KcNetwork.sendToPlayer(player, status);
        }
    }

    private static HudPayload payload(ServerPlayer player, boolean zone, Run run, List<ServerPlayer> party, List<HudPayload.Fight> fights) {
        List<HudPayload.Member> members = new ArrayList<>();
        for (ServerPlayer p : party) {
            boolean downed = p.isSpectator() || p.isDeadOrDying();
            members.add(new HudPayload.Member(p.getUUID(), p.getScoreboardName(), downed ? 0 : p.getHealth(), p.getMaxHealth(), downed));
        }
        if (zone && run == null) members.addAll(EXTRA_PARTY);
        // It is his face that shows it.
        double difficulty = run != null ? run.claudeGone() ? 0 : run.difficulty() : zone ? extraDifficulty : 0;
        boolean clock = run != null ? run.clockRunning() : extraClock;
        return new HudPayload((float) difficulty, clock, zone ? fights : List.of(), members, stats(player));
    }

    private static HudPayload.Stats stats(ServerPlayer player) {
        StatSheet sheet = Combat.api().stats(player);
        // Iron's Arms starts this one from the gun, so on the player only the modifiers say anything.
        float reload = 1 + BuiltInRegistries.ATTRIBUTE.getHolder(RELOAD).map(player::getAttribute)
                .map(a -> (float) a.getModifiers().stream().mapToDouble(AttributeModifier::amount).sum()).orElse(0f);
        return new HudPayload.Stats((float) sheet.get(Stat.DAMAGE), (float) sheet.get(Stat.ATTACK_SPEED), (float) Luck.chance(sheet.get(Stat.CRIT_CHANCE), sheet.get(Stat.LUCK)), reload,
                (float) sheet.get(Stat.DAMAGE_REDUCTION), (float) sheet.get(Stat.MOVE_SPEED));
    }

    private static BuildsPayload builds(List<ServerPlayer> party) {
        List<BuildsPayload.Build> out = new ArrayList<>();
        for (ServerPlayer p : party) {
            List<ItemStack> gear = new ArrayList<>(), passives = new ArrayList<>();
            for (ItemStack stack : p.getInventory().items) {
                if (gear.size() < MAX_GEAR && !stack.isEmpty() && stack.getMaxStackSize() == 1 && !(stack.getItem() instanceof PassiveItem)) gear.add(stack.copy());
            }
            for (Passive passive : Passive.values()) {
                int count = ItemServer.count(p, passive);
                if (count > 0) passives.add(new ItemStack(ItemModule.item(passive), Math.min(99, count)));
            }
            out.add(new BuildsPayload.Build(p.getUUID(), Tokens.balance(p), gear, passives));
        }
        if (RunManager.current() == null) out.addAll(EXTRA_BUILDS);
        return new BuildsPayload(out);
    }
}
