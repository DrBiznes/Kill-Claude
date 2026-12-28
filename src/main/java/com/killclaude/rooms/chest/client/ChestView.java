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
    /** How long an item is in the air, and how far above its place the throw takes it: the best one higher. */
    static final int RISE = 12;
    private static final double ARC = 0.8, ARC_STAR = 1.2;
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

    /** Ticks from the click until the lid flies open. */
    int wind() {
        return kind == ChestKind.SUPPLY || kind == ChestKind.BIG ? 0 : WIND;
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

    /** Four or more: the best has a place of its own in the middle, higher and larger, and lets us wait a moment. */
    boolean star(ChestPayload.Item item) {
        return slots.size() >= 4 && slot(item) == slots.size() - 1;
    }

    /** Ticks from the opening until this one begins to rise. */
    double starts(ChestPayload.Item item) {
        return starts(slot(item));
    }

    /** The same for the best one, also once it was taken. */
    double bestStarts() {
        return starts(Math.max(0, slots.size() - 1));
    }

    private double starts(int slot) {
        int all = slots.size();
        double hang = all >= 4 ? 5 : 0;
        double room = (kind == ChestKind.BIG ? ALL_UP_BIG : ALL_UP) - RISE - hang - kind.reveal - wind();
        double each = all < 2 ? 0 : Math.min(5, room / (all - 1));
        return wind() + kind.reveal + slot * each + (slot == all - 1 ? hang : 0);
    }

    /** 0 in the chest, 1 in its place. */
    float up(ChestPayload.Item item, double now) {
        return (float) Mth.clamp((now - openedAt - starts(item)) / RISE, 0, 1);
    }

    float size(ChestPayload.Item item) {
        return star(item) ? 0.72f : 0.5f;
    }

    /** From the middle of the chest's floor, in the world's directions. */
    Vec3 offset(ChestPayload.Item item, double now) {
        int row = slots.size() >= 4 ? slots.size() - 1 : slots.size();
        boolean tall = kind.top() > 1.2, star = star(item);
        double along = star ? 0 : (slot(item) - (row - 1) / 2.0) * (kind == ChestKind.BIG ? 0.75 : 0.58);
        // Out of a tall one things come to the front, where we can reach them.
        double front = tall ? kind.depth / 32 + 0.42 : 0.12, high = (tall ? 1.55 : kind.top() + 0.62) + (star ? 0.72 : -0.09 * along * along);
        // Thrown out in a high arc. It falls into its place, dips and comes to rest.
        float p = up(item, now);
        double since = now - openedAt - starts(item) - RISE;
        double lift = p < 1 ? (star ? ARC_STAR : ARC) * 4 * p * (1 - p) : 0.03 * Math.sin((now + slot(item) * 13) * 0.09) - 0.16 * Math.exp(-since * 0.35) * Math.sin(since * 0.9);
        Vec3 way = Vec3.atLowerCornerOf(facing.getNormal()), side = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        return side.scale(along * p).add(way.scale(front * p)).add(0, Mth.lerp(p, kind.from, high) + lift, 0);
    }

    /** In the world. */
    Vec3 at(ChestPayload.Item item, double now) {
        return Vec3.atBottomCenterOf(pos).add(offset(item, now));
    }
}
