package com.killclaude.rooms.content.onboarding.built.clock;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A round floor of The Clock Tower in a run: its hands, and on some floors bells round it, each with as many lamps over it as it has strikes. In a puzzle
 * the hands point at bells ({@link Strikes}). In a fight they go round by themselves, an hour a second. Only the boss's floor has bells in a fight: one
 * sends the hands that many hours on at once.
 * Server thread only.
 */
public final class Dial {
    private static final Block LIT = Blocks.OCHRE_FROGLIGHT, DARK = Blocks.POLISHED_DEEPSLATE;
    /** What a bell of a puzzle stands on: green while it may be rung, copper while a hand has yet to point at it, dark once it is out. */
    private static final Block OPEN = Blocks.VERDANT_FROGLIGHT, WAITS = Blocks.WAXED_COPPER_BLOCK;
    private static final int GREEN = 0x9BE86A, RED = 0xFF7A6A, WHITE = 0xFFFFFF;
    /** Ticks between two steps of a fight's hands: a second, as a clock has it. */
    private static final int HOUR = 20, RESTS = 60;
    private static final double TICKS = 5, LEAPS = 10;

    /**
     * Where it is and what it says over its bells.
     *
     * @param reach   how far out the bells stand
     * @param hand    how long the hands are
     * @param numbers none where there are no bells: a fight's hands only go round
     */
    record Plan(String id, int x, int feet, int z, double reach, double hand, int... numbers) {
        double angle(int bell) {
            // The doors are at the quarters.
            return -90 + (bell + (numbers.length % 4 == 0 ? 0.5 : 0)) * 360.0 / numbers.length;
        }

        /** The block the bell stands on. */
        BlockPos foot(int bell) {
            double a = Math.toRadians(angle(bell));
            return new BlockPos((int) Math.floor(x + 0.5 + Math.cos(a) * reach), feet, (int) Math.floor(z + 0.5 + Math.sin(a) * reach));
        }

        BlockPos bell(int bell) {
            return foot(bell).above();
        }

        Vec3 centre() {
            return new Vec3(x + 0.5, feet, z + 0.5);
        }

        /** The foot, the bell on it, and a post behind with its lamps. */
        void build(Sculpt s) {
            for (int i = 0; i < numbers.length; i++) {
                BlockPos p = foot(i);
                s.set(p.getX(), p.getY(), p.getZ(), Blocks.WAXED_COPPER_BLOCK);
                s.set(p.getX(), p.getY() + 1, p.getZ(), Blocks.BELL);
                s.box(p.getX(), p.getY() + 3, p.getZ(), p.getX(), p.getY() + 7, p.getZ(), Blocks.STRIPPED_DARK_OAK_WOOD);
                for (int n = 0; n < numbers[i]; n++) s.set(p.getX(), p.getY() + 3 + n, p.getZ(), LIT);
            }
        }
    }

    private final LiveSite live;
    private final Plan plan;
    private final @Nullable Strikes strikes;
    private final @Nullable Runnable solved;
    private final BooleanSupplier runs;
    private final List<ClockHandEntity> hands = new ArrayList<>();
    private final long[] readyAt;
    private int count;
    private boolean done;
    private long busyUntil;

    /** A puzzle. */
    static Dial puzzle(LiveSite live, Plan plan, boolean done, Runnable solved) {
        Dial out = new Dial(live, plan, new Strikes(plan.numbers), 2, () -> false, solved);
        if (done) out.finished();
        else out.show("start", WHITE);
        return out;
    }

    /** @param runs while the hands go round */
    static Dial fight(LiveSite live, Plan plan, int hands, BooleanSupplier runs) {
        return new Dial(live, plan, null, hands, runs, null);
    }

    private Dial(LiveSite live, Plan plan, @Nullable Strikes strikes, int hands, BooleanSupplier runs, @Nullable Runnable solved) {
        this.live = live;
        this.plan = plan;
        this.strikes = strikes;
        this.runs = runs;
        this.solved = solved;
        count = hands;
        readyAt = new long[plan.numbers.length];
        live.after(1, this::tick);
    }

    private long now() {
        return live.level.getGameTime();
    }

    void hands(int count) {
        this.count = count;
        while (hands.size() > count) hands.removeLast().discard();
    }

    /** For the robot. */
    public List<ClockHandEntity> hands() {
        return hands;
    }

    public BlockPos bell(int bell) {
        return plan.bell(bell);
    }

    public int bells() {
        return plan.numbers.length;
    }

    public int number(int bell) {
        return plan.numbers[bell];
    }

    public boolean ready(int bell) {
        return now() >= Math.max(busyUntil, readyAt[bell]);
    }

    private void tick() {
        live.after(1, this::tick);
        Vec3 centre = live.site.world(plan.centre());
        hands.removeIf(ClockHandEntity::isRemoved);
        if (hands.size() < count) {
            if (live.playersHere().stream().noneMatch(p -> p.position().closerThan(centre, 40)) || !live.level.isPositionEntityTicking(BlockPos.containing(centre))) return;
            while (hands.size() < count) {
                ClockHandEntity hand = ClockHandEntity.lay(live.level, centre.add(0, hands.size() * 0.02, 0), -90 + 180 * hands.size() + (strikes == null ? 15 : 0), plan.hand, strikes != null);
                hand.addTag(Site.RUN_TAG);
                hands.add(hand);
            }
        }
        for (int i = 0; i < plan.numbers.length; i++) if (strikes == null && readyAt[i] != 0 && now() >= readyAt[i]) {
            readyAt[i] = 0;
            lamps(i, true);
        }
        if (strikes != null && !done && strikes.last() >= 0 && now() % 8 == 0) {
            // What a hand points at and may be rung next shows it.
            for (int i = 0; i < plan.numbers.length; i++) if (strikes.open(i)) {
                Vec3 at = live.site.world(Vec3.atCenterOf(plan.bell(i)));
                live.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 0.9, at.z, 2, 0.25, 0.3, 0.25, 0);
            }
        }
        if (!runs.getAsBoolean() || now() % HOUR != 0) return;
        // The second one goes the other way round.
        for (int i = 0; i < hands.size(); i++) hands.get(i).step(i == 0 ? 30 : -30, TICKS);
        live.sound(BlockPos.containing(plan.centre()), now() / HOUR % 2 == 0 ? SoundEvents.WOODEN_BUTTON_CLICK_ON : SoundEvents.WOODEN_BUTTON_CLICK_OFF, 2f, now() / HOUR % 2 == 0 ? 0.7f : 0.5f);
    }

    private void lamps(int bell, boolean on) {
        BlockPos p = plan.foot(bell);
        for (int n = 0; n < plan.numbers[bell]; n++) live.set(p.above(3 + n), (on ? LIT : DARK).defaultBlockState());
    }

    /** The feet of the bells say which may be rung. */
    private void marks() {
        if (strikes == null) return;
        for (int i = 0; i < plan.numbers.length; i++) {
            boolean open = !done && strikes.open(i);
            live.set(plan.foot(i), (done || !strikes.lit(i) ? DARK : open ? OPEN : WAITS).defaultBlockState());
            // And a green lamp right over the bell, to be seen from across the floor.
            live.set(plan.foot(i).above(2), (open ? OPEN : Blocks.AIR).defaultBlockState());
        }
    }

    /** The rule over the middle of the dial, as far as they have got. */
    private void show(String key, int colour) {
        marks();
        live.hide("bells_" + plan.id());
        live.label("bells_" + plan.id(), net.minecraft.network.chat.Component.translatable("killclaude.clock.bells." + key), colour, plan.centre().add(0, 3.4, 0));
    }

    /** A puff over the bells the hands point at now. */
    private void puff(net.minecraft.core.particles.ParticleOptions what) {
        for (int way : new int[] {1, -1}) {
            Vec3 at = live.site.world(Vec3.atCenterOf(plan.bell(strikes.from(strikes.last(), way))));
            live.level.sendParticles(what, at.x, at.y + 0.8, at.z, 12, 0.3, 0.4, 0.3, 0.01);
        }
    }

    void ring(int bell, ServerPlayer player) {
        BlockPos at = plan.bell(bell);
        if (done || hands.size() < count || !ready(bell)) {
            live.sound(at, SoundEvents.CHAIN_HIT, 1f, 0.8f);
            return;
        }
        if (strikes == null) {
            live.sound(at, SoundEvents.BELL_BLOCK, 2f, 0.8f);
            readyAt[bell] = now() + RESTS;
            lamps(bell, false);
            for (int i = 0; i < hands.size(); i++) hands.get(i).leap((i == 0 ? 30 : -30) * plan.numbers[bell], LEAPS, player);
            return;
        }
        Strikes.Rung rung = strikes.ring(bell);
        if (rung == Strikes.Rung.NOTHING) {
            // Neither hand points at it, or it is out.
            live.sound(at, SoundEvents.CHAIN_HIT, 1f, 0.8f);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("killclaude.clock.bells." + (strikes.lit(bell) ? "wrong" : "out")), true);
            if (strikes.last() >= 0) puff(ParticleTypes.HAPPY_VILLAGER);
            return;
        }
        live.sound(at, SoundEvents.BELL_BLOCK, 2f, 1f);
        lamps(bell, false);
        busyUntil = now() + 16;
        for (int i = 0; i < 2; i++) {
            int way = i == 0 ? 1 : -1;
            hands.get(i).jump(plan.angle(bell), way * plan.numbers[bell] * 360.0 / plan.numbers.length, LEAPS, player);
        }
        if (rung == Strikes.Rung.ON) show("on", GREEN);
        if (rung == Strikes.Rung.SOLVED) {
            finished();
            live.after(16, () -> {
                live.sound(at, SoundEvents.PLAYER_LEVELUP, 1.4f, 1f);
                Vec3 c = live.site.world(plan.centre());
                live.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 1, c.z, 40, 4, 0.8, 4, 0);
                solved.run();
            });
        } else if (rung == Strikes.Rung.STUCK) {
            // Long enough to see where the hands ended up, and to read why.
            busyUntil = now() + 96;
            show("stuck", RED);
            live.after(16, () -> puff(ParticleTypes.LARGE_SMOKE));
            live.after(86, () -> {
                strikes.reset();
                for (int i = 0; i < plan.numbers.length; i++) lamps(i, true);
                show("start", WHITE);
                live.sound(BlockPos.containing(plan.centre()), SoundEvents.NOTE_BLOCK_BASS.value(), 2f, 0.6f);
            });
        }
    }

    private void finished() {
        done = true;
        for (int i = 0; i < plan.numbers.length; i++) lamps(i, false);
        marks();
        live.hide("bells_" + plan.id());
    }
}
