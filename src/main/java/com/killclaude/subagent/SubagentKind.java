package com.killclaude.subagent;

import java.util.Locale;
import java.util.function.Function;
import net.minecraft.network.chat.Component;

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

    static SubagentKind byNumber(int number) {
        return values()[Math.floorMod(number, values().length)];
    }
}
