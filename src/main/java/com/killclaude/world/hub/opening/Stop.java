package com.killclaude.world.hub.opening;

import com.killclaude.rooms.content.hub.HubGate;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;
import net.minecraft.world.phys.Vec3;

/**
 * Where Claude stops on the first walk, from the landing north to the gate. His lines there are
 * {@code killclaude.opening.<id>.<n>} in src/main/lang/en_us/opening.json, n from 1.
 *
 * @param at where he stands, beside the road and never on it. From the middle of the island, like the hub's plots
 */
public record Stop(String id, Vec3 at) {
    public static final String BASE = "killclaude.opening.";

    /** The last one is the gate, where he always says his line. The others are left out for whoever runs past. */
    public static final List<Stop> ALL = List.of(
            new Stop("landing", new Vec3(2.5, 115, 78.5)),
            new Stop("sign", new Vec3(3.5, 115, 70.5)),
            new Stop("yard", new Vec3(2.5, 121, 20.5)),
            new Stop("tables", new Vec3(2.5, 135, -52.5)),
            new Stop("gate", HubGate.HOST));

    public List<String> lines() {
        return lines(id);
    }

    static List<String> lines(String id) {
        List<String> out = new ArrayList<>();
        while (Language.getInstance().has(BASE + id + "." + (out.size() + 1))) out.add(BASE + id + "." + (out.size() + 1));
        return out;
    }

    /** Where he hands over what the {@link Lesson} is about, as his last line there. */
    boolean gift() {
        return id.equals("yard");
    }

    public boolean last() {
        return this == ALL.getLast();
    }
}
