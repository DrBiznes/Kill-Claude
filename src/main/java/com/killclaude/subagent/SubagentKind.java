package com.killclaude.subagent;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** What a Subagent does. The model has gear for each in bones named {@code gear_<id>}. Add new ones at the end: the number goes over the network. */
public enum SubagentKind {
    FETCH(FetchJob::new), CARRY(pet -> Job.NONE), DISTRACT(DistractJob::new), SCOUT(pet -> Job.NONE, ScoutBurst::new), TORCH(TorchJob::new), ROCKET(RocketJob::new),
    WIZARD(WizardJob::new), MEDIC(MedicJob::new);

    private final Function<SubagentEntity, Job> job;

    private final @Nullable Supplier<Ability> ability;

    /** A kind as it was before 2.0: it works by itself. */
    SubagentKind(Function<SubagentEntity, Job> job) {
        this(job, null);
    }

    /** A kind of 2.0 (docs/SUBAGENTS.md §2): it flies, and does one thing when its owner presses F. */
    SubagentKind(Function<SubagentEntity, Job> job, @Nullable Supplier<Ability> ability) {
        this.job = job;
        this.ability = ability;
    }

    Job job(SubagentEntity pet) {
        return job.apply(pet);
    }

    /** Null for a kind that still works by itself. */
    @Nullable Ability ability() {
        return ability == null ? null : ability.get();
    }

    /** Whether it is equipment already: it flies round its owner in a fight, and F is its key. */
    public boolean flies() {
        return ability != null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("killclaude.subagent." + id());
    }

    /** One in ten that are found is one of these. */
    public boolean rare() {
        return ordinal() >= SCOUT.ordinal();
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
