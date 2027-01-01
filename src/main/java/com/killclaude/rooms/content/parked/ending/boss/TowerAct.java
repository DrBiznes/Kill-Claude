package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Falls;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Kind;
import com.killclaude.rooms.content.parked.ending.boss.LastTown.Step;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** The third part: Claude builds a way up, and what is left of the other one deletes the ground below it. */
final class TowerAct extends Act {
    /** How many steps he is ahead, and ticks for one. */
    private static final int AHEAD = 9, EACH = 2;
    private static final int CELL = 6, BLINK = 30, BETWEEN = 12, FIRST = 80;
    private static final int VOLLEYS = 3, VOLLEY = 26, OPEN = 100;
    private static final double SHELL = 80, FALL_DAMAGE = 3;

    private final List<Step> steps = LastTown.tower();
    private final List<int[]> cells = new ArrayList<>();
    /** What the ground was before he deleted it, for when it comes back. */
    private final Map<BlockPos, BlockState> gone = new HashMap<>();
    private int built, removed, blinking, deleted;
    /** The highest step anybody has stood on, and the last landing somebody reached. */
    private int best = -1, landing;
    private boolean fighting;
    private float shell, full;

    TowerAct(LastFight fight) {
        super(fight);
        int n = LastTown.DELETED / CELL;
        for (int x = -n; x < n; x++) for (int z = -n; z < n; z++) if (far(x, z) < LastTown.DELETED) this.cells.add(new int[] {x, z});
        this.cells.sort(Comparator.comparingDouble((int[] c) -> -far(c[0], c[1])));
    }

    private static double far(int x, int z) {
        return Math.hypot((x + 0.5) * CELL, (z + 0.5) * CELL);
    }

    @Override
    boolean play(List<ServerPlayer> fighters) {
        if (this.ticks == 0) {
            this.full = this.shell = this.fight.strength(SHELL);
            this.fight.title("tower", true);
            this.fight.say("tower.build");
            this.fight.claude(this.steps.get(0).feet().add(2.5, 0, 1.5), 180);
        }
        follow(fighters);
        build();
        delete();
        catchFallen(fighters);
        if (this.fighting) return duel(fighters);
        fly();
        return false;
    }

    @Override
    String chatter() {
        return "tower.chat";
    }

    // ---------------------------------------------------------------- the way up

    private void follow(List<ServerPlayer> fighters) {
        for (ServerPlayer player : fighters) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(this.fight.live.site.origin));
            for (int i = this.built - 1; i > this.best; i--) {
                Step step = this.steps.get(i);
                double wide = step.landing() > 0 ? LastTown.LANDING_WIDE : 2;
                if (Math.abs(at.y - step.feet().y) > 1.4 || at.subtract(step.feet()).horizontalDistance() > wide) continue;
                this.best = i;
                if (step.landing() > this.landing) arrive(step, fighters);
                break;
            }
        }
    }

    private void arrive(Step step, List<ServerPlayer> fighters) {
        this.landing = step.landing();
        this.fighting = true;
        this.t = 0;
        this.fight.claude(step.feet().add(outwards(step.feet()).scale(4)), 0);
        // What is below the last landing isn't needed any more.
        int until = this.landing < 2 ? 0 : number(this.landing - 1);
        for (; this.removed < until; this.removed++) clear(this.steps.get(this.removed));
        for (ServerPlayer player : fighters) this.fight.live.safeAt(player, this.fight.world(step.feet()));
        this.fight.sound(this.fight.world(step.feet()), SoundEvents.NOTE_BLOCK_CHIME.value(), 2, 0.8f + 0.1f * this.landing);
    }

    /** A little ahead of whoever is first, or null while there is nothing to climb. */
    @Nullable Vec3 next() {
        return this.fighting || this.built == 0 ? null : this.fight.world(this.steps.get(Math.min(this.built - 1, this.best + 2)).feet());
    }

    private int number(int landing) {
        return landing * (LastTown.STEPS + 1) - 1;
    }

    private void build() {
        // Nothing further up before the core has fled from here.
        int limit = Math.min(this.steps.size(), (this.fighting ? this.landing : this.landing + 1) * (LastTown.STEPS + 1));
        if (this.built >= limit || this.built > this.best + AHEAD || this.ticks % EACH != 0) return;
        Step step = this.steps.get(this.built++);
        step.blocks().forEach(this.fight.live::set);
        Vec3 at = this.fight.world(step.feet());
        this.fight.live.level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 0.2, at.z, 6, 1, 0.1, 1, 1);
        this.fight.sound(at, SoundEvents.AMETHYST_BLOCK_PLACE, 1, 0.8f + 0.02f * (this.built % (LastTown.STEPS + 1)));
    }

    private void clear(Step step) {
        for (BlockPos pos : step.blocks().keySet()) this.fight.live.set(pos, Blocks.AIR.defaultBlockState());
    }

    /** Also while the last question is open. */
    void catchFallen(List<ServerPlayer> fighters) {
        double floor = LastTown.FLOOR + Math.max(0, this.landing - 1) * LastTown.RISE - 4;
        Vec3 to = this.fight.world(this.landing > 0 ? this.steps.get(number(this.landing)).feet() : this.steps.get(Math.max(0, this.built - 2)).feet());
        for (ServerPlayer player : fighters) {
            if (player.getY() - this.fight.live.site.origin.getY() > floor) continue;
            this.fight.live.run.teleport(player, to, player.getYRot());
            this.fight.live.safeAt(player, to);
            this.fight.puff(to);
            Combat.api().damage(DamageEvent.of(null, player, KcIds.id("pit"), DamageEvent.Kind.STATUS, FALL_DAMAGE).noCrit().hitStop(0));
            this.fight.sound(to, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2f);
        }
    }

    // ---------------------------------------------------------------- the ground

    private void delete() {
        if (this.ticks < FIRST || (this.ticks - FIRST) % BETWEEN != 0) return;
        if (this.blinking < this.cells.size()) each(this.cells.get(this.blinking++), LastTown.FLOOR - 1, LastTown.FLOOR - 1, Blocks.WHITE_CONCRETE.defaultBlockState());
        if (this.blinking - this.deleted > BLINK / BETWEEN || this.blinking == this.cells.size() && this.deleted < this.blinking) {
            int[] cell = this.cells.get(this.deleted++);
            each(cell, LastTown.FLOOR - 36, LastTown.FLOOR + 5, Blocks.AIR.defaultBlockState());
            this.fight.sound(this.fight.world(new Vec3((cell[0] + 0.5) * CELL, LastTown.FLOOR, (cell[1] + 0.5) * CELL)), SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.5f);
        }
    }

    private void each(int[] cell, int from, int to, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(cell[0] * CELL, from, cell[1] * CELL, cell[0] * CELL + CELL - 1, to, cell[1] * CELL + CELL - 1)) {
            BlockState before = this.fight.live.level.getBlockState(this.fight.live.site.world(pos));
            if (before.isAir()) continue;
            // The way up isn't part of the ground.
            BlockState authored = this.fight.live.site.authored(pos);
            if (!authored.isAir()) this.gone.putIfAbsent(pos.immutable(), authored);
            this.fight.live.set(pos, state);
        }
    }

    Map<BlockPos, BlockState> gone() {
        return this.gone;
    }

    /** All that still stands of it. */
    void takeDown() {
        for (; this.removed < this.built; this.removed++) clear(this.steps.get(this.removed));
    }

    // ---------------------------------------------------------------- the core

    private static Vec3 outwards(Vec3 feet) {
        return feet.subtract(LastTown.MIDDLE).multiply(1, 0, 1).normalize();
    }

    /** Over the inner side of a landing, low enough for a sword. */
    private Vec3 spot(int landing) {
        Vec3 feet = this.steps.get(number(landing)).feet();
        return this.fight.world(feet.subtract(outwards(feet).scale(3)).add(0, 0.7, 0));
    }

    /** On the last landing beside the way to the core, where everybody who looks at it sees who stands there. Local. */
    Vec3 front() {
        Vec3 feet = this.steps.get(number(LastTown.LANDINGS)).feet(), out = outwards(feet);
        return feet.subtract(out.scale(0.4)).add(out.yRot((float) Math.PI / 2).scale(2.2));
    }

    private void fly() {
        ActorEntity core = this.fight.core;
        // High over the next landing: it gets out of reach and waits there.
        Vec3 to = spot(Math.min(LastTown.LANDINGS, this.landing + 1)).add(0, 3 + Math.sin(this.ticks * 0.1), 0), way = to.subtract(core.position());
        core.setPos(core.position().add(way.length() < 0.8 ? way.scale(0.2) : way.normalize().scale(0.8)));
        look(core);
    }

    private void look(ActorEntity core) {
        this.fight.live.level.players().stream().filter(p -> !p.isSpectator()).min(Comparator.comparingDouble(p -> p.distanceToSqr(core)))
                .ifPresent(p -> core.face((float) Math.toDegrees(Math.atan2(core.getX() - p.getX(), p.getZ() - core.getZ()))));
    }

    /** @return true once it is over for good */
    private boolean duel(List<ServerPlayer> fighters) {
        ActorEntity core = this.fight.core;
        Vec3 way = spot(this.landing).subtract(core.position());
        core.setPos(core.position().add(way.scale(0.2)));
        look(core);
        int shots = 20 + VOLLEYS * VOLLEY, now = this.t % (shots + OPEN + 26);
        if (now < shots) {
            if (now >= 20 && (now - 20) % VOLLEY == 0) {
                core.play("telegraph_delete", 12, "attack_delete");
                for (ServerPlayer player : fighters) shot(player.getX(), player.getZ());
                shot(core.getX() + (this.fight.random.nextDouble() - 0.5) * 8, core.getZ() + (this.fight.random.nextDouble() - 0.5) * 8);
            }
            return false;
        }
        if (now == shots + 14) {
            core.play("open_up", 8, "open");
            core.open(true);
            core.onHit(this::hit);
            core.sound(SoundEvents.TRIAL_SPAWNER_OPEN_SHUTTER, 2, 1);
        }
        if (now == shots + 14 + OPEN) shut("close");
        if (this.shell > 0) return false;
        shut("flee");
        if (this.landing == LastTown.LANDINGS) return true;
        this.fighting = false;
        this.shell = this.full;
        this.fight.breathe(fighters);
        this.fight.grok("tower.flee." + this.landing, true);
        return false;
    }

    private void shot(double x, double z) {
        Vec3 at = new Vec3(x, spot(this.landing).y - 0.7, z);
        HazardEntity.spawn(this.fight.core, Kind.DISC, at, 0, new Vector3f(2, 24, Falls.DELETE.ordinal()), new Vector3f(), "core_delete", 6)
                .then(() -> this.fight.sound(at, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.6f));
    }

    private void shut(String animation) {
        ActorEntity core = this.fight.core;
        core.open(false);
        core.onHit(null);
        core.play(animation, animation.equals("close") ? 6 : 20, "idle");
    }

    private float hit(DamageSource source, float amount) {
        if (this.shell <= 0) return 0;
        this.shell -= amount;
        return amount;
    }

    /** Everybody on the last landing, with the whole way up below them and the ground still there. */
    @Override
    void skip() {
        for (; this.built < this.steps.size(); this.built++) this.steps.get(this.built).blocks().forEach(this.fight.live::set);
        this.landing = LastTown.LANDINGS;
        Vec3 feet = this.steps.get(number(this.landing)).feet(), at = this.fight.world(feet);
        this.fight.core.setPos(spot(this.landing));
        look(this.fight.core);
        this.fight.claude(feet.add(outwards(feet).scale(4)), 0);
        for (ServerPlayer player : this.fight.live.run.party()) {
            this.fight.live.run.teleport(player, at, player.getYRot());
            this.fight.live.safeAt(player, at);
        }
    }

    @Override
    float left() {
        if (this.full == 0) return 1;
        int fought = this.fighting ? this.landing - 1 : this.landing;
        return (LastTown.LANDINGS - fought - 1 + Math.max(0, this.shell / this.full)) / LastTown.LANDINGS;
    }

    @Override
    String describe() {
        return "tower landing " + this.landing + (this.fighting ? " duel " : " climb ") + this.t + ", step " + this.best + " of " + this.built;
    }
}
