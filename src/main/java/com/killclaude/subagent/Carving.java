package com.killclaude.subagent;

import com.killclaude.meta.Profiles;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.save.SavePart;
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

/**
 * What a run leaves for the tailor: a scrap of its world for each branch whose wool is taken, and a crest for its last boss. It is in the
 * profile the moment it happens, so a lost run keeps it, and a wool taken twice pays once. Server thread only.
 */
final class Carving {
    private Carving() {}

    /** What this run has paid for already. */
    private static final Set<String> PAID = new HashSet<>();

    static void init() {
        RunEvents.listen((run, event) -> {
            switch (event) {
                case RunEvent.Began began -> {
                    PAID.clear();
                    run.keep(new Paid());
                }
                case RunEvent.WoolTaken wool -> pay(run, "wool." + run.world().id() + "." + wool.branch(), 1, 0);
                case RunEvent.FightOver fight when fight.won() && fight.fight().equals(Run.EXAM) -> pay(run, "boss." + run.world().id(), 0, 1);
                case RunEvent.Over over -> PAID.clear();
                default -> {}
            }
        });
    }

    private static void pay(Run run, String what, int scraps, int crests) {
        GearSet set = GearSet.of(run.world().id());
        if (set == null || !run.counts() || !PAID.add(what)) return;
        Set<UUID> all = new LinkedHashSet<>(run.away());
        run.party().forEach(player -> all.add(player.getUUID()));
        all.forEach(player -> give(player, set, scraps, crests));
        run.say(Component.translatable("killclaude.gear.carved", crests > 0 ? set.crest() : set.scrap()).withStyle(ChatFormatting.GOLD));
    }

    static void give(UUID player, GearSet set, int scraps, int crests) {
        Profiles.change(player, Gear.PART, gear -> gear.carved(set, scraps, crests));
    }

    private static final class Paid implements SavePart {
        @Override
        public String id() {
            return "subagent_carving";
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            PAID.forEach(what -> list.add(StringTag.valueOf(what)));
            CompoundTag tag = new CompoundTag();
            tag.put("Paid", list);
            return tag;
        }

        @Override
        public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
            tag.getList("Paid", Tag.TAG_STRING).forEach(what -> PAID.add(what.getAsString()));
        }
    }
}
