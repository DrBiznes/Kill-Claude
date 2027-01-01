package com.killclaude.world.hub.opening;

import com.killclaude.rooms.content.hub.HubGate;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;
import net.minecraft.world.phys.Vec3;

/**
 * Where Claude speaks on the first walk: the quay, the practice chest up the road, and later the gate. The quay names each speaker. Other stops use
 * {@code killclaude.opening.<id>.<n>} in src/main/lang/en_us/opening.json, n from 1.
 *
 * @param at where he stands, beside the road and never on it. From the middle of the island, like the hub's plots
 */
public record Stop(String id, Vec3 at) {
    public static final String BASE = "killclaude.opening.";

    public static final Stop QUAY = new Stop("quay", new Vec3(1.5, 115, 81.5));
    public static final Vec3 MAILMAN = new Vec3(-2.5, 115, 80.5);
    public static final Stop CHEST = new Stop("chest", new Vec3(0.5, 121, -2.5));
    public static final Stop GATE = new Stop("gate", HubGate.HOST);
    public static final List<Stop> ALL = List.of(QUAY, CHEST, GATE);

    public List<String> lines() {
        if (this != QUAY) return lines(id);
        return List.of("1.mailman", "2.claude", "3.mailman", "4.claude", "5.greeter", "6.claude",
                "7.claude", "8.claude.you", "9.claude.you").stream().map(key -> BASE + "quay." + key).toList();
    }

    static List<String> lines(String id) {
        List<String> out = new ArrayList<>();
        while (Language.getInstance().has(BASE + id + "." + (out.size() + 1))) out.add(BASE + id + "." + (out.size() + 1));
        return out;
    }
}
