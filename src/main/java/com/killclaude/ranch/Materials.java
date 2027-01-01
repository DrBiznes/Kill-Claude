package com.killclaude.ranch;

import com.killclaude.meta.Profiles;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.save.SavePart;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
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
 * What a run pays for the ranch (docs/RANCH.md §2): timber, and the cloth and crests of its world. All of it is in the profile the moment it
 * happens, so a lost run keeps it. Everybody in the party gets the same, and so does whoever lost the connection. Server thread only.
 */
public final class Materials {
    private Materials() {}

    /** What this run has paid for already, so that nothing is paid or said again. Each {@link Receipt} still has the last word. */
    private static final Set<String> PAID = new HashSet<>();

    static void init() {
        RunEvents.listen((run, event) -> {
            switch (event) {
                case RunEvent.Began began -> {
                    PAID.clear();
                    run.keep(new Paid(PAID));
                }
                case RunEvent.WoolTaken wool -> pay(run, "wool." + run.world().id() + "." + wool.branch(), RanchTuning.WOOL);
                case RunEvent.FightOver fight when fight.won() && fight.fight().equals(Run.EXAM) -> pay(run, "boss." + run.world().id(), RanchTuning.BOSS);
                default -> {}
            }
        });
    }

    private static void pay(Run run, String what, RanchTuning.Pay pay) {
        // The ending's stages are no layers.
        if (!run.counts() || run.stage() || !PAID.add(what)) return;
        Set<UUID> all = new LinkedHashSet<>(run.away());
        run.party().forEach(player -> all.add(player.getUUID()));
        pay(run.party().stream().findFirst().map(ServerPlayer::getServer).orElse(null), run.id(), all, what, run.world().id(), pay);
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
        for (UUID id : players) {
            ServerPlayer here = server == null ? null : server.getPlayerList().getPlayer(id);
            boolean news = here != null && !Profiles.get(here, Built.PART).paid().has(run, what);
            Profiles.change(id, Built.PART, built -> built.paid(run, what, pay.timber()));
            if (set != null) Profiles.change(id, Gear.PART, gear -> gear.paid(run, what, set, pay.cloth(), pay.crests()));
            if (news) here.sendSystemMessage(said(set, pay));
        }
    }

    /** "For your ranch: 1 timber, 1 Terrace cloth". */
    private static Component said(@Nullable GearSet set, RanchTuning.Pay pay) {
        MutableComponent things = Component.empty().append(some(pay.timber(), timber()));
        if (set != null && pay.cloth() > 0) things.append(", ").append(some(pay.cloth(), set.scrap()));
        if (set != null && pay.crests() > 0) things.append(", ").append(some(pay.crests(), set.crest()));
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
