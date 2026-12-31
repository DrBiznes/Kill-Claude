package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.KcIds;
import com.killclaude.director.Economy;
import com.killclaude.director.Encounter;
import com.killclaude.rooms.content.parked.ending.EndingModule;
import com.killclaude.rooms.content.parked.ending.GrokVoice;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.sound.Conductor;
import com.killclaude.sound.MusicPayload.Focus;
import com.killclaude.sound.Tracks;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The last fight, one {@link Act} after another (docs/FINALE.md §2). It owns everybody on the stage and says what they play; what
 * they look like is in {@link ActorEntity}, what hurts in {@link HazardEntity}, where it happens in {@link LastTown}.
 */
public final class LastFight implements Encounter {
    public static final String ID = "last";
    /** So long he and Claude have been quiet before he starts to chat, in ticks. */
    private static final int BORED = 200, AFTER_CLAUDE = 90;
    private static final float[] SHARE = {0.3f, 0.45f, 0.24f, 0.01f};

    /** By part. When he asks whether you are sure, there is nothing left to hear. */
    private static final List<String> SONGS = List.of(Tracks.LAST_TABLE, Tracks.LAST_MECHA, Tracks.LAST_TOWER, "");

    /** The one that is going on, for the chat and for robots. */
    private static @Nullable LastFight now;

    final LiveSite live;
    final Random random;
    final Feather feather = new Feather();
    private final int party;
    private final double health;
    private final List<Entity> stage = new ArrayList<>();
    private final Set<UUID> minions = new HashSet<>();
    private final List<Act> acts;
    private int act, killed, heard = -1;
    private final GrokVoice voice;
    /** While he pretends to be Claude he can only beep like him, and it isn't quite right: how many ticks of that are left. */
    private int beeps;
    private long claudeSpoke;
    /** The real one, once he is out. */
    @Nullable ClaudeEntity claude;
    @Nullable ActorEntity core;
    final TowerAct tower;

    LastFight(LiveSite live, int party, ActorEntity he) {
        now = this;
        this.live = live;
        this.voice = new GrokVoice(live);
        this.party = Math.max(1, party);
        this.health = Economy.bossHealth(live.run.difficulty()) * (1 + 0.6 * (this.party - 1));
        this.random = new Random(live.run.seed() ^ ID.hashCode());
        this.stage.add(he);
        this.tower = new TowerAct(this);
        this.acts = List.of(new TableAct(this, he), new MechaAct(this), this.tower, new AskAct(this));
    }

    // ---------------------------------------------------------------- for the acts

    /** What something takes before it breaks, from what one player on the easiest temperature needs. */
    float strength(double base) {
        return (float) (base * this.health);
    }

    int party() {
        return this.party;
    }

    Vec3 world(Vec3 local) {
        return this.live.site.world(local);
    }

    ActorEntity cast(String model, float size, float wide, float high, Vec3 local, float yaw) {
        ActorEntity actor = cast(this.live, model, size, wide, high, local, yaw);
        this.stage.add(actor);
        return actor;
    }

    static ActorEntity cast(LiveSite live, String model, float size, float wide, float high, Vec3 local, float yaw) {
        ActorEntity actor = new ActorEntity(EndingModule.ACTOR.get(), live.level).cast(model, size, wide, high, live.site.world(local), yaw);
        live.level.addFreshEntity(actor);
        return actor;
    }

    <T extends Entity> T keep(T entity) {
        this.stage.add(entity);
        return entity;
    }

    /** The real Claude, somewhere new. */
    void claude(Vec3 local, float yaw) {
        this.live.run.claudeGone(false);
        if (this.claude != null) {
            puff(this.claude.position());
            this.claude.discard();
        }
        this.claude = Hub.guest(this.live.level, "host", world(local), yaw);
        if (this.claude == null) return;
        this.claude.addTag(Site.RUN_TAG);
        puff(this.claude.position());
        this.stage.add(this.claude);
    }

    void puff(Vec3 at) {
        this.live.level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.8, at.z, 14, 0.4, 0.6, 0.4, 0.03);
    }

    void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        this.live.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** The real Claude says it. */
    void say(String key) {
        this.claudeSpoke = this.live.level.getGameTime();
        this.live.run.say(Component.translatable("killclaude.ending." + key));
    }

    /** The other one does. His name is only there once his mask is off. */
    void grok(String key, boolean named) {
        Component line = Component.translatable(named ? "killclaude.ending.grok.says" : "killclaude.ending.claude.says", Component.translatable("killclaude.ending." + key))
                .withStyle(named ? ChatFormatting.RED : ChatFormatting.WHITE);
        this.live.run.party().forEach(p -> p.sendSystemMessage(line));
        if (GrokVoice.ticks(key) > 0) this.voice.say(key, mouth(), 6);
        else this.beeps = line.getString().length();
    }

    private Vec3 mouth() {
        return this.core != null && !this.core.isRemoved() ? this.core.position() : world(LastTown.HIS_PLACE.add(0, 12, 0));
    }

    /** He is cut off. */
    void hush() {
        this.voice.stop();
        this.beeps = 0;
    }

    /** What he says by himself in between. */
    private void chatter() {
        if (this.beeps > 0 && this.beeps-- % 2 == 0) sound(mouth(), SoundEvents.NOTE_BLOCK_BIT.value(), 2, this.random.nextInt(7) == 0 ? 0.95f : 0.5f + this.random.nextFloat() * 0.12f);
        String kind = this.acts.get(this.act).chatter();
        if (kind == null || this.voice.talking() || this.voice.quiet() < BORED || this.live.level.getGameTime() - this.claudeSpoke < AFTER_CLAUDE) return;
        grok(this.voice.next(kind), true);
    }

    void title(String key, boolean sub) {
        Component title = Component.translatable("killclaude.ending." + key);
        Component under = sub ? Component.translatable("killclaude.ending." + key + ".sub") : null;
        this.live.run.party().forEach(p -> this.live.run.title(p, title, under));
    }

    ServerPlayer anyOf(List<ServerPlayer> fighters) {
        return fighters.get(this.random.nextInt(fighters.size()));
    }

    /** Somewhere in the yard and not in the hole, feet height. World coordinates. */
    Vec3 somewhere(double reach) {
        for (int i = 0; ; i++) {
            double angle = this.random.nextDouble() * Mth.TWO_PI, far = Math.sqrt(this.random.nextDouble()) * reach;
            Vec3 at = LastTown.MIDDLE.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
            if (i > 20 || at.distanceTo(LastTown.HIS_PLACE) > LastTown.HOLE + 2) return world(at);
        }
    }

    /** Where somebody stands, on the floor of the yard. */
    Vec3 under(ServerPlayer player) {
        return new Vec3(player.getX(), world(LastTown.MIDDLE).y, player.getZ());
    }

    /** A few small ones, because they carry ammo and healing. */
    void crowd() {
        for (int i = 0; i < 2 + this.party; i++) {
            Entity minion = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(this.live.level);
            if (minion == null) return;
            Vec3 at = somewhere(LastTown.RADIUS - 4);
            minion.addTag(Site.RUN_TAG);
            minion.moveTo(at.x, at.y, at.z, this.random.nextFloat() * 360, 0);
            this.live.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.4, at.z, 12, 0.3, 0.4, 0.3, 0.05);
            if (this.live.level.addFreshEntity(minion)) this.minions.add(minion.getUUID());
        }
    }

    void clearCrowd() {
        for (UUID id : this.minions) {
            Entity entity = this.live.level.getEntity(id);
            if (entity == null) continue;
            puff(entity.position());
            entity.discard();
        }
        this.minions.clear();
    }

    /** Between two rounds: the dead stand up, and the others get a little back. */
    void breathe(List<ServerPlayer> fighters) {
        this.live.run.reviveAll();
        fighters.forEach(p -> p.heal(p.getMaxHealth() * 0.2f));
    }

    // ---------------------------------------------------------------- being a fight

    @Override
    public boolean tick(Collection<ServerPlayer> fighters, double intensity) {
        this.minions.removeIf(id -> {
            Entity entity = this.live.level.getEntity(id);
            if (entity != null && entity.isAlive()) return false;
            this.killed++;
            return true;
        });
        this.feather.tick(this.live.level.getServer());
        List<ServerPlayer> standing = List.copyOf(fighters);
        if (standing.isEmpty()) return false;
        if (this.heard != this.act) {
            this.heard = this.act;
            Conductor.cue(this.live.run, SONGS.get(this.act), Focus.FIGHT);
        }
        chatter();
        if (!this.acts.get(this.act).tick(standing)) return false;
        if (this.act == this.acts.size() - 1) return true;
        this.act++;
        if (this.acts.get(this.act) instanceof AskAct) hush();
        return false;
    }

    /** What somebody wrote while the last question is open. */
    public static void heard(ServerPlayer player, String text) {
        if (now != null && now.acts.get(now.act) instanceof AskAct ask && now.live.run.party().contains(player)) ask.heard(text);
    }

    public static @Nullable LastFight now() {
        return now;
    }

    /** Where somebody who climbs has to go next, for robots. */
    public @Nullable Vec3 wayUp() {
        return this.acts.get(this.act) == this.tower ? this.tower.next() : null;
    }

    /** Leaves out what comes before a part, for practice. */
    void skipTo(int part) {
        for (; this.act < part; this.act++) this.acts.get(this.act).skip();
    }

    @Override
    public int wave() {
        return this.act + 1;
    }

    @Override
    public int waveCount() {
        return SHARE.length;
    }

    @Override
    public float remaining() {
        float left = SHARE[this.act] * Mth.clamp(this.acts.get(this.act).left(), 0, 1);
        for (int i = this.act + 1; i < SHARE.length; i++) left += SHARE[i];
        return left;
    }

    @Override
    public int killed() {
        return this.killed;
    }

    @Override
    public Vec3 centre() {
        return world(LastTown.MIDDLE);
    }

    @Override
    public List<UUID> enemies() {
        List<UUID> out = new ArrayList<>(this.minions);
        for (Entity entity : this.stage) if (entity instanceof ActorEntity && !entity.isRemoved()) out.add(entity.getUUID());
        return out;
    }

    @Override
    public Component title() {
        return Component.translatable("killclaude.ending." + (this.act == 0 ? "claude" : this.act == 1 ? "mecha" : "core"));
    }

    @Override
    public void end() {
        if (now == this) now = null;
        hush();
        this.acts.forEach(Act::end);
        this.feather.end(this.live.level.getServer());
        this.stage.forEach(Entity::discard);
        this.stage.clear();
        clearCrowd();
    }

    /** After the win: everybody who is only here for the fight goes, and the real Claude stays. */
    void bow() {
        this.stage.remove(this.claude);
        end();
    }

    @Override
    public String describe() {
        return "part " + wave() + " " + this.acts.get(this.act).describe() + ", " + (int) (remaining() * 100) + "% left";
    }

    BlockPos local(BlockPos world) {
        return world.subtract(this.live.site.origin);
    }
}
