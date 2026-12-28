package com.killclaude.subagent;

import java.util.Locale;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** What a Subagent does. The model has gear for each in bones named {@code gear_<id>}. Add new ones at the end: the number goes over the network. */
public enum SubagentKind {
    FETCH(FetchJob::new), CARRY(pet -> Job.NONE), DISTRACT(DistractJob::new), SCOUT(ScoutJob::new), TORCH(TorchJob::new), ROCKET(RocketJob::new),
    WIZARD(WizardJob::new), MEDIC(MedicJob::new);

    private final Function<SubagentEntity, Job> job;

    SubagentKind(Function<SubagentEntity, Job> job) {
        this.job = job;
    }

    Job job(SubagentEntity pet) {
        return job.apply(pet);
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
