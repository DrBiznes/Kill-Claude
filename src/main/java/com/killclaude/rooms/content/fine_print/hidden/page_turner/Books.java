package com.killclaude.rooms.content.fine_print.hidden.page_turner;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.StaplerEntity;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.page.Page;
import com.killclaude.physics.page.PageBlocks;
import com.killclaude.physics.page.PageRoom;
import com.killclaude.physics.page.Puzzle;
import com.killclaude.physics.page.Scene;
import com.killclaude.rooms.content.fine_print.hidden.page_turner.PageTurner.Book;
import com.killclaude.rooms.level.LiveSite;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The books of one run: laid while somebody is near, since a leaf is a physics body, and taken away before their chunks go. */
public final class Books {
    private static final int EVERY = 10;
    private static final double WAKE = 44, SLEEP = 70;
    /** Ticks after a turn until the red works again while The Stapler is about. Its bite holds for 60. */
    private static final int COOLDOWN = 80;
    private static final double LANDING_DAMAGE = 6;

    /** What stands on the boss's four sides: its staples. */
    record Sides(Scene front, Scene back, Scene east, Scene west) {
        static Sides none() {
            return new Sides(new Scene(), new Scene(), new Scene(), new Scene());
        }
    }

    private final LiveSite live;
    private final Map<String, PageRoom> rooms = new HashMap<>();
    private final Map<String, Page> pages = new HashMap<>();
    private final Map<String, Boolean> doors = new HashMap<>();
    private final Map<String, Integer> readyFor = new HashMap<>();
    private Sides staples = Sides.none();
    private long readyAt;
    private boolean itself;

    Books(LiveSite live) {
        this.live = live;
    }

    public static Books of(LiveSite live) {
        return (Books) live.memory().get("books");
    }

    void start() {
        live.memory().put("books", this);
        for (Book book : PageTurner.BOOKS) if (book.puzzle() != null && done(book)) live.openDoor(book.id() + "_out");
        live.after(5, this::look);
    }

    public @Nullable PageRoom room(String id) {
        return rooms.get(id);
    }

    public @Nullable Page page(String id) {
        PageRoom room = rooms.get(id);
        return room != null ? room.page() : pages.get(id);
    }

    Sides staples() {
        return staples;
    }

    private boolean done(Book book) {
        return live.facts().has("page", book.id());
    }

    private String owner(Book book) {
        // Under the level's own name, so that it goes when the level does.
        return "site/" + live.site.id + "/book_" + book.id();
    }

    private void look() {
        live.after(EVERY, this::look);
        for (Book book : PageTurner.BOOKS) {
            Vec3 middle = live.site.world(new Vec3(0, PageTurner.FEET, book.z0() + book.length() / 2.0));
            double near = live.playersHere().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
            Page page = page(book.id());
            boolean lies = page != null && page.exists();
            if (page != null && !lies) forget(book);
            if (near > SLEEP) {
                if (lies) takeAway(book);
                readyFor.remove(book.id());
            } else if (!lies && near < WAKE && ticking(book) && readyFor.merge(book.id(), 1, Integer::sum) >= 3) {
                readyFor.remove(book.id());
                lay(book);
            }
        }
    }

    private boolean ticking(Book book) {
        for (int x : new int[] {-PageRoom.WALL, 0, PageRoom.WALL}) for (int z = book.z0(); z <= book.z1() + 15; z += 16) {
            if (!live.level.isPositionEntityTicking(live.site.world(new BlockPos(x, PageTurner.FEET, Math.min(z, book.z1()))))) return false;
        }
        return true;
    }

    private void forget(Book book) {
        rooms.remove(book.id());
        pages.remove(book.id());
    }

    private void takeAway(Book book) {
        PageRoom room = rooms.get(book.id());
        Page page = pages.get(book.id());
        if (room != null) room.remove(owner(book));
        if (page != null) page.tidy(live.level);
        PhysicsRegistry.remove(live.level, owner(book));
        forget(book);
    }

    private void lay(Book book) {
        PhysicsRegistry.remove(live.level, owner(book));
        // What an earlier leaf left standing, and what the level has to put back in the end.
        for (BlockPos pos : BlockPos.betweenClosed(-PageRoom.RIM, PageTurner.FEET - 1, book.z0(), PageRoom.RIM - 1, PageTurner.FEET + 12, book.z1())) {
            BlockPos at = pos.immutable();
            live.set(at, live.site.authored(at));
            live.touch(at);
        }
        BlockPos corner = live.site.world(book.corner());
        if (book.puzzle() == null) {
            layPlain(book, corner);
            return;
        }
        PageRoom room = PageRoom.lay(live.level, owner(book), corner, book.puzzle(), () -> again(book), new PageRoom.Frame() {
            @Override
            public void door(boolean open) {
                // Once somebody has gone out through it, it stays open for the others.
                boolean want = open || done(book);
                if (doors.getOrDefault(book.id(), done(book)) == want) return;
                doors.put(book.id(), want);
                if (want) live.openDoor(book.id() + "_out");
                else live.shutDoor(book.id() + "_out");
            }

            @Override
            public void left(ServerPlayer player) {
                live.facts().mark("page", book.id());
            }
        });
        if (room != null) rooms.put(book.id(), room);
    }

    /** The blue block: everything as it was, and whoever is in the book at its way in. */
    private void again(Book book) {
        PageRoom old = rooms.get(book.id());
        AABB inside = live.site.world(com.killclaude.rooms.level.Site.box(-PageRoom.WALL, PageTurner.FEET - 1, book.z0(), PageRoom.WALL - 1, PageTurner.FEET + 26, book.z1()));
        takeAway(book);
        lay(book);
        PageRoom room = rooms.get(book.id());
        if (old == null || room == null) return;
        Vec3 in = room.feet(new Puzzle.Spot(Puzzle.FRONT, Puzzle.SIZE, Puzzle.SIZE - 1));
        for (ServerPlayer player : live.playersHere()) if (inside.contains(player.position())) live.run.teleport(player, in, 90);
    }

    // ---- A book to fight on

    private void layPlain(Book book, BlockPos corner) {
        boolean boss = book == PageTurner.BOSS;
        Sides sides = Sides.none();
        if (boss) staples = sides;
        BiFunction<Integer, Integer, BlockState> paper = (out, along) -> out == PageRoom.RIBBON || out == PageRoom.RIM - 1 ? PageBlocks.EDGE.get().defaultBlockState()
                : PageTurner.paper(out, along, false);
        Page page = Page.lay(live.level, owner(book), corner, book.length(), paper, paper, sides.front(), sides.back(), sides.east(), sides.west());
        if (page == null) return;
        page.rules(new Rules(page, boss));
        pages.put(book.id(), page);
    }

    /** The Stapler pulls. It doesn't wait for the page to settle. */
    void turnByItself() {
        Page page = pages.get(PageTurner.BOSS.id());
        if (page == null) return;
        itself = true;
        page.turn(live.level);
        itself = false;
    }

    private @Nullable StaplerEntity stapler() {
        return live.memory().get("stapler") instanceof StaplerEntity stapler && stapler.isAlive() && !stapler.isFreed() ? stapler : null;
    }

    private final class Rules implements Page.Rules {
        private final Page page;
        private final boolean boss;

        Rules(Page page, boolean boss) {
            this.page = page;
            this.boss = boss;
        }

        @Override
        public boolean mayTurn(ServerLevel level) {
            if (!boss || itself || stapler() == null || level.getGameTime() >= readyAt) return true;
            for (ServerPlayer player : live.playersHere()) player.displayClientMessage(Component.translatable("killclaude.page_turner.settling"), true);
            live.sound(new BlockPos(0, PageTurner.FEET, PageTurner.BOSS.z0() + 15), SoundEvents.VILLAGER_NO, 1, 1);
            return false;
        }

        @Override
        public void thrown() {
            StaplerEntity stapler = boss ? stapler() : null;
            if (stapler != null) stapler.thrown(page.landing(stapler.position()), page.onLeaf(stapler.position()));
        }

        /** What comes over with a page comes down hard, unless it is you. */
        @Override
        public void landed(ServerLevel level, List<LivingEntity> riders, @Nullable ServerPlayer puller) {
            readyAt = level.getGameTime() + COOLDOWN;
            for (LivingEntity one : riders) {
                if (one instanceof BossEntity || !one.getTags().contains(com.killclaude.rooms.level.Site.RUN_TAG) && puller == null) continue;
                Combat.api().damage(DamageEvent.of(puller, one, KcIds.id("page_landing"), DamageEvent.Kind.PHYSICS, LANDING_DAMAGE).noCrit());
                level.sendParticles(ParticleTypes.POOF, one.getX(), one.getY(), one.getZ(), 8, 0.4, 0.1, 0.4, 0.02);
            }
        }
    }
}
