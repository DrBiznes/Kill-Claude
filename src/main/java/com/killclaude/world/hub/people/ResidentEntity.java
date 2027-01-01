package com.killclaude.world.hub.people;

import com.killclaude.layout.Layers;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.world.hub.TalkingClaude;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Somebody in the hub who greets whoever comes near and talks in a bubble over their head. */
public class ResidentEntity extends TalkingClaude {
    /** Somebody this near has come to them, and has left only when they are this far. */
    private static final double IN = 4.5, OUT = 9;

    private @Nullable Resident who;
    private boolean after;
    /** Each player who is near, and since when. */
    private final Map<UUID, Integer> near = new HashMap<>();
    /** What is still unsaid, for each event. Everything is said once before anything is said twice. */
    private final Map<String, Deque<String>> unsaid = new HashMap<>();
    private final Map<String, String> last = new HashMap<>();
    /** Gossip is everybody's: what one of them has told, the next doesn't tell again. By version of the hub. */
    private static final Map<String, Deque<String>> TOLD = new HashMap<>();
    /** How much of what they have to say about the freed Keepers each player has heard. */
    private final Map<UUID, Integer> toldFreed = new HashMap<>();

    public ResidentEntity(EntityType<? extends ResidentEntity> type, Level level) {
        super(type, level);
    }

    /** Puts them at a place, as whoever they are in this version of the hub. */
    public void settle(Resident who, boolean after, Vec3 at) {
        this.who = who;
        this.after = after;
        cast(who.id(), who.skin(after), at, who.yaw(), who.roam(), !after && !who.early());
        sit(who.sits());
        setItemInHand(InteractionHand.MAIN_HAND, who.holds().get());
        setCustomName(Component.translatable(who.nameKey(after)));
        setCustomNameVisible(true);
    }

    public boolean after() {
        return after;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 5 != 0) return;
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            UUID id = player.getUUID();
            double far = player.distanceTo(this);
            if (near.containsKey(id)) {
                if (far < OUT && player.isAlive()) continue;
                near.remove(id);
                if (who != null) Quiet.left(player, who.id());
            } else if (far < IN && player.isAlive() && !player.isSpectator()) {
                near.put(id, tickCount);
                // Nobody asked, so it waits for quiet (Quiet), and then it is gone: no greeting is kept for later.
                boolean stranger = meets(player);
                if (who != null && (stranger || Quiet.back(player, who.id())) && Quiet.mayTell(this, player, stranger)) {
                    Quiet.left(player, who.id());
                    if (!introduce(player)) {
                        say("greet");
                        Quiet.told(player);
                    }
                    face(player.getEyePosition(), 60);
                }
            }
        }
    }

    // ---- Talking --------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && who != null) {
            java.util.function.Predicate<ServerPlayer> desk = People.DESKS.get(who.id());
            // No new line while the last one is still being written. A desk that opens without a word doesn't wait for that:
            // they greet whoever comes up, and the click that follows would do nothing.
            boolean writing = tickCount <= quietAt - 50;
            if (writing && (desk == null || People.TALK_FIRST.contains(who.id()))) return InteractionResult.sidedSuccess(level().isClientSide);
            Campfire.interrupt(this);
            Quiet.hushRound(this);
            face(player.getEyePosition(), 80);
            if (desk != null && People.TALK_FIRST.contains(who.id()) && talksFirst(server)) return InteractionResult.sidedSuccess(level().isClientSide);
            if (desk != null && desk.test(server)) {
                hush();
            } else if (!writing && (!who.id().equals(Resident.POSTMASTER) || !Postmaster.talk(server, this))) {
                if (!introduce(server)) chat(server);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /**
     * The first thing this player ever hears from them: who they are and what they want. After the win only whoever wasn't home
     * before still does, because the others have what they wanted.
     *
     * @return false when they know each other
     */
    private boolean introduce(ServerPlayer player) {
        if (!meets(player)) return false;
        List<String> lines = Lines.first(who.id());
        String id = who.id();
        Profiles.change(player, Known.PART, known -> known.with(id));
        speak(Component.translatable(lines.get(getRandom().nextInt(lines.size()))));
        return true;
    }

    public void metAtQuay(ServerPlayer player) {
        if (who == null) return;
        Quiet.left(player, who.id());
        if (meets(player)) Profiles.change(player, Known.PART, known -> known.with(who.id()));
    }

    /** Whether they have never met and have something to say about it. */
    private boolean meets(ServerPlayer player) {
        return who != null && !(after && who.before()) && Profiles.ready(player) && !Profiles.get(player, Known.PART).people().contains(who.id()) && !Lines.first(who.id()).isEmpty();
    }

    /** Whether they said something instead of opening their desk: they haven't met, there is news, or the player sneaked to chat. */
    private boolean talksFirst(ServerPlayer player) {
        if (introduce(player) || tellNews(player)) return true;
        if (!player.isSecondaryUseActive()) return false;
        chat(player);
        return true;
    }

    /** A freed Keeper is news: it comes before everything else, once. */
    private boolean tellNews(ServerPlayer player) {
        if (after || !Profiles.ready(player) || Layers.ALL.stream().noneMatch(layer -> Profiles.get(player, Worlds.PART).hasBeaten(layer.id()))) return false;
        List<String> news = Lines.freed(who.id(), "chat");
        int told = toldFreed.getOrDefault(player.getUUID(), 0);
        if (told >= news.size()) return false;
        toldFreed.put(player.getUUID(), told + 1);
        speak(Component.translatable(news.get(told)));
        return true;
    }

    private void chat(ServerPlayer player) {
        if (tellNews(player)) return;
        if (!who.gossips() || getRandom().nextInt(5) < 3) {
            say("chat");
            return;
        }
        String about = List.of("about_sonnet35", "about_others", "news").get(getRandom().nextInt(3));
        say(People.GOSSIP, about);
    }

    /** One of their own lines for this event. */
    public void say(String event, Object... with) {
        say(who.id(), event, with);
    }

    private void say(String from, String event, Object... with) {
        Deque<String> bag = (from.equals(People.GOSSIP) ? TOLD : unsaid).computeIfAbsent(after + from + "." + event, k -> new ArrayDeque<>());
        if (bag.isEmpty()) {
            List<String> lines = new ArrayList<>(Lines.of(from, after, event));
            if (lines.isEmpty()) return;
            List<String> own = Lines.of(from, after, event).stream().filter(k -> !k.contains(".any.")).toList();
            shuffle(lines);
            // What only this version of the hub has comes first, and nothing twice in a row.
            lines.sort(java.util.Comparator.comparing(k -> !own.contains(k)));
            if (lines.size() > 1 && lines.getFirst().equals(last.get(from + "." + event))) Collections.swap(lines, 0, 1);
            bag.addAll(lines);
        }
        String line = bag.poll();
        last.put(from + "." + event, line);
        speak(Component.translatable(line, with));
    }

    private void shuffle(List<String> lines) {
        for (int i = lines.size() - 1; i > 0; i--) Collections.swap(lines, i, getRandom().nextInt(i + 1));
    }

    static void forget() {
        TOLD.clear();
    }

    /** Not the flag every entity has: the game clears that one whenever somebody's potion effects change. */
    @Override
    public boolean isInvisible() {
        return skin().equals(Resident.UNSEEN) || super.isInvisible();
    }
}
