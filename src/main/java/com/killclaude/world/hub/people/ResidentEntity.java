package com.killclaude.world.hub.people;

import com.killclaude.layout.Layers;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.world.hub.ClaudeEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Somebody in the hub who greets whoever comes near and talks in a bubble over their head. */
public class ResidentEntity extends ClaudeEntity {
    private static final EntityDataAccessor<Component> SAYS = SynchedEntityData.defineId(ResidentEntity.class, EntityDataSerializers.COMPONENT);
    private static final EntityDataAccessor<Boolean> SITS = SynchedEntityData.defineId(ResidentEntity.class, EntityDataSerializers.BOOLEAN);

    /** Somebody this near has come to them, and has left only when they are this far. */
    private static final double IN = 4.5, OUT = 9;
    /** Whoever comes back sooner than this is not greeted again. */
    private static final int AWAY = 20 * 60;

    private @Nullable Resident who;
    private boolean after;
    /** For each player near: true. For the others when they left. */
    private final Map<UUID, Integer> near = new HashMap<>(), left = new HashMap<>();
    /** What is still unsaid, for each event. Everything is said once before anything is said twice. */
    private final Map<String, Deque<String>> unsaid = new HashMap<>();
    private final Map<String, String> last = new HashMap<>();
    /** Gossip is everybody's: what one of them has told, the next doesn't tell again. By version of the hub. */
    private static final Map<String, Deque<String>> TOLD = new HashMap<>();
    /** How much of what they have to say about the freed Keepers each player has heard. */
    private final Map<UUID, Integer> toldFreed = new HashMap<>();
    private int quietAt;
    private @Nullable Vec3 lookAt;
    private int lookUntil;
    /** Client side: when the line began. */
    private int saysSince;

    public ResidentEntity(EntityType<? extends ResidentEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SAYS, Component.empty());
        builder.define(SITS, false);
    }

    void settle(Resident who, boolean after, Vec3 at) {
        this.who = who;
        this.after = after;
        cast(who.id(), who.skin(after), at, who.yaw(), who.roam(), !after && !who.early());
        entityData.set(SITS, who.sits());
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
        if (lookAt != null) {
            if (tickCount < lookUntil) getLookControl().setLookAt(lookAt.x, lookAt.y, lookAt.z, 20, 40);
            else lookAt = null;
        }
        if (tickCount % 5 != 0) return;
        if (tickCount >= quietAt && talking()) entityData.set(SAYS, Component.empty());
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            UUID id = player.getUUID();
            double far = player.distanceTo(this);
            if (near.containsKey(id)) {
                if (far < OUT && player.isAlive()) continue;
                near.remove(id);
                left.put(id, tickCount);
            } else if (far < IN && player.isAlive() && !player.isSpectator()) {
                near.put(id, tickCount);
                // Several of them round a fire don't all say hello.
                if (tickCount - left.getOrDefault(id, -AWAY) >= AWAY && !talking() && !People.somebodyTalks(this, 8)) {
                    if (!introduce(player)) say("greet");
                    face(player.getEyePosition(), 60);
                }
            }
        }
    }

    // ---- Talking --------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // Not while the last line is still being written.
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && who != null && tickCount > quietAt - 50) {
            Campfire.interrupt(this);
            face(player.getEyePosition(), 80);
            if (!who.id().equals(Resident.POSTMASTER) || !Postmaster.talk(server, this)) {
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
        if (after && who.before() || !Profiles.ready(player) || Profiles.get(player, Known.PART).people().contains(who.id())) return false;
        List<String> lines = Lines.first(who.id());
        if (lines.isEmpty()) return false;
        String id = who.id();
        Profiles.change(player, Known.PART, known -> known.with(id));
        speak(Component.translatable(lines.get(getRandom().nextInt(lines.size()))));
        return true;
    }

    private void chat(ServerPlayer player) {
        // A freed Keeper is news: it comes before everything else, once.
        if (!after && Layers.ALL.stream().anyMatch(layer -> Profiles.get(player, Worlds.PART).hasBeaten(layer.id()))) {
            List<String> news = Lines.freed(who.id(), "chat");
            int told = toldFreed.getOrDefault(player.getUUID(), 0);
            if (told < news.size()) {
                toldFreed.put(player.getUUID(), told + 1);
                speak(Component.translatable(news.get(told)));
                return;
            }
        }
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

    void speak(Component line) {
        entityData.set(SAYS, line, true);
        quietAt = tickCount + 60 + line.getString().length();
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, skin().endsWith("_off") ? 0.6f : 1.2f);
    }

    static void forget() {
        TOLD.clear();
    }

    void hush() {
        quietAt = tickCount;
        entityData.set(SAYS, Component.empty());
    }

    void face(Vec3 at, int ticks) {
        lookAt = at;
        lookUntil = tickCount + ticks;
    }

    public boolean talking() {
        return !entityData.get(SAYS).getString().isEmpty();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SAYS.equals(key)) saysSince = tickCount;
    }

    /** Empty while they are quiet. */
    public Component says() {
        return entityData.get(SAYS);
    }

    public int saysFor() {
        return tickCount - saysSince;
    }

    /** Not the flag every entity has: the game clears that one whenever somebody's potion effects change. */
    @Override
    public boolean isInvisible() {
        return skin().equals(Resident.UNSEEN) || super.isInvisible();
    }

    @Override
    public boolean sits() {
        return entityData.get(SITS);
    }
}
