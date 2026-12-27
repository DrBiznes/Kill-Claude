package com.killclaude.run;

import com.killclaude.KillClaude;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Who hears what happens in a run. Listen once, when the mod loads: it counts for every run. Listeners are called on the
 * server thread, at the moment it happens. Practice is told too; {@link Run#counts} tells it apart.
 */
public final class RunEvents {
    private RunEvents() {}

    private static final List<BiConsumer<Run, RunEvent>> LISTENERS = new CopyOnWriteArrayList<>();

    public static void listen(BiConsumer<Run, RunEvent> listener) {
        LISTENERS.add(listener);
    }

    /** One that throws is logged, and the others and the run go on. */
    static void tell(Run run, RunEvent event) {
        for (BiConsumer<Run, RunEvent> listener : LISTENERS) {
            try {
                listener.accept(run, event);
            } catch (RuntimeException e) {
                KillClaude.LOGGER.error("[run] a listener failed on {}", event, e);
            }
        }
    }
}
