package com.killclaude.director;

import com.killclaude.KcIds;
import com.killclaude.camera.Films;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.sound.KcSounds;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A fight with a {@link Site.Boss}: brings it in, tells the room when a round is lost, and sends a few
 * enemies now and then, because they carry ammo and healing. Won when the boss is free.
 */
public final class BossBattle implements Encounter {
    private static final int ENTER_AT = 20;
    private static final int HINT_AFTER = 500;
    private static final int MINIONS_EVERY = 500;

    private final LiveSite live;
    private final Site.Boss spec;
    private final List<Site.Spawn> spawns;
    /** Spots further up or down than this are on another floor than the boss. */
    private static final double STOREY = 8;
    /** In a room without spots on the ground it sends Cursors, one fewer than it would send Tokens. */
    private final boolean flying;
    private final double health;
    private final int party;
    private final Random random;
    private final List<UUID> minions = new ArrayList<>();
    private UUID boss;
    /** The object that knows the room. A boss reloaded with its chunk is a new one that doesn't. */
    private BossEntity wired;
    private Vec3 lastSeen;
    private int missing;
    private int round = 1;
    private int ticks;
    private int nextMinions = MINIONS_EVERY;
    /** A new round brings its own, whoever is left of the last. */
    private boolean newRound;
    private int hintAt = HINT_AFTER;
    /** Tips given in this round. */
    private int tips;
    private int killed;
    private float left = 1;

    public BossBattle(LiveSite live, Site.Boss spec, List<Site.Spawn> spawns, int party, long seed) {
        this(live, spec, spawns, party, 1, seed);
    }

    /** @param health its own is multiplied by this, on top of what the party's size does */
    public BossBattle(LiveSite live, Site.Boss spec, List<Site.Spawn> spawns, int party, double health, long seed) {
        this.health = health;
        this.live = live;
        this.spec = spec;
        this.flying = spawns.stream().noneMatch(s -> s.mode() == Site.Mode.GROUND);
        this.spawns = spawns.stream().filter(s -> s.mode() == (flying ? Site.Mode.AIR : Site.Mode.GROUND)).toList();
        this.party = Math.max(1, party);
        this.random = new Random(seed);
        this.lastSeen = live.site.world(spec.at());
    }

    @Override
    public boolean tick(Collection<ServerPlayer> fighters, double intensity) {
        ticks++;
        if (ticks < ENTER_AT) return false;
        if (ticks == ENTER_AT) enter();
        tickMinions();
        BossEntity entity = live.level.getEntity(boss) instanceof BossEntity b && !b.isRemoved() ? b : null;
        if (entity == null) {
            // Asleep with its chunk is not gone. Really gone, it is put back in the round it was in.
            // So does one whose chunk sleeps for ten seconds with a player close by: nobody could fight it there.
            boolean awake = live.level.isPositionEntityTicking(BlockPos.containing(lastSeen));
            if (awake || fighters.stream().anyMatch(f -> f.position().closerThan(lastSeen, 64))) missing++;
            if (missing > (awake ? 40 : 200)) enter();
            return false;
        }
        missing = 0;
        if (entity != wired) {
            wired = entity;
            spec.onEnter().accept(live, entity);
        }
        lastSeen = entity.position();
        left = entity.fightLeft();
        if (entity.isFreed()) {
            clearMinions();
            return entity.isDone();
        }
        if (entity.round() != round) {
            int lost = round;
            round = entity.round();
            hintAt = ticks + entity.firstHintAfter();
            tips = 0;
            nextMinions = ticks + 110;
            newRound = !spec.crowd().isEmpty();
            spec.onRound().accept(live, lost);
        } else if (entity.isDown()) hintAt = ticks + HINT_AFTER;
        if (ticks >= hintAt) {
            // First a nudge, then in plain words, then less and less often: whoever still doesn't do it has read it.
            hintAt = ticks + HINT_AFTER * (tips < 2 ? 1 : Math.min(4, tips));
            live.run.tip(Component.translatable(tip(entity, tips++ > 0)));
        }
        if (ticks >= nextMinions) {
            nextMinions = ticks + MINIONS_EVERY;
            if (minions.isEmpty() || newRound) sendMinions();
            newRound = false;
        }
        return false;
    }

    private String tip(BossEntity entity, boolean plain) {
        String key = "killclaude.boss." + spec.entity().getPath() + "." + entity.hint();
        return plain && Language.getInstance().has(key + ".plain") ? key + ".plain" : key;
    }

    @Override
    public @Nullable String advice() {
        return wired == null || wired.isFreed() ? null : tip(wired, true);
    }

    private void enter() {
        missing = 0;
        if (!(BuiltInRegistries.ENTITY_TYPE.get(spec.entity()).create(live.level) instanceof BossEntity entity)) throw new IllegalStateException(spec.entity() + " is no boss");
        Vec3 at = live.site.world(spec.at());
        entity.addTag(Site.RUN_TAG);
        entity.moveTo(at.x, at.y, at.z, 180, 0);
        entity.prepare(health * (1 + 0.6 * (party - 1)), round);
        entity.setDepth(live.run.layer());
        if (boss == null) {
            live.run.say(Component.translatable("killclaude.boss." + spec.entity().getPath() + ".enter"));
            hintAt = ticks + entity.firstHintAfter();
        }
        boolean first = boss == null;
        wired = entity;
        spec.onEnter().accept(live, entity);
        // Before it is sent to anybody, so nobody sees it turn round.
        entity.facePartyFor(live.playersHere());
        if (boss == null) live.level.playSound(null, BlockPos.containing(at), KcSounds.BOSS_ENTER.value(), SoundSource.HOSTILE, 3, 1);
        live.level.addFreshEntity(entity);
        if (first) Films.bossEnters(entity, live.playersHere());
        boss = entity.getUUID();
        lastSeen = at;
    }

    private void sendMinions() {
        List<Vec3> spots = new ArrayList<>();
        // Only where there is still a floor.
        for (Site.Spawn spawn : spawns) {
            Vec3 at = live.site.world(spawn.pos());
            if (flying || !live.level.getBlockState(BlockPos.containing(at).below()).isAir()) spots.add(at);
        }
        // A fight that goes down through a house: they come to the floor it is on, and wait for nobody on the one below.
        if (spots.stream().anyMatch(at -> Math.abs(at.y - lastSeen.y) < STOREY)) spots.removeIf(at -> Math.abs(at.y - lastSeen.y) >= STOREY);
        if (spots.isEmpty()) return;
        List<ResourceLocation> crowd = round <= spec.crowd().size() ? spec.crowd().get(round - 1) : List.of();
        int count = crowd.isEmpty() ? (flying ? 1 : 2) + party : crowd.size() + party - 1;
        for (int i = 0; i < count; i++) {
            ResourceLocation kind = !crowd.isEmpty() ? crowd.get(i % crowd.size()) : flying ? KcIds.CURSOR : KcIds.TOKEN;
            Vec3 at = spots.get(random.nextInt(spots.size())).add(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5);
            if (!flying && EnemyEntities.all().stream().anyMatch(e -> e.id().equals(kind) && e.has(Tag.FLYING))) at = at.add(0, 3, 0);
            Entity minion = BuiltInRegistries.ENTITY_TYPE.get(kind).create(live.level);
            if (minion == null) return;
            minion.addTag(Site.RUN_TAG);
            minion.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
            live.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.4, at.z, 12, 0.3, 0.4, 0.3, 0.05);
            live.level.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 0.7f, 1.3f);
            if (live.level.addFreshEntity(minion)) minions.add(minion.getUUID());
        }
    }

    private void tickMinions() {
        minions.removeIf(id -> {
            Entity entity = live.level.getEntity(id);
            if (entity != null && entity.isAlive()) {
                // It went with the floor.
                if (entity.getY() > Math.min(centre().y, lastSeen.y) - 12) return false;
                entity.discard();
                return true;
            }
            if (entity != null) killed++;
            return true;
        });
    }

    private void clearMinions() {
        for (UUID id : minions) {
            Entity entity = live.level.getEntity(id);
            if (entity == null) continue;
            live.level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 0.3, entity.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            entity.discard();
        }
        minions.clear();
    }

    @Override
    public int wave() {
        return round;
    }

    @Override
    public int waveCount() {
        return BossEntity.ROUNDS;
    }

    @Override
    public float remaining() {
        return left;
    }

    @Override
    public int killed() {
        return killed;
    }

    @Override
    public Vec3 centre() {
        return live.site.world(spec.at());
    }

    @Override
    public List<UUID> enemies() {
        List<UUID> out = new ArrayList<>(minions);
        if (boss != null) out.add(boss);
        return out;
    }

    @Override
    public void end() {
        clearMinions();
        Entity entity = boss == null ? null : live.level.getEntity(boss);
        if (entity != null) entity.discard();
    }

    @Override
    public Component title() {
        return Component.translatable("entity." + spec.entity().getNamespace() + "." + spec.entity().getPath());
    }
}
