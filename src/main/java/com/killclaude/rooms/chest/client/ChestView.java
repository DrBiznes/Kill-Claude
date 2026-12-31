package com.killclaude.rooms.chest.client;

import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** How one chest is for us: what we were told of it, and when. Times are in {@link ChestViews#now}. */
final class ChestView {
    static final double LONG_AGO = -1e6;
    /** How long an item is in the air, and out of a supply chest, which is opened in a fight. */
    private static final int RISE = 12, RISE_SUPPLY = 8;
    /** How far the throw goes above the straight way, at least: a tall chest needs more, and the best one flies higher. */
    private static final double ARC = 1.28, ARC_STAR = 0.4;
    /** How high it hits the ground, in blocks. */
    private static final double LOW = 0.12;
    /** Ticks of its way that glow behind it. */
    static final double TRAIL = 7;
    /** The last one is up after this many ticks, the big chest's after more: it opens once. */
    private static final int ALL_UP = 51, ALL_UP_BIG = 66;
    /** The Tokens fly in and the chest shakes before it opens. Not in the middle of a fight, and the big one has a lock that turns. */
    private static final int WIND = 8;
    /** How many of them we see, and the ticks each takes. One leaves every tick. */
    static final int COINS = 5, COIN = 4;
    private static final int FRIEND_STAYS = 55;

    /** Something on its way from the chest to our hands. */
    record Flying(ItemStack stack, Vec3 from, double since) {}

    final BlockPos pos;
    final ChestKind kind;
    final Direction facing;
    boolean open;
    int tier = -1;
    List<ChestPayload.Item> items = List.of();
    @Nullable Component note;
    int price;
    boolean shines;
    double openedAt = LONG_AGO, friendAt = LONG_AGO;
    int friendTier = -1;
    /** Counts the times it stayed shut, so that it rattles for each. */
    int refusals;
    /** Where we take one thing and the rest goes: the one we asked for, or -1. */
    int chosen = -1;
    final List<Flying> flying = new ArrayList<>();
    /** Where in the row each item came up. What is left stays there when another is taken. */
    private final Map<Integer, Integer> slots = new HashMap<>();

    ChestView(BlockPos pos, ChestBlock block, Direction facing) {
        this.pos = pos;
        this.kind = block.kind;
        this.facing = facing;
    }

    void hear(ChestPayload news, double now) {
        switch (news.what()) {
            case FRIEND -> {
                friendAt = now;
                friendTier = news.tier();
                return;
            }
            case REFUSES -> refusals++;
            case OPENS -> openedAt = now;
            case IS -> {
                if (open && news.open()) for (ChestPayload.Item had : items) {
                    int left = news.items().stream().filter(i -> i.id() == had.id()).mapToInt(ChestPayload.Item::count).sum();
                    if (left < had.count() && (!kind.chooseOne() || had.id() == chosen)) flying.add(new Flying(had.stack(), at(had, now), now));
                }
            }
        }
        if (!open || news.what() == ChestPayload.What.OPENS) {
            slots.clear();
            for (ChestPayload.Item item : news.items()) slots.put(item.id(), slots.size());
        }
        open = news.open();
        tier = news.tier();
        items = news.items();
        note = news.note();
        price = news.price();
        shines = news.shines();
    }

    boolean friendOpens(double now) {
        return !open && now - friendAt < kind.reveal + FRIEND_STAYS;
    }

    /** Ticks from the click until it begins to open. */
    int wind() {
        return kind == ChestKind.SUPPLY || kind == ChestKind.BIG ? 0 : WIND;
    }

    /** Ticks from the click until it bursts and its light breaks out, just before the first thing is thrown. */
    int bursts() {
        return wind() + kind.reveal - 4;
    }

    /** Whether its light gives away the tier of the best thing inside. Until just before it bursts it is white. */
    boolean tells(double now) {
        return open && now - openedAt >= bursts() - 3;
    }

    /** Ticks a thing from it is in the air. */
    int rise() {
        return kind == ChestKind.SUPPLY ? RISE_SUPPLY : RISE;
    }

    /** The lid is still shut, but not for long. */
    boolean winding(double now) {
        return open && now - openedAt < wind();
    }

    /** From far off, and only as long as there is something to open. */
    boolean calls() {
        return shines && !open;
    }

    // ---- Where things are ----------------------------------------------------------------------

    int slot(ChestPayload.Item item) {
        return slots.getOrDefault(item.id(), 0);
    }

    /** Four or more: the best has a place of its own ({@link ChestKind#rests}), is larger, and lets us wait a moment. */
    boolean star(ChestPayload.Item item) {
        return slots.size() >= 4 && slot(item) == slots.size() - 1;
    }

    /** Ticks from the opening until this one begins to rise. */
    double starts(ChestPayload.Item item) {
        return starts(slot(item));
    }

    /** Ticks from the opening until the best one, which is the last, has landed. Also once it was taken. */
    double bestLands() {
        return starts(Math.max(0, slots.size() - 1)) + rise();
    }

    /** Where the best one came down, on the floor. */
    Vec3 bestSpot() {
        return kind.rests(facing, Math.max(0, slots.size() - 1), slots.size()).multiply(1, 0, 1);
    }

    private double starts(int slot) {
        int all = slots.size();
        double hang = all >= 4 ? 5 : 0;
        double room = (kind == ChestKind.BIG ? ALL_UP_BIG : ALL_UP) - rise() - hang - kind.reveal - wind();
        double each = all < 2 ? 0 : Math.min(kind == ChestKind.SUPPLY ? 3 : 5, room / (all - 1));
        return wind() + kind.reveal + slot * each + (slot == all - 1 ? hang : 0);
    }

    /** Whether we can point at it and take it: once it has landed. Where we choose one, once all have, or the rest would go unseen. */
    boolean shows(ChestPayload.Item item, double now) {
        return up(item, now) >= 1 && (!kind.chooseOne() || now - openedAt >= bestLands());
    }

    /** 0 in the chest, 1 on the ground. */
    float up(ChestPayload.Item item, double now) {
        return (float) Mth.clamp((now - openedAt - starts(item)) / rise(), 0, 1);
    }

    float size(ChestPayload.Item item) {
        return star(item) ? 0.72f : 0.5f;
    }

    /**
     * From the middle of the chest's floor, in the world's directions. It is thrown out in a high arc, comes down hard on the ground in
     * front, and only then what it was comes up to where the eyes are.
     */
    Vec3 offset(ChestPayload.Item item, double now) {
        float p = up(item, now);
        Vec3 rest = kind.rests(facing, slot(item), slots.size());
        if (p < 1) {
            double arc = Math.max(ARC, kind.top() * 0.85) + (star(item) ? ARC_STAR : 0);
            Vec3 out = Vec3.atLowerCornerOf(facing.getNormal()), ahead = out.scale(rest.dot(out)), side = rest.multiply(1, 0, 1).subtract(ahead);
            // The big chest has a tower for each of the three.
            return ahead.scale(p).add(side.scale(kind.chooseOne() ? 1 : p)).add(0, Mth.lerp(p, kind.from, LOW) + arc * 4 * p * (1 - p), 0);
        }
        double since = now - openedAt - starts(item) - rise();
        return new Vec3(rest.x, Mth.lerp(Mth.smoothstep(Mth.clamp((since - 3) / 8, 0, 1)), LOW, rest.y) + 0.03 * Math.sin((now + slot(item) * 13) * 0.09), rest.z);
    }

    /** In the world. */
    Vec3 at(ChestPayload.Item item, double now) {
        return Vec3.atBottomCenterOf(pos).add(offset(item, now));
    }
}
