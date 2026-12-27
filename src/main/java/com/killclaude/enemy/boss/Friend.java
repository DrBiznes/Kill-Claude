package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** The bosses of layer 1 that come and help against The Tutorial once their branch is finished (docs/BOSSES.md §15). Ordinals are synced. */
public enum Friend {
    /** Shines a circle of light on the floor: lure it in. */
    STARGAZER("line_of_sight", KcIds.STARGAZER),
    /** Holds up a stop sign: make it run into that. */
    HALL_MONITOR("containment", KcIds.HALL_MONITOR),
    /** Waits at the end of its rails: hit it when The Tutorial is on them. */
    STATIONMASTER("moving_parts", KcIds.STATIONMASTER),
    /** Holds a crate: hit it at The Tutorial. */
    DOCKHAND("load_test", KcIds.DOCKHAND),
    /** Puts down its plate: it throws you up, and you come down on The Tutorial's bell. */
    HIGH_STRIKER("drop_tower", KcIds.HIGH_STRIKER),
    /** Brings a hand wheel: turn it all the way and a wave goes over the floor. */
    GARDENER("greenhouse", KcIds.GARDENER),
    /** Lobs powder kegs onto the floor: send one at The Tutorial. */
    PARTY_POPPER("firework_shed", KcIds.id("party_popper"));

    private final String wing;
    private final ResourceLocation boss;

    Friend(String wing, ResourceLocation boss) {
        this.wing = wing;
        this.boss = boss;
    }

    public static @Nullable Friend of(String wing) {
        for (Friend friend : values()) if (friend.wing.equals(wing)) return friend;
        return null;
    }

    /** Whose model it has. */
    public ResourceLocation boss() {
        return boss;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What it wants a player to do. */
    public Component asks(int turned) {
        return Component.translatable("killclaude.boss.tutorial.asks." + key(), turned, FriendEntity.TURNS);
    }
}
