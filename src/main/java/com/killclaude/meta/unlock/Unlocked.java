package com.killclaude.meta.unlock;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * What a player has done and which items that has earned them. An item once earned stays, also if it asks for something else later.
 * Ids this build doesn't know stay in here.
 */
public record Unlocked(Set<String> items, Map<String, Integer> deeds) {
    private static final int MAX = 512, MOST = 1_000_000;
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,64}");

    public static final Unlocked NONE = new Unlocked(Set.of(), Map.of());

    public static final ProfilePart<Unlocked> PART = new ProfilePart<>("unlocked", 1, RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.listOf().<Set<String>>xmap(TreeSet::new, List::copyOf).fieldOf("items").forGetter(Unlocked::items),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("deeds").forGetter(Unlocked::deeds)).apply(in, Unlocked::new)), NONE);

    public Unlocked {
        Set<String> fine = new TreeSet<>();
        for (String id : items) if (ID.matcher(id).matches() && fine.size() < MAX) fine.add(id);
        Map<String, Integer> counts = new TreeMap<>();
        deeds.forEach((id, n) -> {
            if (ID.matcher(id).matches() && n > 0 && counts.size() < MAX) counts.put(id, Math.min(n, MOST));
        });
        items = Collections.unmodifiableSet(fine);
        deeds = Collections.unmodifiableMap(counts);
    }

    /** Whether this item can turn up for them. */
    public boolean has(String item) {
        return Unlocks.goal(item) == null || items.contains(item);
    }

    /** How often they did it, or the most they reached. */
    public int count(String deed) {
        return deeds.getOrDefault(deed, 0);
    }

    /** With this done, and with every item that is earned by now. */
    public Unlocked with(String deed, int times, boolean best) {
        Map<String, Integer> counts = new TreeMap<>(deeds);
        counts.merge(deed, times, best ? Math::max : (a, b) -> (int) Math.min(MOST, (long) a + b));
        Set<String> earned = new TreeSet<>(items);
        Unlocks.all().forEach((item, goal) -> {
            if (counts.getOrDefault(goal.deed(), 0) >= goal.times()) earned.add(item);
        });
        return new Unlocked(earned, counts);
    }

    /** With these items, however it came to that. */
    public Unlocked and(Set<String> more) {
        Set<String> all = new TreeSet<>(items);
        all.addAll(more);
        return new Unlocked(all, deeds);
    }

    /** Counts it for a player, and tells them and their friends of what they earned by it. Server thread only. */
    static void count(UUID id, String deed, int times, boolean best) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
        Set<String> had = player == null ? Set.of() : Profiles.get(player, PART).items();
        Profiles.change(id, PART, old -> old.with(deed, times, best));
        // Whoever is away finds it in the collection.
        if (player == null || !Profiles.ready(player)) return;
        for (String item : Profiles.get(player, PART).items()) if (!had.contains(item)) tell(player, item);
    }

    /** Our own toast for them, and a line in everybody's chat (docs/ACHIEVEMENTS.md). Pointing at the achievement's name says what it was for. */
    static void tell(ServerPlayer player, String item) {
        Catalogue.Shown shown = Catalogue.byId(item);
        Unlocks.Goal goal = Unlocks.goal(item);
        if (shown == null || goal == null) return;
        KcNetwork.sendToPlayer(player, new UnlockedPayload(item));
        Component title = Component.literal("[").append(Unlocks.title(item)).append("]")
                .withStyle(style -> style.withColor(CLAY).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, goal.hint())));
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            other.sendSystemMessage(other == player ? Component.translatable("killclaude.achievement.chat.mine", title, shown.name())
                    : Component.translatable("killclaude.achievement.chat.friend", player.getDisplayName(), title, shown.name()));
        }
    }

    /** The star's colour, as in the HUD. */
    private static final int CLAY = 0xD97757;
}
