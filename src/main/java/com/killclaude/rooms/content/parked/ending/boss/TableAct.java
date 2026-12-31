package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Falls;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Kind;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Sweeps;
import com.killclaude.rooms.level.LiveSite;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The first part: somebody who looks nearly like Claude, and his cards. Each one is an attack, and after it he shuffles and can be hurt. */
final class TableAct extends Act {
    private enum Card { DOUBLE, DELIVERY, GRAVITY, SQUARES }

    private enum Step { HELLO, DEAL, CARD, SHUFFLE, CRACK, LEAVE }

    private static final int HELLO = 50, READ = 30, SHUFFLE = 120, CRACK = 100, LEAVE = 20;
    private static final int MASKS = 3;
    private static final double MASK = 130, CLOSED = 0.25;

    private final ActorEntity he;
    private final List<Card> cards = new ArrayList<>(List.of(Card.values()));
    private final List<BlockPos> crates = new ArrayList<>();
    private final float full;
    private Step step = Step.HELLO;
    private int dealt, masks = MASKS;
    private float mask;

    TableAct(LastFight fight, ActorEntity he) {
        super(fight);
        this.he = he;
        this.full = this.mask = fight.strength(MASK);
        Collections.shuffle(this.cards, fight.random);
    }

    static ActorEntity sitDown(LiveSite live) {
        ActorEntity he = LastFight.cast(live, "false_claude", 2, 5, 8.5f, LastTown.HIS_PLACE, 0);
        he.play("idle");
        return he;
    }

    private void step(Step step) {
        this.step = step;
        this.t = -1;
        this.he.open(step == Step.SHUFFLE);
    }

    @Override
    boolean play(List<ServerPlayer> fighters) {
        switch (this.step) {
            case HELLO -> {
                if (this.t == 0) {
                    this.he.onHit(this::hit);
                    this.fight.title("claude", true);
                    this.fight.grok("table.hello", false);
                    this.he.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.6f);
                }
                if (this.t >= HELLO) step(Step.DEAL);
            }
            case DEAL -> {
                if (this.t == 0) this.he.play("deal", 24, "idle");
                if (this.t == 12) {
                    this.fight.title("card." + card().name().toLowerCase(java.util.Locale.ROOT), true);
                    this.he.sound(SoundEvents.BOOK_PAGE_TURN, 3, 0.7f);
                }
                if (this.t >= 12 + READ) step(Step.CARD);
            }
            case CARD -> {
                if (card(fighters)) {
                    this.dealt++;
                    this.he.play("shuffle");
                    step(Step.SHUFFLE);
                }
            }
            case SHUFFLE -> {
                if (this.t % 14 == 0) this.he.sound(SoundEvents.BOOK_PAGE_TURN, 1.5f, 1.3f);
                if (this.t >= SHUFFLE) {
                    this.he.play("idle");
                    step(Step.DEAL);
                }
            }
            case CRACK -> {
                if (this.t == 0) {
                    this.he.onHit(null);
                    this.he.play("crack", 60, "cracked");
                    this.fight.grok("table.crack", false);
                }
                if (this.t == 32) {
                    this.he.sound(SoundEvents.TRIAL_SPAWNER_BREAK, 3, 0.5f);
                    this.he.sound(SoundEvents.GLASS_BREAK, 3, 0.6f);
                }
                if (this.t == 60) this.fight.grok("table.cracked", true);
                if (this.t >= CRACK) step(Step.LEAVE);
            }
            case LEAVE -> {
                if (this.t == 0) this.he.play("leave");
                // Out of the way of the hole that opens where he sat.
                if (this.t == LEAVE - 8) {
                    Vec3 place = this.fight.world(LastTown.HIS_PLACE);
                    for (ServerPlayer player : fighters) {
                        Vec3 out = player.position().subtract(place).multiply(1, 0, 1);
                        if (out.length() > LastTown.HOLE + 3) continue;
                        player.setDeltaMovement(out.add(0, 0, 0.1).normalize().scale(1.4).add(0, 0.5, 0));
                        player.hurtMarked = true;
                    }
                }
                if (this.t >= LEAVE) {
                    clearCrates();
                    this.fight.live.unstage("table");
                    this.he.discard();
                    this.fight.breathe(fighters);
                    return true;
                }
            }
        }
        return false;
    }

    private Card card() {
        return this.cards.get(this.dealt % this.cards.size());
    }

    private float hit(DamageSource source, float amount) {
        if (this.step == Step.CRACK || this.step == Step.LEAVE) return 0;
        float counts = this.step == Step.SHUFFLE ? amount : (float) (amount * CLOSED);
        this.mask -= counts;
        if (this.mask > 0) return counts;
        this.masks--;
        this.he.sound(SoundEvents.SHIELD_BREAK, 2, 0.6f);
        Vec3 at = this.he.position();
        this.fight.live.level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 7, at.z + 2, 40, 1.2, 1, 0.5, 0.4);
        if (this.masks == 0) {
            this.mask = 0;
            step(Step.CRACK);
            return counts;
        }
        this.mask = this.full;
        this.he.hide("mask_" + (MASKS - this.masks));
        this.fight.grok("table.mask." + (MASKS - this.masks), false);
        if (this.step == Step.SHUFFLE) {
            this.he.play("hurt", 12, "idle");
            step(Step.DEAL);
        }
        return counts;
    }

    // ---------------------------------------------------------------- the cards

    /** @return true once it is over */
    private boolean card(List<ServerPlayer> fighters) {
        return switch (card()) {
            case DOUBLE -> rings();
            case DELIVERY -> crates(fighters);
            case GRAVITY -> sweep(fighters);
            case SQUARES -> squares();
        };
    }

    /** The first one is the faster, so they come further and further apart. */
    private boolean rings() {
        if (this.t == 0) this.he.play("telegraph_slam", 20, "attack_slam");
        if (this.t == 22 || this.t == 29) {
            HazardEntity.spawn(this.he, Kind.RING, this.he.position(), 0, new Vector3f(this.t == 22 ? 0.7f : 0.5f, 40, 0), new Vector3f(), "card_rings", 6);
            this.he.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.8f);
        }
        return this.t >= 100;
    }

    private boolean crates(List<ServerPlayer> fighters) {
        if (this.t == 0) {
            clearCrates();
            this.he.play("idle");
        }
        if (this.t % 16 == 0 && this.t < 80) {
            crate(this.fight.under(this.fight.anyOf(fighters)));
            for (int i = 0; i < 2; i++) crate(this.fight.somewhere(LastTown.RADIUS - 3));
        }
        return this.t >= 120;
    }

    private void crate(Vec3 at) {
        HazardEntity.spawn(this.he, Kind.DISC, at, 0, new Vector3f(1.7f, 34, Falls.CRATE.ordinal()), new Vector3f(), "card_crate", 6).then(() -> {
            this.fight.sound(at, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1, 0.8f);
            BlockPos corner = this.fight.local(BlockPos.containing(at.add(-0.5, 0.1, -0.5)));
            AABB box = AABB.encapsulatingFullBlocks(this.fight.live.site.world(corner), this.fight.live.site.world(corner.offset(1, 1, 1)));
            boolean free = this.fight.live.level.noCollision(box.deflate(0.01)) && this.fight.live.level.players().stream().noneMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(box))
                    && this.he.position().distanceTo(at) > 6;
            if (!free) {
                this.fight.puff(at);
                return;
            }
            for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(1, 1, 1))) {
                this.fight.live.set(pos, LastTown.CRATE.defaultBlockState());
                this.crates.add(pos.immutable());
            }
        });
    }

    private void clearCrates() {
        for (BlockPos pos : this.crates) this.fight.live.set(pos, Blocks.AIR.defaultBlockState());
        this.crates.clear();
    }

    private boolean sweep(List<ServerPlayer> fighters) {
        if (this.t == 0) {
            this.fight.feather.on(fighters, 0.25);
            this.he.sound(SoundEvents.BEACON_ACTIVATE, 2, 1.6f);
        }
        int from = this.t < 72 ? 14 : 72;
        if (this.t == from) {
            this.he.play("telegraph_sweep", 24, "attack_sweep");
            HazardEntity.spawn(this.he, Kind.STRIP, this.he.position(), -75, new Vector3f(38, 3, 24), new Vector3f(), "card_sweep", 0);
        }
        if (this.t == from + 24) {
            HazardEntity.spawn(this.he, Kind.BEAM, this.he.position(), 0, new Vector3f(38, 2.4f, 24), new Vector3f(-75, 75, Sweeps.HAND.ordinal()), "card_sweep", 7);
            this.he.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.5f);
        }
        if (this.t < 126) return false;
        this.fight.feather.off();
        return true;
    }

    private boolean squares() {
        if (this.t == 0 || this.t == 66) {
            boolean first = this.t == 0;
            HazardEntity.spawn(this.he, Kind.SQUARES, this.fight.world(LastTown.MIDDLE), 0, new Vector3f(4, 24, first ? 0 : 1), new Vector3f(first ? 40 : 28, 26, 0), "card_squares", 2);
            this.he.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 3, first ? 0.7f : 1);
        }
        if (this.t == 40 || this.t == 94) this.he.sound(SoundEvents.FIRECHARGE_USE, 2, 0.7f);
        return this.t >= 124;
    }

    @Override
    void skip() {
        this.fight.live.unstage("table");
        this.he.discard();
    }

    @Override
    float left() {
        return Math.max(0, this.masks - 1 + this.mask / this.full) / MASKS;
    }

    @Override
    String describe() {
        return "table " + this.step + " " + card() + " " + this.t + ", " + this.masks + " masks";
    }
}
