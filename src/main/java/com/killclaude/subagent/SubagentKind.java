package com.killclaude.subagent;

import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What a Subagent does when its owner presses F (docs/SUBAGENTS.md §2). The model has gear for each in bones named {@code gear_<id>}. Add new
 * ones at the end: the number goes over the network.
 */
public enum SubagentKind {
    FORK(ForkSwarm::new), ROCKET(RocketBarrage::new), STORM(StormBolt::new), DRAGON(DragonRide::new), BLACK_HOLE(BlackHole::new),
    DELIVERY(DeliveryDrop::new), SAWBLADE(SawbladeThrow::new), PARRY(ParryGuard::new), SPROUT(SproutBloom::new), SEARCH(SearchPing::new);

    private final Supplier<Ability> ability;

    SubagentKind(Supplier<Ability> ability) {
        this.ability = ability;
    }

    /** A new one for each body, so it may remember things. */
    Ability ability() {
        return ability.get();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("killclaude.subagent." + id());
    }

    /** The line about what it does, with the cap of the key that calls it: Minecraft's own for swapping hands (SUBAGENTS §3). */
    public Component does() {
        return Component.translatable("killclaude.subagent." + id() + ".does", Component.keybind("key.swapOffhand"));
    }

    /** How long F waits after a use, in seconds. */
    public int waitSeconds() {
        return ability().waitTicks() / 20;
    }

    /** Null for a kind of another build. */
    public static @Nullable SubagentKind byId(String id) {
        for (SubagentKind kind : values()) if (kind.id().equals(id)) return kind;
        return null;
    }

    static SubagentKind byNumber(int number) {
        return values()[Math.floorMod(number, values().length)];
    }
}
