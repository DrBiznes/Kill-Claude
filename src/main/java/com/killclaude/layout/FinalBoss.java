package com.killclaude.layout;

import com.killclaude.enemy.boss.FinalBossEntity;
import com.killclaude.rooms.finale.FinaleFloor;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * One that can wait at the end of a layer (docs/BOSSES.md §1a). It fights on the {@link FinaleFloor} of any map and brings along
 * what else it needs. {@link com.killclaude.rooms.finale.FinalBosses} starts the fight.
 *
 * @param entity also its name in the texts: {@code killclaude.boss.<path>.enter}, {@code .round1} and {@code .round2}
 * @param piers  it needs the four piers
 */
public record FinalBoss(ResourceLocation entity, boolean piers, Entrance entrance) {
    /** Tells the entity about the room and the run, before it is added to the world and again if its chunk was reloaded. */
    @FunctionalInterface
    public interface Entrance {
        /** @param branches what the party finished, in that order */
        void enter(FinalBossEntity boss, FinaleFloor floor, List<String> branches);
    }

    public String id() {
        return entity.getPath();
    }

    public Component title() {
        return Component.translatable("entity." + entity.getNamespace() + "." + entity.getPath());
    }
}
