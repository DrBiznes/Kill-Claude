package com.killclaude.rooms.level.show;

import com.killclaude.items.Hearts;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.PackRules;
import com.killclaude.items.Tier;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What a layer's last boss leaves (docs/LOOT.md, "The last boss"): it bursts out of the boss one thing at a time, flies in a high arc and lands
 * around it, each player's share on their own side. There it lies under a shaft of light with its name over it until its owner
 * walks into it. Nobody else can take it. This show is the one that is not only for the eyes: it puts the things there.
 * Whatever still lies when the party goes on is the run's to hand over ({@code Run.sweepRewards}).
 */
public final class RewardShow extends Show {
    /** On every reward that lies in the world, besides {@link Site#RUN_TAG}. */
    public static final String TAG = "kc_boss_reward";

    /** Ticks before the first one, which is when the title of the win has gone, between two, and in the air. */
    private static final int FIRST = 64, EVERY = 9, FLIGHT = 24;
    /** How high over the thing itself its big picture turns, and how big that is. */
    private static final double OVER = 1.5;
    private static final float BIG = 0.9f;
    /** How high over a straight line the arc goes, in blocks. */
    private static final double RISE = 5.5;
    /** How far from the boss they land, and how far apart on the ring, in radians. */
    private static final double RING = 5, APART = 0.42;
    private static final int PLAIN = 0xFFF0B8;

    /** One player's part. @param name shown before the thing's own name when there are several players, or null */
    public record Share(UUID who, @Nullable Component name, List<ItemStack> loot) {}

    private static final class Flight {
        final UUID who;
        final @Nullable Component name;
        final ItemStack stack;
        final Vec3 to;
        final int start;
        @Nullable Prop prop;

        Flight(Share share, ItemStack stack, Vec3 to, int start) {
            this.who = share.who();
            this.name = share.name();
            this.stack = stack;
            this.to = to;
            this.start = start;
        }
    }

    private final Vec3 from;
    private final List<Flight> flights = new ArrayList<>();
    private final List<Lying> lying = new ArrayList<>();
    private int longest;

    /** A thing on the ground and the big picture of it that turns over it. */
    private record Lying(ItemEntity item, @Nullable Prop picture, Vec3 at, int since) {}

    /**
     * @param from   where they come out, in the site's coordinates
     * @param floor  the height of the ground around it
     * @param reach  no further from it than this, or 0 for the usual ring
     * @param toward for one player alone, where they stand, so it lands before them
     */
    public RewardShow(LiveSite site, Vec3 from, double floor, double reach, @Nullable Vec3 toward, List<Share> shares) {
        super(site);
        this.from = from;
        double ring = reach > 0 ? Math.min(RING, reach) : RING;
        double first = toward == null ? 0 : Math.atan2(toward.z - from.z, toward.x - from.x);
        for (int s = 0; s < shares.size(); s++) {
            Share share = shares.get(s);
            // Each player a side of their own.
            double side = first + s * Math.PI * 2 / shares.size();
            int n = share.loot().size();
            // No wider than their side, however much there is.
            double apart = Math.min(APART, Math.PI * 2 / shares.size() / Math.max(1, n));
            for (int i = 0; i < n; i++) {
                double angle = side + (i - (n - 1) / 2.0) * apart;
                flights.add(new Flight(share, share.loot().get(i), land(angle, ring, floor), FIRST + i * EVERY));
                longest = Math.max(longest, FIRST + i * EVERY + FLIGHT);
            }
        }
    }

    /** Ticks until the last of it lies. */
    public int length() {
        return longest;
    }

    /** On the ring if there is ground there, or nearer the boss, or where the boss stands. */
    private Vec3 land(double angle, double ring, double floor) {
        for (double r = ring; r > 0.5; r -= 1.5) {
            double x = from.x + Math.cos(angle) * r, z = from.z + Math.sin(angle) * r;
            for (int dy = 4; dy >= -5; dy--) {
                BlockPos feet = BlockPos.containing(site.site.world(new Vec3(x, floor + dy, z)));
                if (solid(feet.below()) && !solid(feet) && !solid(feet.above())) return new Vec3(x, Math.floor(floor + dy), z);
            }
        }
        return new Vec3(from.x, floor, from.z);
    }

    private boolean solid(BlockPos pos) {
        return !site.level.getBlockState(pos).getCollisionShape(site.level, pos).isEmpty();
    }

    @Override
    protected boolean play() {
        BlockPos mouth = BlockPos.containing(from);
        if (t == 0) {
            site.sound(mouth, SoundEvents.BEACON_ACTIVATE, 1.6f, 1.2f);
            particles(ParticleTypes.END_ROD, from, 30, 0.6, 0.08);
        }
        for (Flight flight : List.copyOf(flights)) {
            int age = t - flight.start;
            if (age < 0) continue;
            int colour = colour(flight.stack);
            if (age == 0) {
                flight.prop = keep(Prop.item(site, "kc_show_reward", flight.stack, from, 0.4f));
                site.sound(mouth, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.2f, 1.3f);
                site.sound(mouth, SoundEvents.ITEM_PICKUP, 1.4f, 0.5f);
                particles(dust(colour, 1.6f), from, 14, 0.3, 0.02);
            }
            if (age < FLIGHT) {
                // A step ahead, because clients take a moment to follow.
                if (age % 2 == 0 && flight.prop != null) {
                    double k = Math.min(1, (age + 2) / (double) FLIGHT);
                    flight.prop.pose(at(flight, k), new Quaternionf().rotationY((float) (k * Math.PI * 6)), new Vector3f(0.4f + (BIG - 0.4f) * (float) k), 2);
                }
                Vec3 now = at(flight, age / (double) FLIGHT);
                particles(dust(colour, 1.2f), now, 2, 0.05, 0);
                particles(ParticleTypes.END_ROD, now, 1, 0.02, 0);
                continue;
            }
            flights.remove(flight);
            lie(flight, colour);
        }
        for (Lying one : List.copyOf(lying)) {
            ItemEntity item = one.item();
            // A full pack is no obstacle to the one thing every boss gives: walked into, it is used there and then.
            if (item.isAlive() && !item.hasPickUpDelay() && item.getTarget() != null
                    && site.level.getServer().getPlayerList().getPlayer(item.getTarget()) instanceof ServerPlayer owner && owner.level() == site.level
                    && !owner.isSpectator() && owner.getBoundingBox().inflate(1, 0.5, 1).intersects(item.getBoundingBox()) && usedAtOnce(owner, item.getItem())) {
                item.discard();
            }
            if (one.item().isAlive()) continue;
            if (one.picture() != null) one.picture().discard();
            lying.remove(one);
        }
        for (Lying one : lying) {
            if (t % 4 == 0) shaft(one.item());
            // A quarter turn a second, and a little up and down.
            int age = t - one.since();
            if (age % 20 == 0 && one.picture() != null) {
                one.picture().pose(one.at().add(0, OVER + (age / 20 % 2) * 0.15, 0), new Quaternionf().rotationY((float) (age / 20 * Math.PI / 2)), new Vector3f(BIG), 20);
            }
        }
        return flights.isEmpty() && lying.isEmpty();
    }

    private Vec3 at(Flight flight, double k) {
        Vec3 end = flight.to.add(0, OVER, 0);
        return from.lerp(end, k).add(0, 4 * RISE * k * (1 - k), 0);
    }

    private void lie(Flight flight, int colour) {
        Vec3 local = flight.to.add(0, 0.4, 0);
        Vec3 at = site.site.world(local);
        ItemEntity item = new ItemEntity(site.level, at.x, at.y, at.z, flight.stack.copy(), 0, 0.12, 0);
        item.setTarget(flight.who);
        // Long enough to see it lie there, for whoever it lands on.
        item.setPickUpDelay(40);
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        Component what = flight.stack.getHoverName().copy().withColor(colour);
        item.setCustomName(flight.name == null ? what : Component.translatable("killclaude.reward.whose", flight.name, what));
        item.setCustomNameVisible(true);
        item.addTag(Site.RUN_TAG);
        item.addTag(TAG);
        site.level.addFreshEntity(item);
        lying.add(new Lying(item, flight.prop, flight.to, t));
        site.sound(BlockPos.containing(local), SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 0.8f);
        site.sound(BlockPos.containing(local), SoundEvents.PLAYER_LEVELUP, 0.5f, 1.4f);
        burst(local.add(0, OVER, 0), new FireworkExplosion(FireworkExplosion.Shape.BURST, it.unimi.dsi.fastutil.ints.IntList.of(colour), it.unimi.dsi.fastutil.ints.IntList.of(0xFFF6DC), false, true));
    }

    /**
     * A Heart Container for a player whose pack has no slot for it: they get its hearts now, so that it is never the thing that is
     * left behind. Anything else that finds no room is theirs to make room for.
     *
     * @return whether it was used, and so is gone
     */
    public static boolean usedAtOnce(ServerPlayer owner, ItemStack stack) {
        if (!stack.is(ItemModule.HEART_CONTAINER.get()) || PackRules.hasRoom(owner.getInventory(), stack)) return false;
        for (int i = 0; i < stack.getCount(); i++) Hearts.addContainer(owner);
        owner.sendSystemMessage(Component.translatable("killclaude.reward.heart").withColor(PLAIN));
        return true;
    }

    /** A column of its colour over it, so it is seen across the arena. */
    private void shaft(ItemEntity item) {
        int colour = colour(item.getItem());
        site.level.sendParticles(dust(colour, 1.5f), item.getX(), item.getY() + 2.6, item.getZ(), 8, 0.04, 1.3, 0.04, 0);
        site.level.sendParticles(ParticleTypes.END_ROD, item.getX(), item.getY() + 0.5, item.getZ(), 1, 0.15, 0.2, 0.15, 0.01);
    }

    private static int colour(ItemStack stack) {
        Tier tier = ItemTiers.of(stack);
        return tier == null || tier == Tier.COMMON ? PLAIN : tier.color;
    }
}
