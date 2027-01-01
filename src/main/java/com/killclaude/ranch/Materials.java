package com.killclaude.ranch;

import com.killclaude.meta.Profiles;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.save.SavePart;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * What a run pays for the ranch (docs/RANCH.md §2): the cloth and crests of its world, the moment they are earned, so a lost run keeps them,
 * and at its end the timber of the expeditions ({@link Built#expedition}). Everybody in the party gets the same, and so does whoever lost
 * the connection. What a wild node gives is {@link Finds}'. Server thread only.
 */
public final class Materials {
    private Materials() {}

    /** What this run has paid for already, so that nothing is paid or said again. Each {@link Receipt} still has the last word. */
    private static final Set<String> PAID = new HashSet<>();

    /** In {@link #PAID}: a fight was won, so the run counts for the expeditions. */
    private static final String FOUGHT = "fought";
    private static @Nullable UUID of;

    static void init() {
        RunEvents.listen((run, event) -> {
            switch (event) {
                case RunEvent.Began began -> {
                    // The next layer of the same run keeps what it knows.
                    if (!run.id().equals(of)) PAID.clear();
                    of = run.id();
                    run.keep(new Paid(PAID));
                }
                case RunEvent.WoolTaken wool -> pay(run, "wool." + run.world().id() + "." + wool.branch(), RanchTuning.WOOL);
                case RunEvent.FightOver fight when fight.won() -> {
                    if (run.counts()) PAID.add(FOUGHT);
                    if (fight.fight().equals(Run.EXAM)) pay(run, "boss." + run.world().id(), RanchTuning.BOSS);
                }
                // Left to go on later isn't over, and neither is the way to the next layer.
                case RunEvent.Over over when over.outcome() != Run.Outcome.LEFT && over.outcome() != Run.Outcome.NEXT -> {
                    if (run.counts() && PAID.contains(FOUGHT)) expeditions(run.party().stream().findFirst().map(ServerPlayer::getServer).orElse(null), run.id(), everyone(run));
                }
                default -> {}
            }
        });
    }

    private static void pay(Run run, String what, RanchTuning.Pay pay) {
        // The ending's stages are no layers.
        if (!run.counts() || run.stage() || !PAID.add(what)) return;
        pay(run.party().stream().findFirst().map(ServerPlayer::getServer).orElse(null), run.id(), everyone(run), what, run.world().id(), pay);
    }

    private static Set<UUID> everyone(Run run) {
        Set<UUID> all = new LinkedHashSet<>(run.away());
        run.party().forEach(player -> all.add(player.getUUID()));
        return all;
    }

    /** Whoever was left at home has been out for this run. Also for the playground and tests. @param server to tell those who are here, or null */
    public static void expeditions(@Nullable MinecraftServer server, UUID run, Set<UUID> players) {
        for (UUID id : players) {
            Herd herd = Profiles.get(id, Herd.PART);
            List<String> home = herd.home().stream().map(Herd.One::key).toList();
            int before = Profiles.get(id, Built.PART).timber();
            Profiles.change(id, Built.PART, built -> built.expedition(run, home));
            ServerPlayer here = server == null ? null : server.getPlayerList().getPlayer(id);
            int back = Profiles.get(id, Built.PART).timber() - before;
            if (here != null && back > 0) {
                here.sendSystemMessage(Component.translatable("killclaude.ranch.expedition.back", some(back, timber())).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    /**
     * The one place that pays, also for the playground and tests.
     *
     * @param server to tell those who are here, or null to say nothing
     * @param run    each {@code what} is paid once in one run
     * @param world  the layer whose cloth and crest it is
     */
    public static void pay(@Nullable MinecraftServer server, UUID run, Set<UUID> players, String what, String world, RanchTuning.Pay pay) {
        GearSet set = GearSet.of(world);
        // A world without an outfit pays nothing.
        if (set == null) return;
        for (UUID id : players) {
            ServerPlayer here = server == null ? null : server.getPlayerList().getPlayer(id);
            boolean news = here != null && !Profiles.get(here, Gear.PART).paid().has(run, what);
            Profiles.change(id, Gear.PART, gear -> gear.paid(run, what, set, pay.cloth(), pay.crests()));
            if (news) here.sendSystemMessage(said(set, pay));
        }
    }

    /** "For your ranch: 1 Terrace cloth". */
    private static Component said(GearSet set, RanchTuning.Pay pay) {
        MutableComponent things = Component.empty();
        if (pay.cloth() > 0) things.append(some(pay.cloth(), set.scrap()));
        if (pay.crests() > 0) things.append(pay.cloth() > 0 ? ", " : "").append(some(pay.crests(), set.crest()));
        return Component.translatable("killclaude.ranch.paid", things).withStyle(ChatFormatting.GOLD);
    }

    /** "3 timber". */
    public static Component some(int n, Component of) {
        return Component.translatable("killclaude.ranch.some", n, of);
    }

    public static Component timber() {
        return Component.translatable("killclaude.ranch.timber");
    }

    /** A run's share of it. Public for tests. */
    public record Paid(Set<String> what) implements SavePart {
        @Override
        public String id() {
            return "ranch_paid";
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            what.forEach(one -> list.add(StringTag.valueOf(one)));
            CompoundTag tag = new CompoundTag();
            tag.put("Paid", list);
            return tag;
        }

        @Override
        public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
            tag.getList("Paid", Tag.TAG_STRING).forEach(one -> what.add(one.getAsString()));
        }
    }
}
