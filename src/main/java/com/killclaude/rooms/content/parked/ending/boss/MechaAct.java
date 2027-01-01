package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.rooms.content.parked.ending.GrokVoice;
import com.killclaude.rooms.content.parked.ending.arm.ArmEntity;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Falls;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Kind;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Sweeps;
import com.killclaude.items.PassiveItem;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** The second part: he wears the town. An arm comes down, somebody runs up it and breaks the lock, and the house goes home. */
final class MechaAct extends Act {
    private enum Step { RISE, EDIT, ATTACK, SLAM, BREAK, OPEN, FALL }

    private enum Attack { RAIN, FIST, BEAM, MELTDOWN, COPY }

    /** What he does before an arm comes down, round by round. */
    private static final List<List<Attack>> ROUNDS = List.of(
            List.of(Attack.RAIN, Attack.FIST),
            List.of(Attack.BEAM, Attack.COPY, Attack.RAIN, Attack.FIST, Attack.COPY, Attack.BEAM),
            List.of(Attack.MELTDOWN, Attack.COPY, Attack.BEAM, Attack.FIST, Attack.COPY, Attack.RAIN));
    /** The one joke of its kind in the game (james, 2026-12-28). It comes with the worst edit. */
    private static final String MUSTACHE = "mustache";
    private static final String COPY = "last_copy";
    private static final int PER_SLAM = 2;
    private static final double LOCK = 80, LAST_LOCK = 60, ARM_OUT = 8.75;
    /** They turn outwards more than inwards: the way up an arm must not lead through his chest. */
    private static final float ARM_OUTWARDS = 16, ARM_SPREAD = 26;

    private ActorEntity body;
    /** His left one is in the east. */
    private final ArmEntity[] arms = new ArmEntity[2];
    private Step step = Step.RISE;
    private int round, attack, since;
    private boolean broke;
    private int copied;
    /** Somebody changes his prompt before every round. */
    private @Nullable PromptBox prompt;

    MechaAct(LastFight fight) {
        super(fight);
    }

    private void step(Step step) {
        this.step = step;
        this.t = -1;
    }

    /** The arm whose lock is next. In the last round it is the one and then the other. */
    private int next() {
        return this.round < 2 ? this.round : this.arms[0].isLocked() ? 0 : 1;
    }

    private ArmEntity other() {
        return this.arms[1 - next()];
    }

    @Override
    boolean play(List<ServerPlayer> fighters) {
        switch (this.step) {
            case RISE -> rise();
            case EDIT -> edit();
            case ATTACK -> {
                if (attack(fighters)) {
                    this.attack++;
                    this.since++;
                    step(this.since >= PER_SLAM ? Step.SLAM : Step.ATTACK);
                }
            }
            case SLAM -> slam(fighters);
            case BREAK -> breaks(fighters);
            case OPEN -> open(fighters);
            case FALL -> {
                return fall();
            }
        }
        return false;
    }

    private void rise() {
        if (this.t == 0) {
            this.body = this.fight.cast("mecha_grok", 2, 9, 20, LastTown.HIS_PLACE, 0);
            this.body.hide(MUSTACHE);
            this.body.play("spawn", 60, "idle");
            this.fight.title("mecha", true);
            this.body.sound(SoundEvents.WARDEN_EMERGE, 4, 0.7f);
        }
        if (this.t == 44) {
            for (int i = 0; i < 2; i++) {
                this.arms[i] = this.fight.keep(ArmEntity.spawn(this.fight.live.level, this.fight.world(LastTown.HIS_PLACE.add(i == 0 ? ARM_OUT : -ARM_OUT, 0, 0)), i == 0 ? -ARM_OUTWARDS : ARM_OUTWARDS, ARM_SPREAD, this.fight.strength(LOCK))
                        .blocks((at, state) -> this.fight.live.set(this.fight.local(at), state)));
                this.arms[i].onBroken(() -> this.broke = true);
            }
            this.fight.grok("mecha.hello", true);
            this.fight.crowd();
        }
        if (this.t >= 50 + GrokVoice.ticks("mecha.hello")) step(Step.EDIT);
    }

    private void edit() {
        int number = this.round + 1;
        // Claude comments once he has finished.
        int answer = PromptBox.TICKS + 10 + GrokVoice.ticks("mecha.round." + number);
        if (this.t == 0) {
            this.fight.hush();
            this.prompt = new PromptBox(this.fight, number);
            if (number == 1) this.fight.say("mecha.who");
        }
        if (this.prompt != null && this.prompt.tick(this.t)) {
            this.prompt = null;
            this.fight.grok("mecha.round." + number, true);
            if (number == 3) {
                this.body.show(MUSTACHE);
                this.body.over("mustache_on");
                this.body.sound(SoundEvents.CHICKEN_EGG, 4, 0.5f);
            }
        }
        if (this.t == answer) this.fight.say("mecha.after." + number);
        if (this.t >= answer + 10) step(Step.ATTACK);
    }

    @Override
    @Nullable String chatter() {
        boolean melting = this.step == Step.ATTACK && this.attack == 0 && ROUNDS.get(this.round).getFirst() == Attack.MELTDOWN;
        return this.step == Step.ATTACK && !melting || this.step == Step.SLAM ? "mecha.chat" : null;
    }

    // ---------------------------------------------------------------- what he does

    private boolean attack(List<ServerPlayer> fighters) {
        List<Attack> list = ROUNDS.get(this.round);
        Attack next = list.get(this.attack % list.size());
        // He only melts down once.
        if (next == Attack.MELTDOWN && this.attack > 0) next = Attack.BEAM;
        return switch (next) {
            case RAIN -> rain(fighters);
            case FIST -> fists(fighters);
            case BEAM -> beam();
            case MELTDOWN -> meltdown(fighters);
            case COPY -> copy(fighters);
        };
    }

    private boolean rain(List<ServerPlayer> fighters) {
        if (this.t == 0) this.body.play("telegraph_rain", 30, "attack_rain");
        if (this.t >= 30 && this.t < 110 && this.t % 10 == 1) {
            slab(this.fight.under(this.fight.anyOf(fighters)));
            slab(this.fight.somewhere(LastTown.RADIUS - 3));
        }
        if (this.t == 112) this.body.play("idle");
        return this.t >= 130;
    }

    private void slab(Vec3 at) {
        HazardEntity.spawn(this.body, Kind.DISC, at, 0, new Vector3f(2.4f, 32, Falls.SLAB.ordinal()), new Vector3f(), "mech_slab", 6).then(() -> this.fight.sound(at, SoundEvents.ANVIL_LAND, 0.7f, 0.6f));
    }

    private boolean fists(List<ServerPlayer> fighters) {
        if (this.t == 0) this.body.play("telegraph_fist", 20, "idle");
        if (this.t % 40 == 4 && this.t < 120) this.arms[this.t / 40 % 2].fist(this.fight.under(this.fight.anyOf(fighters)));
        return this.t >= 130;
    }

    private boolean beam() {
        beamAt(this.t);
        if (this.t == 80) this.body.play("idle");
        return this.t >= 95;
    }

    /** One of them, by the ticks since it began. */
    private void beamAt(int t) {
        if (t == 0) {
            this.body.play("telegraph_beam", 30, "attack_beam");
            this.body.sound(SoundEvents.BEACON_POWER_SELECT, 4, 0.6f);
            HazardEntity.spawn(this.body, Kind.STRIP, this.body.position(), -62, new Vector3f(40, 1.6f, 30), new Vector3f(), "mech_beam", 0);
        }
        if (t == 30) {
            HazardEntity.spawn(this.body, Kind.BEAM, this.body.position(), 0, new Vector3f(40, 0.9f, 40), new Vector3f(-62, 62, Sweeps.LIGHT.ordinal()), "mech_beam", 7);
            this.body.sound(SoundEvents.WARDEN_SONIC_BOOM, 3, 1.2f);
        }
    }

    /** Something out of somebody's own bag, held up for all to see. He only copies it: nobody loses anything. */
    private boolean copy(List<ServerPlayer> fighters) {
        if (this.t == 0) {
            ServerPlayer from = this.fight.anyOf(fighters);
            List<ItemStack> bag = from.getInventory().items.stream().filter(stack -> stack.getItem() instanceof PassiveItem).toList();
            ItemStack stack = bag.isEmpty() ? from.getMainHandItem() : bag.get(this.fight.random.nextInt(bag.size()));
            if (stack.isEmpty()) stack = new ItemStack(Items.BREAD);
            this.copied = Math.floorMod(BuiltInRegistries.ITEM.getKey(stack.getItem()).hashCode(), 3);
            this.body.play("telegraph_stolen", 40, "attack_stolen");
            this.body.sound(SoundEvents.ENDER_CHEST_OPEN, 4, 0.7f);
            this.fight.live.show(COPY, stack.copyWithCount(1), LastTown.HIS_PLACE.add(0, 13, 10), 7);
            Component title = Component.translatable("killclaude.ending.copy", stack.getHoverName()), sub = Component.translatable("killclaude.ending.copy.sub", from.getDisplayName());
            this.fight.live.run.party().forEach(p -> this.fight.live.run.title(p, title, sub));
        }
        Vec3 place = this.body.position(), middle = this.fight.world(LastTown.MIDDLE);
        switch (this.copied) {
            case 0 -> {
                if (this.t == 42 || this.t == 62 || this.t == 82) {
                    HazardEntity.spawn(this.body, Kind.RING, place, 0, new Vector3f(0.6f, 40, 0), new Vector3f(), "mech_copy", 6);
                    this.body.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 1);
                }
            }
            case 1 -> {
                // Rows that march outwards, and one can stand between them.
                int row = this.t - 42;
                if (row >= 0 && row < 36 && row % 6 == 0) {
                    for (int yaw = -60; yaw <= 60; yaw += 24) {
                        Vec3 at = place.add(Vec3.directionFromRotation(0, yaw).scale(11 + row));
                        if (at.distanceTo(middle) < LastTown.RADIUS + 1) slab(at);
                    }
                }
            }
            default -> {
                if (this.t == 20 || this.t == 74) {
                    HazardEntity.spawn(this.body, Kind.SQUARES, middle, 0, new Vector3f(5, 24, this.t == 20 ? 0 : 1), new Vector3f(28, 20, 0), "mech_copy", 2);
                    this.body.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 3, 0.8f);
                }
            }
        }
        if (this.t == 60) this.body.play("idle");
        if (this.t < 124) return false;
        this.fight.live.hide(COPY);
        return true;
    }

    /** Three beams and slabs between them, while his company says it is sorry. */
    private boolean meltdown(List<ServerPlayer> fighters) {
        int one = 80, now = this.t % one;
        if (this.t < 3 * one) {
            beamAt(now);
            if (this.t % 20 == 10) slab(this.fight.under(this.fight.anyOf(fighters)));
        }
        if (this.t == 5) this.fight.grok("mecha.meltdown", true);
        if (this.t == one) this.fight.grok("mecha.sorry.1", true);
        if (this.t == 2 * one) this.fight.grok("mecha.sorry.2", true);
        if (this.t == 3 * one) {
            this.body.play("idle");
            this.fight.say("mecha.sorry");
        }
        return this.t >= 3 * one + 30;
    }

    private void slam(List<ServerPlayer> fighters) {
        ArmEntity arm = this.arms[next()];
        if (this.t == 0) {
            this.broke = false;
            arm.shakes(this.round > 0);
            arm.slam(this.fight.anyOf(fighters).position());
            this.body.play(next() == 0 ? "stuck_left" : "stuck_right");
        }
        if (this.broke) {
            this.broke = false;
            step(this.round < 2 ? Step.BREAK : this.arms[1].isLocked() ? Step.SLAM : Step.OPEN);
            // The second arm of the last round waits until the first one is up again.
            if (this.step == Step.SLAM) this.t = -61;
            return;
        }
        if (this.t < 0) return;
        // The other hand is for whoever stays below. Alone, nobody is hit while they climb.
        if (this.fight.party() > 1 && arm.state() == ArmEntity.State.RESTING && this.t % 50 == 0) {
            List<ServerPlayer> below = fighters.stream().filter(p -> !arm.carries(p)).toList();
            if (!below.isEmpty()) other().fist(this.fight.under(this.fight.anyOf(below)));
        }
        if (this.t > 5 && arm.isFree()) {
            this.body.play("idle");
            this.since = 0;
            step(Step.ATTACK);
        }
    }

    // ---------------------------------------------------------------- how he comes apart

    private void breaks(List<ServerPlayer> fighters) {
        String house = LastTown.HOUSES.get(this.round);
        if (this.t == 0) {
            this.body.play("break_" + (this.round + 1), 44, "idle");
            this.body.sound(SoundEvents.TRIAL_SPAWNER_BREAK, 4, 0.5f);
            this.fight.say("mecha.home." + (this.round + 1));
            this.fight.live.play(Mending.house(this.fight.live, house, 30, 80));
        }
        if (this.t == 43) this.body.hide(this.round == 0 ? "house_left" : "house_right");
        if (this.t == 60) {
            this.fight.live.stage("porch_" + (this.round + 1));
            // Nobody is left standing in the wall of it.
            for (ServerPlayer player : fighters) {
                if (!this.fight.live.level.noCollision(player)) this.fight.live.run.teleport(player, this.fight.world(LastTown.MIDDLE), player.getYRot());
            }
            this.fight.sound(this.fight.world(new Vec3(this.round == 0 ? 15 : -15, LastTown.FLOOR, 8)), SoundEvents.ANVIL_USE, 1.5f, 0.8f);
        }
        if (this.t < 100) return;
        this.fight.breathe(fighters);
        this.fight.crowd();
        this.round++;
        this.attack = this.since = 0;
        if (this.round == 2) for (ArmEntity arm : this.arms) arm.lock(this.fight.strength(LAST_LOCK));
        step(Step.EDIT);
    }

    private void open(List<ServerPlayer> fighters) {
        if (this.t == 0) this.fight.hush();
        if (this.t == 20) {
            this.body.play("open", 24, "opened");
            this.body.sound(SoundEvents.IRON_DOOR_OPEN, 4, 0.5f);
        }
        if (this.t == 60) {
            this.body.play("break_3");
            this.fight.live.play(Mending.house(this.fight.live, LastTown.HOUSES.get(2), 30, 80));
        }
        if (this.t == 103) this.body.hide("claude_house");
        if (this.t == 70) {
            this.fight.claude(new Vec3(0.5, LastTown.FLOOR, -1.5), 0);
            this.fight.title("free", true);
            this.fight.say("mecha.free");
        }
        if (this.t < 110) return;
        this.fight.breathe(fighters);
        step(Step.FALL);
    }

    private boolean fall() {
        if (this.t == 0) {
            this.fight.clearCrowd();
            this.body.play("collapse");
            for (ArmEntity arm : this.arms) {
                arm.drop();
                arm.play("collapse");
            }
            this.body.sound(SoundEvents.WITHER_DEATH, 4, 0.6f);
        }
        if (this.t == 12) {
            this.body.hide("core");
            core();
        }
        if (this.t < 60) return false;
        this.fight.puff(this.body.position());
        this.body.discard();
        for (ArmEntity arm : this.arms) arm.discard();
        return true;
    }

    @Override
    void skip() {
        core();
        this.fight.claude(new Vec3(0.5, LastTown.FLOOR, -1.5), 0);
    }

    private void core() {
        this.fight.core = this.fight.cast("grok_core", 1.6f, 1.9f, 1.9f, LastTown.HIS_PLACE.add(0, 14, 5), 0);
        this.fight.core.play("spawn", 12, "idle");
        this.fight.grok("tower.hello", true);
    }

    @Override
    float left() {
        if (this.arms[0] == null) return 1;
        if (this.step == Step.OPEN || this.step == Step.FALL) return 0;
        if (this.round == 2) return (this.arms[0].lockLeft() + this.arms[1].lockLeft()) / 6;
        return (2 - this.round + this.arms[this.round].lockLeft()) / 3;
    }

    @Override
    String describe() {
        return "mecha " + this.step + " round " + (this.round + 1) + " " + this.t;
    }
}
