package com.killclaude.layout;

import com.killclaude.director.BossBattle;
import com.killclaude.rooms.level.LiveSite;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** One that can wait at the end of a layer (docs/BOSSES.md §1a). It fights on the {@code examFloor} of any map and brings along what else it needs. */
public record FinalBoss(ResourceLocation entity, Battle battle) {
    @FunctionalInterface
    public interface Battle {
        /**
         * @param branches  what the party finished, in that order
         * @param party     how many are standing
         * @param mountains mountain shrines used
         * @param health    what the difficulty makes of its health, 1 at the start of a run
         */
        BossBattle begin(LiveSite live, List<String> branches, int party, int mountains, double health, long seed);
    }

    public String id() {
        return entity.getPath();
    }

    public Component title() {
        return Component.translatable("entity." + entity.getNamespace() + "." + entity.getPath());
    }
}
